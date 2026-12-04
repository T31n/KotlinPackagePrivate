package io.github.t31n.packageprivate.fir

import org.jetbrains.kotlin.fir.FirSession
import org.jetbrains.kotlin.fir.analysis.checkers.declaration.DeclarationCheckers
import org.jetbrains.kotlin.fir.analysis.checkers.declaration.FirDeclarationChecker
import org.jetbrains.kotlin.fir.analysis.checkers.expression.ExpressionCheckers
import org.jetbrains.kotlin.fir.analysis.checkers.expression.FirExpressionChecker
import org.jetbrains.kotlin.fir.analysis.checkers.type.FirTypeChecker
import org.jetbrains.kotlin.fir.analysis.checkers.type.TypeCheckers
import org.jetbrains.kotlin.fir.analysis.extensions.FirAdditionalCheckersExtension
import org.jetbrains.kotlin.fir.declarations.FirDeclaration
import org.jetbrains.kotlin.fir.expressions.FirCall
import org.jetbrains.kotlin.fir.expressions.FirQualifiedAccessExpression
import org.jetbrains.kotlin.fir.expressions.FirResolvedQualifier
import org.jetbrains.kotlin.fir.expressions.FirVariableAssignment
import org.jetbrains.kotlin.fir.types.FirResolvedTypeRef

class PackagePrivateCheckersExtension(session: FirSession) : FirAdditionalCheckersExtension(session) {
    override val declarationCheckers: DeclarationCheckers = object : DeclarationCheckers() {
        override val basicDeclarationCheckers: Set<FirDeclarationChecker<FirDeclaration>> = setOf(
            PackagePrivateDeclarationChecker,
        )
    }

    override val expressionCheckers: ExpressionCheckers = object : ExpressionCheckers() {
        override val qualifiedAccessExpressionCheckers: Set<FirExpressionChecker<FirQualifiedAccessExpression>> = setOf(
            PackagePrivateQualifiedAccessChecker,
        )
        override val variableAssignmentCheckers: Set<FirExpressionChecker<FirVariableAssignment>> = setOf(
            PackagePrivateVariableAssignmentChecker,
        )
        override val resolvedQualifierCheckers: Set<FirExpressionChecker<FirResolvedQualifier>> = setOf(
            PackagePrivateResolvedQualifierChecker,
        )
        override val callCheckers: Set<FirExpressionChecker<FirCall>> = setOf(
            PackagePrivateDelegatedConstructorCallChecker,
        )
    }

    override val typeCheckers: TypeCheckers = object : TypeCheckers() {
        override val resolvedTypeRefCheckers: Set<FirTypeChecker<FirResolvedTypeRef>> = setOf(
            PackagePrivateTypeRefChecker,
        )
    }
}
