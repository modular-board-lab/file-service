package com.dbwp031.fileservice.common.exception

class NotFoundException(message: String = ErrorCode.FILE_NOT_FOUND.message) :
    BusinessException(ErrorCode.FILE_NOT_FOUND, message)
