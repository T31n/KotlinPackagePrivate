package io.github.t31n.packageprivate.fir

import org.jetbrains.kotlin.KtFakeSourceElementKind
import org.jetbrains.kotlin.KtSourceElement
import org.jetbrains.kotlin.diagnostics.DiagnosticReporter
import org.jetbrains.kotlin.diagnostics.reportOn
import org.jetbrains.kotlin.fir.analysis.checkers.MppCheckerKind
import org.jetbrains.kotlin.fir.analysis.checkers.context.CheckerContext
import org.jetbrains.kotlin.fir.analysis.checkers.expression.FirExpressionChecker
import org.jetbrains.kotlin.fir.analysis.checkers.type.FirTypeChecker
import org.jetbrains.kotlin.fir.expressions.FirCall
import org.jetbrains.kotlin.fir.expressions.FirDelegatedConstructorCall
import org.jetbrains.kotlin.fir.expressions.FirDesugaredAssignmentValueReferenceExpression
import org.jetbrains.kotlin.fir.expressions.FirQualifiedAccessExpression
import org.jetbrains.kotlin.fir.expressions.FirResolvable
import org.jetbrains.kotlin.fir.expressions.FirResolvedQualifier
import org.jetbrains.kotlin.fir.expressions.FirVariableAssignment
import org.jetbrains.kotlin.fir.references.toResolvedCallableSymbol
import org.jetbrains.kotlin.fir.references.toResolvedConstructorSymbol
import org.jetbrains.kotlin.fir.references.toResolvedPropertySymbol
import org.jetbrains.kotlin.fir.resolve.toSymbol
import org.jetbrains.kotlin.fir.symbols.FirBasedSymbol
import org.jetbrains.kotlin.fir.symbols.impl.FirPropertyAccessorSymbol
import org.jetbrains.kotlin.fir.symbols.impl.FirPropertySymbol
import org.jetbrains.kotlin.fir.types.FirResolvedTypeRef
import org.jetbrains.kotlin.fir.types.abbreviatedType
import org.jetbrains.kotlin.fir.types.classLikeLookupTagIfAny

context(context: CheckerContext, reporter: DiagnosticReporter)
private fun checkSymbolAccess(
    symbol: FirBasedSymbol<*>,
    source: KtSourceElement?,
): Boolean {
    val session = context.session
    val owner = symbol.findEffectivePackagePrivateOwner(session) ?: return false
    val targetPkg = owner.packageFqNameOrNull() ?: return false
    val callerPkg = context.callerPackageFqName()
    val reportedSymbol = if (symbol is FirPropertyAccessorSymbol) symbol.propertySymbol else symbol

    if (callerPkg != targetPkg) {
        reporter.reportOn(
            source,
            PackagePrivateErrors.PACKAGE_PRIVATE_ACCESS,
            reportedSymbol,
            formatPackageName(targetPkg),
        )
        return true
    }

    if (context.isInPublicInlineFunction(session)) {
        reporter.reportOn(
            source,
            PackagePrivateErrors.PACKAGE_PRIVATE_FROM_PUBLIC_INLINE,
            reportedSymbol,
        )
        return true
    }

    return false
}

internal object PackagePrivateQualifiedAccessChecker :
    FirExpressionChecker<FirQualifiedAccessExpression>(MppCheckerKind.Common) {

    context(context: CheckerContext, reporter: DiagnosticReporter)
    override fun check(expression: FirQualifiedAccessExpression) {
        val targetSymbol = expression.calleeReference.toResolvedCallableSymbol() ?: return
        val session = context.session

        // Skip if this is the lValue of a FirVariableAssignment; VariableAssignmentChecker handles it.
        if (context.callsOrAssignments.any { it is FirVariableAssignment && it.lValue === expression }) {
            return
        }

        // If the receiver is a resolved qualifier to a @PackagePrivate class and this member itself
        // is NOT directly annotated @PackagePrivate, avoid double-reporting (ResolvedQualifierChecker reports it).
        val explicitReceiver = expression.explicitReceiver
        if (explicitReceiver is FirResolvedQualifier) {
            val receiverSymbol = explicitReceiver.symbol
            if (receiverSymbol != null &&
                receiverSymbol.findEffectivePackagePrivateOwner(session) != null &&
                !targetSymbol.hasPackagePrivateAnnotation(session) &&
                !(targetSymbol is FirPropertySymbol && targetSymbol.getterSymbol?.hasPackagePrivateAnnotation(session) == true)
            ) {
                return
            }
        }

        val source = expression.calleeReference.source?.takeUnless { it.kind is KtFakeSourceElementKind }
            ?: expression.source

        if (checkSymbolAccess(targetSymbol, source)) return

        // For property reads, also check @get:PackagePrivate on the getter.
        if (targetSymbol is FirPropertySymbol) {
            val getter = targetSymbol.getterSymbol
            if (getter != null && getter.hasPackagePrivateAnnotation(session)) {
                checkSymbolAccess(getter, source)
            }
        }
    }
}

internal object PackagePrivateVariableAssignmentChecker :
    FirExpressionChecker<FirVariableAssignment>(MppCheckerKind.Common) {

    context(context: CheckerContext, reporter: DiagnosticReporter)
    override fun check(expression: FirVariableAssignment) {
        val rawLValue = expression.lValue
        val isDesugaredCompound = rawLValue is FirDesugaredAssignmentValueReferenceExpression
        val unwrappedLValue = if (isDesugaredCompound) rawLValue.expressionRef.value else rawLValue
        val calleeReference = (unwrappedLValue as? FirResolvable)?.calleeReference ?: return
        val propertySymbol = calleeReference.toResolvedPropertySymbol() ?: return
        val session = context.session
        val source = calleeReference.source?.takeUnless { it.kind is KtFakeSourceElementKind }
            ?: unwrappedLValue.source?.takeUnless { it.kind is KtFakeSourceElementKind }
            ?: rawLValue.source
            ?: expression.source

        // For desugared compound assignments (`+=`, `++`), the read side already checks the property itself,
        // so only check the property here when it wasn't desugared (avoiding duplicate reports).
        if (!isDesugaredCompound) {
            if (checkSymbolAccess(propertySymbol, source)) return
        } else if (propertySymbol.findEffectivePackagePrivateOwner(session) != null) {
            return
        }

        // Check @set:PackagePrivate on the setter.
        val setter = propertySymbol.setterSymbol
        if (setter != null && setter.hasPackagePrivateAnnotation(session)) {
            checkSymbolAccess(setter, source)
        }
    }
}

internal object PackagePrivateResolvedQualifierChecker :
    FirExpressionChecker<FirResolvedQualifier>(MppCheckerKind.Common) {

    context(context: CheckerContext, reporter: DiagnosticReporter)
    override fun check(expression: FirResolvedQualifier) {
        val symbol = expression.symbol ?: return
        if (expression.source?.kind is KtFakeSourceElementKind) return
        checkSymbolAccess(symbol, expression.source)
    }
}

internal object PackagePrivateDelegatedConstructorCallChecker :
    FirExpressionChecker<FirCall>(MppCheckerKind.Common) {

    context(context: CheckerContext, reporter: DiagnosticReporter)
    override fun check(expression: FirCall) {
        if (expression !is FirDelegatedConstructorCall) return
        val constructorSymbol = expression.calleeReference.toResolvedConstructorSymbol() ?: return
        val source = expression.calleeReference.source?.takeUnless { it.kind is KtFakeSourceElementKind }
            ?: expression.source
        checkSymbolAccess(constructorSymbol, source)
    }
}

internal object PackagePrivateTypeRefChecker :
    FirTypeChecker<FirResolvedTypeRef>(MppCheckerKind.Common) {

    context(context: CheckerContext, reporter: DiagnosticReporter)
    override fun check(typeRef: FirResolvedTypeRef) {
        if (typeRef.source == null || typeRef.source?.kind is KtFakeSourceElementKind) return

        val session = context.session
        // Check only this typeRef's direct symbol (and abbreviated typealias); FIR visits type arguments separately.
        val directSymbols = buildList {
            typeRef.coneType.abbreviatedType?.classLikeLookupTagIfAny?.toSymbol(session)?.let(::add)
            typeRef.coneType.classLikeLookupTagIfAny?.toSymbol(session)?.let(::add)
        }
        val reported = mutableSetOf<FirBasedSymbol<*>>()
        for (symbol in directSymbols) {
            val owner = symbol.findEffectivePackagePrivateOwner(session) ?: continue
            if (reported.add(owner)) {
                checkSymbolAccess(symbol, typeRef.source)
            }
        }
    }
}
