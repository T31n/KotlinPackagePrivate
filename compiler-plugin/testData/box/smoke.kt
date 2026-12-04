package com.example.a

import io.github.t31n.packageprivate.PackagePrivate

@PackagePrivate
fun secret(): String = "OK"

fun box(): String = secret()
