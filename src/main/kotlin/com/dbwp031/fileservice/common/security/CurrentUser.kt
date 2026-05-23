package com.dbwp031.fileservice.common.security

@Target(AnnotationTarget.VALUE_PARAMETER)
@Retention(AnnotationRetention.RUNTIME)
annotation class CurrentUser(
    val required: Boolean = true,
)
