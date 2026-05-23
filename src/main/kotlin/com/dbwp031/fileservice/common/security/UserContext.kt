package com.dbwp031.fileservice.common.security

data class UserContext(
    val userId: Long,
    val roles: List<String>,
    val requestId: String?,
) {
    fun hasRole(role: String): Boolean =
        roles.any { it.equals(role, ignoreCase = true) }
}
