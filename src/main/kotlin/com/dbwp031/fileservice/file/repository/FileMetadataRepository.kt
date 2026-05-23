package com.dbwp031.fileservice.file.repository

import com.dbwp031.fileservice.file.domain.FileMetadata
import com.dbwp031.fileservice.file.domain.FileStatus
import org.springframework.data.jpa.repository.JpaRepository

interface FileMetadataRepository : JpaRepository<FileMetadata, Long> {
    fun findByIdAndStatus(id: Long, status: FileStatus): FileMetadata?
}
