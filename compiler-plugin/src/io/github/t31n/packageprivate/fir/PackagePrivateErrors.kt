package io.github.t31n.packageprivate.fir

import com.intellij.psi.PsiElement
import org.jetbrains.kotlin.diagnostics.KtDiagnosticFactoryToRendererMap
import org.jetbrains.kotlin.diagnostics.KtDiagnosticsContainer
import org.jetbrains.kotlin.diagnostics.error0
import org.jetbrains.kotlin.diagnostics.error1
import org.jetbrains.kotlin.diagnostics.error2
import org.jetbrains.kotlin.diagnostics.rendering.BaseDiagnosticRendererFactory
import org.jetbrains.kotlin.diagnostics.rendering.CommonRenderers
import org.jetbrains.kotlin.fir.analysis.diagnostics.FirDiagnosticRenderers
import org.jetbrains.kotlin.fir.symbols.FirBasedSymbol

object PackagePrivateErrors : KtDiagnosticsContainer() {
    val PACKAGE_PRIVATE_ACCESS by error2<PsiElement, FirBasedSymbol<*>, String>()
    val PACKAGE_PRIVATE_ON_INVALID_VISIBILITY by error1<PsiElement, String>()
    val PACKAGE_PRIVATE_ON_LOCAL_DECLARATION by error0<PsiElement>()
    val PACKAGE_PRIVATE_CANNOT_WEAKEN_OVERRIDE by error2<PsiElement, FirBasedSymbol<*>, FirBasedSymbol<*>>()
    val PACKAGE_PRIVATE_OVERRIDE_FROM_OTHER_PACKAGE by error2<PsiElement, FirBasedSymbol<*>, String>()
    val PACKAGE_PRIVATE_EXPOSED_TYPE by error2<PsiElement, FirBasedSymbol<*>, String>()
    val PACKAGE_PRIVATE_FROM_PUBLIC_INLINE by error1<PsiElement, FirBasedSymbol<*>>()

    override fun getRendererFactory(): BaseDiagnosticRendererFactory = PackagePrivateErrorMessages
}

object PackagePrivateErrorMessages : BaseDiagnosticRendererFactory() {
    override val MAP: KtDiagnosticFactoryToRendererMap by KtDiagnosticFactoryToRendererMap("PackagePrivate") { map ->
        map.put(
            PackagePrivateErrors.PACKAGE_PRIVATE_ACCESS,
            "Cannot access ''{0}'': it is @PackagePrivate in package ''{1}''.",
            FirDiagnosticRenderers.DECLARATION_NAME,
            CommonRenderers.STRING,
        )
        map.put(
            PackagePrivateErrors.PACKAGE_PRIVATE_ON_INVALID_VISIBILITY,
            "@PackagePrivate cannot be applied to ''{0}'' visibility declarations.",
            CommonRenderers.STRING,
        )
        map.put(
            PackagePrivateErrors.PACKAGE_PRIVATE_ON_LOCAL_DECLARATION,
            "@PackagePrivate cannot be applied to local declarations.",
        )
        map.put(
            PackagePrivateErrors.PACKAGE_PRIVATE_CANNOT_WEAKEN_OVERRIDE,
            "Cannot weaken visibility: @PackagePrivate ''{0}'' cannot override non-@PackagePrivate ''{1}''.",
            FirDiagnosticRenderers.DECLARATION_NAME,
            FirDiagnosticRenderers.DECLARATION_NAME,
        )
        map.put(
            PackagePrivateErrors.PACKAGE_PRIVATE_OVERRIDE_FROM_OTHER_PACKAGE,
            "Cannot override ''{0}'': it is @PackagePrivate in package ''{1}''.",
            FirDiagnosticRenderers.DECLARATION_NAME,
            CommonRenderers.STRING,
        )
        map.put(
            PackagePrivateErrors.PACKAGE_PRIVATE_EXPOSED_TYPE,
            "Declaration exposes @PackagePrivate type ''{0}'' from package ''{1}''.",
            FirDiagnosticRenderers.DECLARATION_NAME,
            CommonRenderers.STRING,
        )
        map.put(
            PackagePrivateErrors.PACKAGE_PRIVATE_FROM_PUBLIC_INLINE,
            "Non-@PackagePrivate inline function cannot access @PackagePrivate ''{0}''.",
            FirDiagnosticRenderers.DECLARATION_NAME,
        )
    }
}
