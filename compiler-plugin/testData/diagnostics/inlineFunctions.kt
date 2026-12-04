// RUN_PIPELINE_TILL: FRONTEND

package com.example.a

import io.github.t31n.packageprivate.PackagePrivate

@PackagePrivate
fun secretHelper(): Int = 42

inline fun publicInline(block: () -> Int): Int {
    return <!PACKAGE_PRIVATE_FROM_PUBLIC_INLINE!>secretHelper<!>() + block()
}

internal inline fun internalInline(block: () -> Int): Int {
    return <!PACKAGE_PRIVATE_FROM_PUBLIC_INLINE!>secretHelper<!>() + block()
}

@PackagePrivate
inline fun pkgPrivateInline(block: () -> Int): Int {
    return secretHelper() + block()
}

private inline fun privateInline(block: () -> Int): Int {
    return secretHelper() + block()
}

@PackagePrivate
class PkgPrivateContainer {
    inline fun memberInline(block: () -> Int): Int = secretHelper() + block()
}
