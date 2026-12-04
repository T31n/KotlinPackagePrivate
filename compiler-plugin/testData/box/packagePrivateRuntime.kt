// FILE: secret.kt
package com.example.a

import io.github.t31n.packageprivate.PackagePrivate

@PackagePrivate
open class SecretBox @PackagePrivate constructor(private val prefix: String) {
    @PackagePrivate
    open fun format(value: String): String = "$prefix$value"
}

@set:PackagePrivate
var state: String = "INIT"

// FILE: main.kt
package com.example.a

import io.github.t31n.packageprivate.PackagePrivate

@PackagePrivate
class CustomBox : SecretBox("O") {
    override fun format(value: String): String = super.format(value)
}

fun box(): String {
    state = "K"
    return CustomBox().format(state)
}
