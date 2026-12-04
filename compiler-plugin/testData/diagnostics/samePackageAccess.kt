// RUN_PIPELINE_TILL: BACKEND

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

open class PublicHolder @PackagePrivate constructor(val id: Int) {
    @PackagePrivate
    fun hiddenMethod(): Int = id

    @PackagePrivate
    var hiddenProp: String = "a"

    @PackagePrivate
    open fun overridable(): Int = 1
}

// FILE: callers.kt
package com.example.a

import io.github.t31n.packageprivate.PackagePrivate

@PackagePrivate
class SamePkgSub : SecretClass(1)

class SamePkgHolderSub : PublicHolder(2) {
    override fun overridable(): Int = 2
}

class SamePkgHolderSubKeepRestricted : PublicHolder(3) {
    @PackagePrivate
    override fun overridable(): Int = 3
}

fun useEverything(): Int {
    val a = secretFun()
    val b = secretVal
    secretVar = 99
    val c = secretVar
    publicGetSecretSet = 100
    val d = publicGetSecretSet
    val e = secretGet
    val s = SecretClass(5)
    val n = SecretClass.Nested()
    val comp = SecretClass.comp()
    val obj = SecretObj.ping()
    val alias: SecretAlias = "hi"
    val h = PublicHolder(7)
    val m = h.hiddenMethod()
    h.hiddenProp = "b"
    val fnRef = ::secretFun
    return a.length + b + c + d + e + s.member() + n.hashCode() + comp + obj.length + alias.length + m + fnRef().length
}
