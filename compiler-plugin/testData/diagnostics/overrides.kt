// RUN_PIPELINE_TILL: FRONTEND

// FILE: base.kt
package com.example.a

import io.github.t31n.packageprivate.PackagePrivate

open class Base {
    open fun publicMethod(): Int = 1

    @PackagePrivate
    open fun pkgMethod(): Int = 2

    @PackagePrivate
    open val pkgProp: Int = 3
}

class SamePkgSub : Base() {
    // Cannot weaken public -> @PackagePrivate
    <!PACKAGE_PRIVATE_CANNOT_WEAKEN_OVERRIDE!>@PackagePrivate
    override fun publicMethod(): Int = 10<!>

    // OK: widening @PackagePrivate -> public in same package (like Java)
    override fun pkgMethod(): Int = 20

    // OK: keeping @PackagePrivate in same package
    @PackagePrivate
    override val pkgProp: Int = 30
}

// FILE: otherPkg.kt
package com.example.b

import com.example.a.Base
import io.github.t31n.packageprivate.PackagePrivate

class OtherPkgSub : Base() {
    override fun publicMethod(): Int = 100

    <!PACKAGE_PRIVATE_OVERRIDE_FROM_OTHER_PACKAGE!>override fun pkgMethod(): Int = 200<!>

    <!PACKAGE_PRIVATE_OVERRIDE_FROM_OTHER_PACKAGE!>@PackagePrivate
    override val pkgProp: Int = 300<!>
}
