// RUN_PIPELINE_TILL: FRONTEND

// MODULE: lib
// FILE: lib.kt
package com.example.a

import io.github.t31n.packageprivate.PackagePrivate

@PackagePrivate
fun libSecret(): String = "from-lib"

@PackagePrivate
class LibSecretClass

// MODULE: app(lib)
// FILE: samePkgInApp.kt
package com.example.a

fun okCrossModuleSamePkg(): String {
    val c = LibSecretClass()
    return libSecret() + c.hashCode()
}

// FILE: otherPkgInApp.kt
package com.example.b

import com.example.a.LibSecretClass
import com.example.a.libSecret

fun badCrossModuleOtherPkg(): String {
    val c = <!PACKAGE_PRIVATE_ACCESS!>LibSecretClass<!>()
    return <!PACKAGE_PRIVATE_ACCESS!>libSecret<!>() + c.hashCode()
}
