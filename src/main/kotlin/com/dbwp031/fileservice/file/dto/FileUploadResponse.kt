package com.dbwp031.fileservice.file.dto

import com.dbwp031.fileservice.file.domain.FileMetadata

data class FileUploadResponse(
    val fileId: Long,
    val originalName: String,
    val contentType: String,
    val size: Long,
    val downloadUrl: String,
) {
    companion object {
        fun from(file: FileMetadata): FileUploadResponse =
            FileUploadResponse(
                fileId = file.id,
                originalName = file.originalName,
                contentType = file.contentType,
                size = file.size,
                downloadUrl = "/files/${file.id}/download",
            )
    }
}
