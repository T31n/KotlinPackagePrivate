// RUN_PIPELINE_TILL: FRONTEND

// FILE: declarations.kt
package com.example.a

import io.github.t31n.packageprivate.PackagePrivate

class Vec(val x: Int) {
    @PackagePrivate
    operator fun plus(other: Vec): Vec = Vec(x + other.x)

    @PackagePrivate
    operator fun invoke(): Int = x

    @PackagePrivate
    infix fun dot(other: Vec): Int = x * other.x

    @PackagePrivate
    operator fun component1(): Int = x
}

@PackagePrivate
val Vec.extVal: Int
    get() = x

@PackagePrivate
fun Vec.extFun(): Int = x

class OuterWithSecretCompanion {
    @PackagePrivate
    companion object {
        fun secretCompFun(): Int = 1
    }
}

@PackagePrivate
enum class SecretEnum {
    ONE,
    TWO,
}

class CtorPropHolder(
    @PackagePrivate val secretProp: Int,
    @set:PackagePrivate var counter: Int,
    @PackagePrivate var secretCounter: Int,
)

// FILE: samePkg.kt
package com.example.a

fun samePkgEdgeCases() {
    val a = Vec(1)
    val b = Vec(2)
    val sum = a + b
    val invoked = a()
    val dotted = a dot b
    val (cx) = a
    val ev = a.extVal
    val ef = a.extFun()
    val cf = OuterWithSecretCompanion.secretCompFun()
    val en = SecretEnum.ONE
    val holder = CtorPropHolder(10, 0, 0)
    val sp = holder.secretProp
    holder.counter += 1
    holder.counter++
    holder.secretCounter += 1
}

// FILE: otherPkg.kt
package com.example.b

import com.example.a.CtorPropHolder
import com.example.a.OuterWithSecretCompanion
import com.example.a.SecretEnum
import com.example.a.Vec
import com.example.a.extFun
import com.example.a.extVal

fun otherPkgEdgeCases() {
    val a = Vec(1)
    val b = Vec(2)
    val sum = a <!PACKAGE_PRIVATE_ACCESS!>+<!> b
    val invoked = <!PACKAGE_PRIVATE_ACCESS!>a<!>()
    val dotted = a <!PACKAGE_PRIVATE_ACCESS!>dot<!> b
    val (<!PACKAGE_PRIVATE_ACCESS!>cx<!>) = a
    val ev = <!PACKAGE_PRIVATE_ACCESS!>a.extVal<!>
    val ef = a.<!PACKAGE_PRIVATE_ACCESS!>extFun<!>()
    val cf = OuterWithSecretCompanion.<!PACKAGE_PRIVATE_ACCESS!>secretCompFun<!>()
    val en = <!PACKAGE_PRIVATE_ACCESS!>SecretEnum<!>.ONE

    // Constructor is public, only the properties are @PackagePrivate / @set:PackagePrivate
    val holder = CtorPropHolder(10, 0, 0)
    val sp = <!PACKAGE_PRIVATE_ACCESS!>holder.secretProp<!>
    val okRead = holder.counter
    <!PACKAGE_PRIVATE_ACCESS!>holder.counter<!> += 1
    <!PACKAGE_PRIVATE_ACCESS!>holder.counter<!>++
    <!PACKAGE_PRIVATE_ACCESS!>holder.secretCounter<!> += 1
}
