// RUN_PIPELINE_TILL: FRONTEND

// FILE: declarations.kt
package com.example.a

import io.github.t31n.packageprivate.PackagePrivate

@PackagePrivate
fun secretFun(): String = "fun"

@PackagePrivate
val secretVal: Int = 1

@PackagePrivate
var secretVar: Int = 2

@set:PackagePrivate
var publicGetSecretSet: Int = 3

@get:PackagePrivate
val secretGet: Int = 4

@PackagePrivate
open class SecretClass(val x: Int) {
    fun member(): Int = x
    class Nested
    companion object {
        fun comp(): Int = 10
    }
}

@PackagePrivate
object SecretObj {
    fun ping(): String = "pong"
}

@PackagePrivate
typealias SecretAlias = String

@PackagePrivate
annotation class SecretAnn

open class PublicHolder @PackagePrivate constructor(val id: Int) {
    constructor() : this(0)

    @PackagePrivate
    fun hiddenMethod(): Int = id

    @PackagePrivate
    var hiddenProp: String = "a"

    @set:PackagePrivate
    var memberSecretSet: Int = 5
}

// FILE: siblingPackage.kt
package com.example.b

import com.example.a.PublicHolder
import com.example.a.SecretAlias
import com.example.a.SecretAnn
import com.example.a.SecretClass
import com.example.a.SecretObj
import com.example.a.publicGetSecretSet
import com.example.a.secretFun
import com.example.a.secretGet
import com.example.a.secretVal
import com.example.a.secretVar

@<!PACKAGE_PRIVATE_ACCESS!>SecretAnn<!>
class AnnotatedBad

class BadPrimarySub(x: Int) : <!PACKAGE_PRIVATE_ACCESS!>PublicHolder(x)<!>

class BadSecondarySub : PublicHolder {
    constructor(x: Int) : <!PACKAGE_PRIVATE_ACCESS!>super<!>(x)
}

fun testSiblingPackage(any: Any, holder: PublicHolder) {
    <!PACKAGE_PRIVATE_ACCESS!>secretFun<!>()
    val v1 = <!PACKAGE_PRIVATE_ACCESS!>secretVal<!>
    <!PACKAGE_PRIVATE_ACCESS!>secretVar<!> = 10
    val v2 = <!PACKAGE_PRIVATE_ACCESS!>secretVar<!>

    // @set:PackagePrivate allows reading from other packages, blocks writing
    val okRead = publicGetSecretSet
    <!PACKAGE_PRIVATE_ACCESS!>publicGetSecretSet<!> = 20

    // @get:PackagePrivate blocks reading
    val badRead = <!PACKAGE_PRIVATE_ACCESS!>secretGet<!>

    val c = <!PACKAGE_PRIVATE_ACCESS!>SecretClass<!>(1)
    val n = <!PACKAGE_PRIVATE_ACCESS!>SecretClass<!>.Nested()
    val comp = <!PACKAGE_PRIVATE_ACCESS!>SecretClass<!>.comp()
    val obj = <!PACKAGE_PRIVATE_ACCESS!>SecretObj<!>.ping()
    val kclass = <!PACKAGE_PRIVATE_ACCESS!>SecretClass<!>::class
    val fnRef = ::<!PACKAGE_PRIVATE_ACCESS!>secretFun<!>

    val typed: <!PACKAGE_PRIVATE_ACCESS!>SecretClass?<!> = null
    val list: List<<!PACKAGE_PRIVATE_ACCESS!>SecretClass<!>> = emptyList()
    val alias: <!PACKAGE_PRIVATE_ACCESS!>SecretAlias<!> = "abc"
    val isCheck = any is <!PACKAGE_PRIVATE_ACCESS!>SecretClass<!>

    val badCtor = <!PACKAGE_PRIVATE_ACCESS!>PublicHolder<!>(42)
    val okCtor = PublicHolder()
    holder.<!PACKAGE_PRIVATE_ACCESS!>hiddenMethod<!>()
    val hp = <!PACKAGE_PRIVATE_ACCESS!>holder.hiddenProp<!>
    <!PACKAGE_PRIVATE_ACCESS!>holder.hiddenProp<!> = "x"
    val okMemberRead = holder.memberSecretSet
    <!PACKAGE_PRIVATE_ACCESS!>holder.memberSecretSet<!> = 9
}

// FILE: subPackage.kt
package com.example.a.sub

import com.example.a.secretFun
import com.example.a.SecretObj

fun testSubPackageCannotAccessParent() {
    <!PACKAGE_PRIVATE_ACCESS!>secretFun<!>()
    <!PACKAGE_PRIVATE_ACCESS!>SecretObj<!>.ping()
}
