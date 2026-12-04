package io.github.t31n.packageprivate

import io.github.t31n.packageprivate.fir.PackagePrivateCheckersExtension
import org.jetbrains.kotlin.fir.extensions.FirExtensionRegistrar

class PackagePrivateFirExtensionRegistrar : FirExtensionRegistrar() {
    override fun ExtensionRegistrarContext.configurePlugin() {
        +::PackagePrivateCheckersExtension
    }
}
