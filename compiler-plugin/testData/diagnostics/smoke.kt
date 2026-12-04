// RUN_PIPELINE_TILL: BACKEND

package com.example.a

import io.github.t31n.packageprivate.PackagePrivate

@PackagePrivate
fun secret(): String = "ok"

fun caller(): String = secret()

/* GENERATED_FIR_TAGS: functionDeclaration, stringLiteral */
