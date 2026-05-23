package com.dbwp031.fileservice.common.exception

import org.springframework.http.HttpStatus

enum class ErrorCode(
    val status: HttpStatus,
    val message: String,
) {
    MISSING_USER_CONTEXT(HttpStatus.UNAUTHORIZED, "User context header is required"),
    INVALID_USER_CONTEXT(HttpStatus.BAD_REQUEST, "Invalid user context header"),
    INVALID_FILE(HttpStatus.BAD_REQUEST, "Invalid file"),
    FILE_TOO_LARGE(HttpStatus.BAD_REQUEST, "File is too large"),
    UNSUPPORTED_FILE_TYPE(HttpStatus.BAD_REQUEST, "Unsupported file type"),
    FILE_NOT_FOUND(HttpStatus.NOT_FOUND, "File not found"),
    FORBIDDEN(HttpStatus.FORBIDDEN, "Forbidden"),
    INTERNAL_SERVER_ERROR(HttpStatus.INTERNAL_SERVER_ERROR, "Internal server error"),
}
