package io.github.t31n.packageprivate

import org.gradle.api.model.ObjectFactory
import org.gradle.api.provider.Property

open class PackagePrivateGradleExtension(objectFactory: ObjectFactory) {
    val enabled: Property<Boolean> = objectFactory.property(Boolean::class.java).convention(true)
}
