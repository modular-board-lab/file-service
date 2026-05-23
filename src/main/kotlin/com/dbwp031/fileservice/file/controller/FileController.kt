package com.dbwp031.fileservice.file.controller

import com.dbwp031.fileservice.common.security.CurrentUser
import com.dbwp031.fileservice.common.security.UserContext
import com.dbwp031.fileservice.file.dto.FileMetadataResponse
import com.dbwp031.fileservice.file.dto.FileUploadResponse
import com.dbwp031.fileservice.file.service.FileService
import org.springframework.core.io.Resource
import org.springframework.http.ContentDisposition
import org.springframework.http.HttpHeaders
import org.springframework.http.MediaType
import org.springframework.http.ResponseEntity
import org.springframework.web.bind.annotation.DeleteMapping
import org.springframework.web.bind.annotation.GetMapping
import org.springframework.web.bind.annotation.PathVariable
import org.springframework.web.bind.annotation.PostMapping
import org.springframework.web.bind.annotation.RequestMapping
import org.springframework.web.bind.annotation.RequestPart
import org.springframework.web.bind.annotation.RestController
import org.springframework.web.multipart.MultipartFile
import java.nio.charset.StandardCharsets

@RestController
@RequestMapping("/files")
class FileController(
    private val fileService: FileService,
) {

    @PostMapping(consumes = [MediaType.MULTIPART_FORM_DATA_VALUE])
    fun upload(
        @RequestPart("file") file: MultipartFile,
        @CurrentUser user: UserContext,
    ): FileUploadResponse = fileService.upload(file, user)

    @GetMapping("/{fileId}")
    fun getMetadata(@PathVariable fileId: Long): FileMetadataResponse =
        fileService.getMetadata(fileId)

    @GetMapping("/{fileId}/download")
    fun download(@PathVariable fileId: Long): ResponseEntity<Resource> {
        val download = fileService.download(fileId)
        val contentType = runCatching { MediaType.parseMediaType(download.metadata.contentType) }
            .getOrDefault(MediaType.APPLICATION_OCTET_STREAM)

        return ResponseEntity.ok()
            .contentType(contentType)
            .contentLength(download.metadata.size)
            .header(
                HttpHeaders.CONTENT_DISPOSITION,
                ContentDisposition.attachment()
                    .filename(download.metadata.originalName, StandardCharsets.UTF_8)
                    .build()
                    .toString(),
            )
            .body(download.resource)
    }

    @DeleteMapping("/{fileId}")
    fun delete(
        @PathVariable fileId: Long,
        @CurrentUser user: UserContext,
    ): ResponseEntity<Void> {
        fileService.delete(fileId, user)
        return ResponseEntity.noContent().build()
    }
}
