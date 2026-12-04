plugins {
    alias(libs.plugins.kotlin.jvm) apply false
    alias(libs.plugins.buildconfig) apply false
}

val projectGroup = providers.gradleProperty("group").orElse("io.github.t31n.packageprivate").get()
val projectVersion = providers.gradleProperty("version").orElse("0.1.0-SNAPSHOT").get()

allprojects {
    group = projectGroup
    version = projectVersion
}
