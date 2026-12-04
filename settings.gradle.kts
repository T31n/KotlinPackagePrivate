pluginManagement {
    repositories {
        mavenCentral()
        gradlePluginPortal()
    }
}

dependencyResolutionManagement {
    repositories {
        mavenCentral()
    }
}

rootProject.name = "kotlin-package-private"

include("compiler-plugin")
include("gradle-plugin")
include("plugin-annotations")
