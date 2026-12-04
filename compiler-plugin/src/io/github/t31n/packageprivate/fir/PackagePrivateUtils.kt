package io.github.t31n.packageprivate.fir

import org.jetbrains.kotlin.descriptors.Visibilities
import org.jetbrains.kotlin.descriptors.Visibility
import org.jetbrains.kotlin.fir.FirSession
import org.jetbrains.kotlin.fir.analysis.checkers.context.CheckerContext
import org.jetbrains.kotlin.fir.containingClassLookupTag
import org.jetbrains.kotlin.fir.declarations.FirMemberDeclaration
import org.jetbrains.kotlin.fir.declarations.hasAnnotation
import org.jetbrains.kotlin.fir.declarations.utils.isInline
import org.jetbrains.kotlin.fir.declarations.utils.isLocal
import org.jetbrains.kotlin.fir.declarations.utils.visibility
import org.jetbrains.kotlin.fir.resolve.providers.symbolProvider
import org.jetbrains.kotlin.fir.resolve.toClassSymbol
import org.jetbrains.kotlin.fir.resolve.toSymbol
import org.jetbrains.kotlin.fir.symbols.FirBasedSymbol
import org.jetbrains.kotlin.fir.symbols.SymbolInternals
import org.jetbrains.kotlin.fir.symbols.impl.FirCallableSymbol
import org.jetbrains.kotlin.fir.symbols.impl.FirClassLikeSymbol
import org.jetbrains.kotlin.fir.symbols.impl.FirClassSymbol
import org.jetbrains.kotlin.fir.symbols.impl.FirConstructorSymbol
import org.jetbrains.kotlin.fir.symbols.impl.FirFunctionSymbol
import org.jetbrains.kotlin.fir.symbols.impl.FirPropertyAccessorSymbol
import org.jetbrains.kotlin.fir.types.ConeKotlinType
import org.jetbrains.kotlin.fir.types.ConeKotlinTypeProjection
import org.jetbrains.kotlin.fir.types.abbreviatedType
import org.jetbrains.kotlin.fir.types.classLikeLookupTagIfAny
import org.jetbrains.kotlin.name.ClassId
import org.jetbrains.kotlin.name.FqName
import org.jetbrains.kotlin.name.Name

internal val PACKAGE_PRIVATE_CLASS_ID = ClassId(
    FqName("io.github.t31n.packageprivate"),
    Name.identifier("PackagePrivate"),
)

internal fun FirBasedSymbol<*>.hasPackagePrivateAnnotation(session: FirSession): Boolean {
    return hasAnnotation(PACKAGE_PRIVATE_CLASS_ID, session)
}

internal fun Visibility.isPrivateLike(): Boolean {
    return this == Visibilities.Private || this == Visibilities.PrivateToThis || this == Visibilities.Local
}

internal fun Visibility.isInvalidWithPackagePrivate(): Boolean {
    return this == Visibilities.Private ||
        this == Visibilities.PrivateToThis ||
        this == Visibilities.Protected
}

internal fun FirBasedSymbol<*>.packageFqNameOrNull(): FqName? = when (this) {
    is FirPropertyAccessorSymbol -> propertySymbol.packageFqNameOrNull()
    is FirClassLikeSymbol<*> -> if (isLocal) null else classId.packageFqName
    is FirCallableSymbol<*> -> if (isLocal) null else callableId?.packageName
    else -> null
}

internal fun formatPackageName(fqName: FqName): String {
    return if (fqName.isRoot) "<root>" else fqName.asString()
}

@OptIn(SymbolInternals::class)
internal fun CheckerContext.callerPackageFqName(): FqName {
    return containingFileSymbol?.fir?.packageDirective?.packageFqName ?: FqName.ROOT
}

/**
 * Finds the symbol that makes [this] effectively `@PackagePrivate`, or `null` if it is not.
 * Checks the symbol itself, then (for accessors) its owning property, then enclosing classes.
 */
internal fun FirBasedSymbol<*>.findEffectivePackagePrivateOwner(session: FirSession): FirBasedSymbol<*>? {
    if (hasPackagePrivateAnnotation(session)) return this

    if (this is FirPropertyAccessorSymbol) {
        val propertySymbol = propertySymbol
        if (propertySymbol.hasPackagePrivateAnnotation(session)) return propertySymbol
    }

    var currentClass: FirClassSymbol<*>? = when (this) {
        is FirPropertyAccessorSymbol -> propertySymbol.containingClassLookupTag()?.toClassSymbol(session)
        is FirConstructorSymbol -> resolvedReturnTypeRef.coneType.classLikeLookupTagIfAny?.toClassSymbol(session)
        is FirCallableSymbol<*> -> containingClassLookupTag()?.toClassSymbol(session)
        is FirClassLikeSymbol<*> -> findOuterClassSymbol(session)
        else -> null
    }

    while (currentClass != null) {
        if (currentClass.hasPackagePrivateAnnotation(session)) return currentClass
        currentClass = currentClass.findOuterClassSymbol(session)
    }

    return null
}

private fun FirClassLikeSymbol<*>.findOuterClassSymbol(session: FirSession): FirClassSymbol<*>? {
    val outerClassId = classId.outerClassId ?: return null
    return session.symbolProvider.getClassLikeSymbolByClassId(outerClassId) as? FirClassSymbol<*>
}

/**
 * Returns true if the current declaration or any of its enclosing declarations is already
 * private, local, or `@PackagePrivate` (so exposing a same-package `@PackagePrivate` type is safe).
 */
@OptIn(SymbolInternals::class)
internal fun CheckerContext.isInRestrictedContext(
    session: FirSession,
    declarationSymbol: FirBasedSymbol<*>? = null,
): Boolean {
    val allSymbols = buildList {
        addAll(containingDeclarations)
        if (declarationSymbol != null) add(declarationSymbol)
    }

    for (symbol in allSymbols) {
        if (symbol.hasPackagePrivateAnnotation(session)) return true
        when (symbol) {
            is FirClassLikeSymbol<*> -> {
                if (symbol.isLocal || symbol.visibility.isPrivateLike()) return true
            }
            is FirCallableSymbol<*> -> {
                if (symbol.isLocal || symbol.visibility.isPrivateLike()) return true
            }
            else -> {
                val fir = symbol.fir
                if (fir is FirMemberDeclaration && fir.visibility.isPrivateLike()) return true
            }
        }
    }
    return false
}

/**
 * Returns true if the current expression/type is inside the body of a non-private,
 * non-`@PackagePrivate` inline function (whose body may be inlined into callers in other packages).
 */
internal fun CheckerContext.isInPublicInlineFunction(session: FirSession): Boolean {
    val inlineFuncIndex = containingDeclarations.indexOfLast { symbol ->
        symbol is FirFunctionSymbol<*> && symbol.isInline
    }
    if (inlineFuncIndex < 0) return false

    // Check if the inline function itself or any of its enclosing declarations is private/local/@PackagePrivate.
    for (i in 0..inlineFuncIndex) {
        val symbol = containingDeclarations[i]
        if (symbol.hasPackagePrivateAnnotation(session)) return false
        when (symbol) {
            is FirClassLikeSymbol<*> -> {
                if (symbol.isLocal || symbol.visibility.isPrivateLike()) return false
            }
            is FirCallableSymbol<*> -> {
                if (symbol.isLocal || symbol.visibility.isPrivateLike()) return false
            }
        }
    }

    return true
}

/**
 * Collects all class-like symbols (including abbreviated typealiases and generic type arguments)
 * referenced by [this] type.
 */
internal fun ConeKotlinType.collectReferencedClassLikeSymbols(
    session: FirSession,
    visited: MutableSet<ConeKotlinType> = mutableSetOf(),
    out: MutableList<FirClassLikeSymbol<*>> = mutableListOf(),
): List<FirClassLikeSymbol<*>> {
    if (!visited.add(this)) return out

    // Check abbreviated typealias before expansion so `@PackagePrivate typealias` is detected.
    abbreviatedType?.let { abbreviated ->
        abbreviated.collectReferencedClassLikeSymbols(session, visited, out)
    }

    classLikeLookupTagIfAny?.toSymbol(session)?.let { symbol ->
        out.add(symbol)
    }

    for (arg in typeArguments) {
        if (arg is ConeKotlinTypeProjection) {
            arg.type.collectReferencedClassLikeSymbols(session, visited, out)
        }
    }

    return out
}
