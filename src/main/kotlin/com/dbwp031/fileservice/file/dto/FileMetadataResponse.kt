package com.dbwp031.fileservice.file.dto

import com.dbwp031.fileservice.file.domain.FileMetadata
import com.dbwp031.fileservice.file.domain.FileStatus

data class FileMetadataResponse(
    val fileId: Long,
    val originalName: String,
    val contentType: String,
    val size: Long,
    val status: FileStatus,
    val uploaderId: Long,
    val downloadUrl: String,
) {
    companion object {
        fun from(file: FileMetadata): FileMetadataResponse =
            FileMetadataResponse(
                fileId = file.id,
                originalName = file.originalName,
                contentType = file.contentType,
                size = file.size,
                status = file.status,
                uploaderId = file.uploaderId,
                downloadUrl = "/files/${file.id}/download",
            )
    }
}
