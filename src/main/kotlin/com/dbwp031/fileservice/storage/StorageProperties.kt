package com.dbwp031.fileservice.storage

import org.springframework.boot.context.properties.ConfigurationProperties
import org.springframework.util.unit.DataSize

@ConfigurationProperties(prefix = "file.storage")
data class StorageProperties(
    val type: String = "local",
    val localRootPath: String = "./uploads",
    val maxFileSize: DataSize = DataSize.ofMegabytes(10),
    val allowedContentTypes: List<String> = listOf(
        "image/jpeg",
        "image/png",
        "image/gif",
        "application/pdf",
        "text/plain",
    ),
    val allowedExtensions: List<String> = listOf("jpg", "jpeg", "png", "gif", "pdf", "txt"),
)
