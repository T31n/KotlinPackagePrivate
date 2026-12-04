// RUN_PIPELINE_TILL: FRONTEND

package com.example.a

import io.github.t31n.packageprivate.PackagePrivate

@PackagePrivate
open class Secret

@PackagePrivate
typealias SecretAlias = String

// Disallowed: public declarations exposing @PackagePrivate types
fun badReturn(): <!PACKAGE_PRIVATE_EXPOSED_TYPE!>Secret<!> = Secret()
fun badGenericReturn(): <!PACKAGE_PRIVATE_EXPOSED_TYPE!>List<Secret><!> = emptyList()
fun badParam(x: <!PACKAGE_PRIVATE_EXPOSED_TYPE!>Secret<!>) {}
fun <!PACKAGE_PRIVATE_EXPOSED_TYPE!>Secret<!>.badReceiver() {}
val badProp: <!PACKAGE_PRIVATE_EXPOSED_TYPE!>Secret<!> = Secret()
class BadSuper : <!PACKAGE_PRIVATE_EXPOSED_TYPE!>Secret<!>()
class BadBound<T : <!PACKAGE_PRIVATE_EXPOSED_TYPE!>Secret<!>>
typealias BadAlias = <!PACKAGE_PRIVATE_EXPOSED_TYPE!>Secret<!>
fun badAliasReturn(): <!PACKAGE_PRIVATE_EXPOSED_TYPE!>SecretAlias<!> = "x"

// Allowed: restricted declarations exposing @PackagePrivate types
@PackagePrivate
fun okPkgReturn(): Secret = Secret()

private fun okPrivateReturn(): Secret = Secret()

@PackagePrivate
class OkPkgClass(val s: Secret) : Secret() {
    fun member(x: Secret): Secret = x
}

private class OkPrivateClass(val s: Secret) : Secret()
