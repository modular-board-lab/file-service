package com.dbwp031.fileservice.file.service

import com.dbwp031.fileservice.common.exception.BusinessException
import com.dbwp031.fileservice.common.exception.ErrorCode
import com.dbwp031.fileservice.common.exception.NotFoundException
import com.dbwp031.fileservice.common.security.UserContext
import com.dbwp031.fileservice.file.domain.FileMetadata
import com.dbwp031.fileservice.file.domain.FileStatus
import com.dbwp031.fileservice.file.dto.FileMetadataResponse
import com.dbwp031.fileservice.file.dto.FileUploadResponse
import com.dbwp031.fileservice.file.repository.FileMetadataRepository
import com.dbwp031.fileservice.storage.StorageProperties
import com.dbwp031.fileservice.storage.StorageService
import org.springframework.core.io.Resource
import org.springframework.stereotype.Service
import org.springframework.transaction.annotation.Transactional
import org.springframework.web.multipart.MultipartFile
import java.util.Locale
import java.util.UUID

@Service
class FileService(
    private val fileMetadataRepository: FileMetadataRepository,
    private val storageService: StorageService,
    private val storageProperties: StorageProperties,
) {

    @Transactional
    fun upload(file: MultipartFile, uploader: UserContext): FileUploadResponse {
        validate(file)
        val storedName = buildStoredName(file.originalFilename)
        val storedFile = storageService.store(file, storedName)

        val metadata = fileMetadataRepository.save(
            FileMetadata(
                originalName = file.originalFilename?.takeIf(String::isNotBlank) ?: storedName,
                storedName = storedFile.storedName,
                contentType = file.contentType?.takeIf(String::isNotBlank) ?: "application/octet-stream",
                size = file.size,
                storagePath = storedFile.storagePath,
                uploaderId = uploader.userId,
            ),
        )

        return FileUploadResponse.from(metadata)
    }

    @Transactional(readOnly = true)
    fun getMetadata(fileId: Long): FileMetadataResponse =
        FileMetadataResponse.from(findActiveFile(fileId))

    @Transactional(readOnly = true)
    fun download(fileId: Long): FileDownload {
        val metadata = findActiveFile(fileId)
        return FileDownload(
            metadata = metadata,
            resource = storageService.load(metadata.storagePath),
        )
    }

    @Transactional
    fun delete(fileId: Long, requester: UserContext) {
        val metadata = findActiveFile(fileId)
        if (metadata.uploaderId != requester.userId && !requester.hasRole("ADMIN")) {
            throw BusinessException(ErrorCode.FORBIDDEN)
        }
        metadata.delete()
        // TODO: Clean up physical files with a scheduled batch after retention policy is decided.
    }

    private fun findActiveFile(fileId: Long): FileMetadata =
        fileMetadataRepository.findByIdAndStatus(fileId, FileStatus.ACTIVE)
            ?: throw NotFoundException()

    private fun validate(file: MultipartFile) {
        if (file.isEmpty) {
            throw BusinessException(ErrorCode.INVALID_FILE, "File must not be empty")
        }
        if (file.size > storageProperties.maxFileSize.toBytes()) {
            throw BusinessException(ErrorCode.FILE_TOO_LARGE)
        }

        val contentType = file.contentType?.lowercase(Locale.ROOT)
        if (contentType == null || contentType !in storageProperties.allowedContentTypes.map { it.lowercase(Locale.ROOT) }) {
            throw BusinessException(ErrorCode.UNSUPPORTED_FILE_TYPE)
        }

        val extension = file.originalFilename
            ?.substringAfterLast('.', missingDelimiterValue = "")
            ?.lowercase(Locale.ROOT)
            ?.takeIf(String::isNotBlank)
        if (extension == null || extension !in storageProperties.allowedExtensions.map { it.lowercase(Locale.ROOT) }) {
            throw BusinessException(ErrorCode.UNSUPPORTED_FILE_TYPE)
        }
    }

    private fun buildStoredName(originalName: String?): String {
        val extension = originalName
            ?.substringAfterLast('.', missingDelimiterValue = "")
            ?.lowercase(Locale.ROOT)
            ?.takeIf(String::isNotBlank)

        return if (extension == null) {
            UUID.randomUUID().toString()
        } else {
            "${UUID.randomUUID()}.$extension"
        }
    }
}

data class FileDownload(
    val metadata: FileMetadata,
    val resource: Resource,
)
