// RUN_PIPELINE_TILL: FRONTEND

package com.example.a

import io.github.t31n.packageprivate.PackagePrivate

<!PACKAGE_PRIVATE_ON_INVALID_VISIBILITY!>@PackagePrivate
private fun badPrivateFun() {}<!>

<!PACKAGE_PRIVATE_ON_INVALID_VISIBILITY!>@PackagePrivate
private class BadPrivateClass<!>

open class Holder {
    <!PACKAGE_PRIVATE_ON_INVALID_VISIBILITY!>@PackagePrivate
    protected fun badProtectedFun() {}<!>

    <!PACKAGE_PRIVATE_ON_INVALID_VISIBILITY!>@PackagePrivate
    private val badPrivateVal: Int = 1<!>

    // Valid: internal + @PackagePrivate (same package AND same module)
    @PackagePrivate
    internal fun okInternalFun() {}
}

fun outer() {
    <!PACKAGE_PRIVATE_ON_LOCAL_DECLARATION!>@PackagePrivate
    fun localFun() {}<!>

    <!PACKAGE_PRIVATE_ON_LOCAL_DECLARATION!>@PackagePrivate
    class LocalClass<!>

    localFun()
    LocalClass()
}
