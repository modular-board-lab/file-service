package com.dbwp031.fileservice.storage

import org.springframework.core.io.Resource
import org.springframework.web.multipart.MultipartFile

interface StorageService {
    fun store(file: MultipartFile, storedName: String): StoredFile

    fun load(storagePath: String): Resource
}
