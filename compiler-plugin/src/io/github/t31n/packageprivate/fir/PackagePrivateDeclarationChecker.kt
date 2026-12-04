package io.github.t31n.packageprivate.fir

import org.jetbrains.kotlin.KtFakeSourceElementKind
import org.jetbrains.kotlin.diagnostics.DiagnosticReporter
import org.jetbrains.kotlin.diagnostics.reportOn
import org.jetbrains.kotlin.fir.analysis.checkers.MppCheckerKind
import org.jetbrains.kotlin.fir.analysis.checkers.context.CheckerContext
import org.jetbrains.kotlin.fir.analysis.checkers.declaration.FirDeclarationChecker
import org.jetbrains.kotlin.fir.analysis.checkers.directOverriddenFunctionsSafe
import org.jetbrains.kotlin.fir.analysis.checkers.directOverriddenPropertiesSafe
import org.jetbrains.kotlin.fir.declarations.FirCallableDeclaration
import org.jetbrains.kotlin.fir.declarations.FirClass
import org.jetbrains.kotlin.fir.declarations.FirConstructor
import org.jetbrains.kotlin.fir.declarations.FirDeclaration
import org.jetbrains.kotlin.fir.declarations.FirFunction
import org.jetbrains.kotlin.fir.declarations.FirMemberDeclaration
import org.jetbrains.kotlin.fir.declarations.FirNamedFunction
import org.jetbrains.kotlin.fir.declarations.FirProperty
import org.jetbrains.kotlin.fir.declarations.FirPropertyAccessor
import org.jetbrains.kotlin.fir.declarations.FirRegularClass
import org.jetbrains.kotlin.fir.declarations.FirTypeAlias
import org.jetbrains.kotlin.fir.declarations.FirTypeParameter
import org.jetbrains.kotlin.fir.declarations.utils.isLocal
import org.jetbrains.kotlin.fir.declarations.utils.isOverride
import org.jetbrains.kotlin.fir.declarations.utils.visibility
import org.jetbrains.kotlin.fir.symbols.FirBasedSymbol
import org.jetbrains.kotlin.fir.symbols.impl.FirCallableSymbol
import org.jetbrains.kotlin.fir.types.FirResolvedTypeRef
import org.jetbrains.kotlin.fir.types.FirTypeRef

internal object PackagePrivateDeclarationChecker : FirDeclarationChecker<FirDeclaration>(MppCheckerKind.Common) {
    context(context: CheckerContext, reporter: DiagnosticReporter)
    override fun check(declaration: FirDeclaration) {
        val session = context.session
        val symbol = declaration.symbol

        // 1. Validate @PackagePrivate placement on the declaration itself.
        if (symbol.hasPackagePrivateAnnotation(session)) {
            checkPlacement(declaration)
        }

        // 2. Validate overrides (for functions and properties).
        if (declaration is FirCallableDeclaration && declaration.isOverride) {
            checkOverrides(declaration)
        }

        // 3. Validate that non-restricted declarations don't expose same-package @PackagePrivate types.
        checkExposedTypes(declaration)
    }

    context(context: CheckerContext, reporter: DiagnosticReporter)
    private fun checkPlacement(declaration: FirDeclaration) {
        val isLocalDeclaration = when (declaration) {
            is FirRegularClass -> declaration.isLocal
            is FirNamedFunction -> declaration.isLocal
            is FirProperty -> declaration.isLocal
            is FirTypeAlias -> declaration.isLocal
            else -> false
        }
        if (isLocalDeclaration) {
            reporter.reportOn(
                declaration.source,
                PackagePrivateErrors.PACKAGE_PRIVATE_ON_LOCAL_DECLARATION,
            )
            return
        }

        if (declaration is FirMemberDeclaration) {
            val visibility = declaration.visibility
            if (visibility.isInvalidWithPackagePrivate()) {
                reporter.reportOn(
                    declaration.source,
                    PackagePrivateErrors.PACKAGE_PRIVATE_ON_INVALID_VISIBILITY,
                    visibility.name,
                )
            }
        } else if (declaration is FirPropertyAccessor) {
            val visibility = declaration.visibility
            if (visibility.isInvalidWithPackagePrivate()) {
                reporter.reportOn(
                    declaration.source,
                    PackagePrivateErrors.PACKAGE_PRIVATE_ON_INVALID_VISIBILITY,
                    visibility.name,
                )
            }
        }
    }

    context(context: CheckerContext, reporter: DiagnosticReporter)
    private fun checkOverrides(declaration: FirCallableDeclaration) {
        val session = context.session
        val callerPkg = context.callerPackageFqName()
        val declSymbol = declaration.symbol
        val isSelfPackagePrivate = declSymbol.hasPackagePrivateAnnotation(session)

        val overriddenSymbols: List<FirCallableSymbol<*>> = when (declaration) {
            is FirNamedFunction -> declaration.symbol.directOverriddenFunctionsSafe()
            is FirProperty -> declaration.symbol.directOverriddenPropertiesSafe()
            else -> emptyList()
        }

        for (overridden in overriddenSymbols) {
            val overriddenOwner = overridden.findEffectivePackagePrivateOwner(session)
            if (overriddenOwner != null) {
                val targetPkg = overriddenOwner.packageFqNameOrNull()
                if (targetPkg != null && targetPkg != callerPkg) {
                    reporter.reportOn(
                        declaration.source,
                        PackagePrivateErrors.PACKAGE_PRIVATE_OVERRIDE_FROM_OTHER_PACKAGE,
                        overridden,
                        formatPackageName(targetPkg),
                    )
                }
            } else if (isSelfPackagePrivate) {
                reporter.reportOn(
                    declaration.source,
                    PackagePrivateErrors.PACKAGE_PRIVATE_CANNOT_WEAKEN_OVERRIDE,
                    declSymbol,
                    overridden,
                )
            }
        }
    }

    context(context: CheckerContext, reporter: DiagnosticReporter)
    private fun checkExposedTypes(declaration: FirDeclaration) {
        val session = context.session
        val symbol = declaration.symbol

        // Only check member/top-level declarations (skip property accessors, files, value params, etc.).
        if (declaration !is FirMemberDeclaration || declaration is FirPropertyAccessor) return
        if (context.isInRestrictedContext(session, symbol)) return

        val callerPkg = context.callerPackageFqName()

        fun checkTypeRef(typeRef: FirTypeRef?) {
            val resolved = typeRef as? FirResolvedTypeRef ?: return
            val reportSource = resolved.source?.takeUnless { it.kind is KtFakeSourceElementKind }
                ?: declaration.source
            val referenced = resolved.coneType.collectReferencedClassLikeSymbols(session)
            val reportedOwners = mutableSetOf<FirBasedSymbol<*>>()
            for (refSymbol in referenced) {
                val owner = refSymbol.findEffectivePackagePrivateOwner(session) ?: continue
                val targetPkg = owner.packageFqNameOrNull() ?: continue
                // Cross-package type usages are already reported by PackagePrivateTypeRefChecker.
                if (targetPkg == callerPkg && reportedOwners.add(owner)) {
                    reporter.reportOn(
                        reportSource,
                        PackagePrivateErrors.PACKAGE_PRIVATE_EXPOSED_TYPE,
                        owner,
                        formatPackageName(targetPkg),
                    )
                }
            }
        }

        when (declaration) {
            is FirClass -> {
                for (superTypeRef in declaration.superTypeRefs) {
                    checkTypeRef(superTypeRef)
                }
            }
            is FirTypeAlias -> {
                checkTypeRef(declaration.expandedTypeRef)
            }
            is FirConstructor -> {
                for (param in declaration.valueParameters) {
                    checkTypeRef(param.returnTypeRef)
                }
            }
            is FirFunction -> {
                checkTypeRef(declaration.returnTypeRef)
                checkTypeRef(declaration.receiverParameter?.typeRef)
                for (param in declaration.valueParameters) {
                    checkTypeRef(param.returnTypeRef)
                }
            }
            is FirProperty -> {
                checkTypeRef(declaration.returnTypeRef)
                checkTypeRef(declaration.receiverParameter?.typeRef)
            }
            else -> Unit
        }

        for (typeParamRef in declaration.typeParameters) {
            val typeParam = typeParamRef as? FirTypeParameter ?: continue
            for (bound in typeParam.bounds) {
                checkTypeRef(bound)
            }
        }
    }
}
