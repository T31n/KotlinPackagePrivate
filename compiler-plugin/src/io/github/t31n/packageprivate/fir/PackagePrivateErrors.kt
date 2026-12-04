package io.github.t31n.packageprivate.fir

import org.jetbrains.kotlin.diagnostics.KtDiagnosticFactory0
import org.jetbrains.kotlin.diagnostics.KtDiagnosticFactory1
import org.jetbrains.kotlin.diagnostics.KtDiagnosticFactory2
import org.jetbrains.kotlin.diagnostics.KtDiagnosticFactoryToRendererMap
import org.jetbrains.kotlin.diagnostics.KtDiagnosticsContainer
import org.jetbrains.kotlin.diagnostics.Severity
import org.jetbrains.kotlin.diagnostics.SourceElementPositioningStrategies
import org.jetbrains.kotlin.diagnostics.rendering.BaseDiagnosticRendererFactory
import org.jetbrains.kotlin.diagnostics.rendering.CommonRenderers
import org.jetbrains.kotlin.fir.analysis.diagnostics.FirDiagnosticRenderers
import org.jetbrains.kotlin.fir.symbols.FirBasedSymbol
import kotlin.reflect.KClass

object PackagePrivateErrors : KtDiagnosticsContainer() {
    /**
     * Resolve `PsiElement` dynamically so this JAR works identically under both:
     * - `kotlin-compiler-embeddable` (Gradle / Android), where it is shaded to `org.jetbrains.kotlin.com.intellij.psi.PsiElement`
     * - `kotlin-compiler` (IDE / test framework), where it is `com.intellij.psi.PsiElement`
     */
    private val psiElementClass: KClass<*> = run {
        val loader = PackagePrivateErrors::class.java.classLoader
        val resolved = listOf(
            "org.jetbrains.kotlin.com.intellij.psi.PsiElement",
            "com.intellij.psi.PsiElement",
        ).firstNotNullOfOrNull { className ->
            runCatching { Class.forName(className, false, loader) }.getOrNull()
        }
        resolved?.kotlin ?: Any::class
    }

    private fun error0(name: String): KtDiagnosticFactory0 = KtDiagnosticFactory0(
        name = name,
        severity = Severity.ERROR,
        defaultPositioningStrategy = SourceElementPositioningStrategies.DEFAULT,
        psiType = psiElementClass,
        rendererFactory = PackagePrivateErrorMessages,
    )

    private fun <A> error1(name: String): KtDiagnosticFactory1<A> = KtDiagnosticFactory1(
        name = name,
        severity = Severity.ERROR,
        defaultPositioningStrategy = SourceElementPositioningStrategies.DEFAULT,
        psiType = psiElementClass,
        rendererFactory = PackagePrivateErrorMessages,
    )

    private fun <A, B> error2(name: String): KtDiagnosticFactory2<A, B> = KtDiagnosticFactory2(
        name = name,
        severity = Severity.ERROR,
        defaultPositioningStrategy = SourceElementPositioningStrategies.DEFAULT,
        psiType = psiElementClass,
        rendererFactory = PackagePrivateErrorMessages,
    )

    val PACKAGE_PRIVATE_ACCESS: KtDiagnosticFactory2<FirBasedSymbol<*>, String> =
        error2("PACKAGE_PRIVATE_ACCESS")
    val PACKAGE_PRIVATE_ON_INVALID_VISIBILITY: KtDiagnosticFactory1<String> =
        error1("PACKAGE_PRIVATE_ON_INVALID_VISIBILITY")
    val PACKAGE_PRIVATE_ON_LOCAL_DECLARATION: KtDiagnosticFactory0 =
        error0("PACKAGE_PRIVATE_ON_LOCAL_DECLARATION")
    val PACKAGE_PRIVATE_CANNOT_WEAKEN_OVERRIDE: KtDiagnosticFactory2<FirBasedSymbol<*>, FirBasedSymbol<*>> =
        error2("PACKAGE_PRIVATE_CANNOT_WEAKEN_OVERRIDE")
    val PACKAGE_PRIVATE_OVERRIDE_FROM_OTHER_PACKAGE: KtDiagnosticFactory2<FirBasedSymbol<*>, String> =
        error2("PACKAGE_PRIVATE_OVERRIDE_FROM_OTHER_PACKAGE")
    val PACKAGE_PRIVATE_EXPOSED_TYPE: KtDiagnosticFactory2<FirBasedSymbol<*>, String> =
        error2("PACKAGE_PRIVATE_EXPOSED_TYPE")
    val PACKAGE_PRIVATE_FROM_PUBLIC_INLINE: KtDiagnosticFactory1<FirBasedSymbol<*>> =
        error1("PACKAGE_PRIVATE_FROM_PUBLIC_INLINE")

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
