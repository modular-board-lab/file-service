package com.dbwp031.fileservice.storage

import com.dbwp031.fileservice.common.exception.BusinessException
import com.dbwp031.fileservice.common.exception.ErrorCode
import org.springframework.core.io.Resource
import org.springframework.core.io.UrlResource
import org.springframework.stereotype.Service
import org.springframework.web.multipart.MultipartFile
import java.nio.file.Files
import java.nio.file.Path
import java.nio.file.StandardCopyOption

@Service
class LocalStorageService(
    private val properties: StorageProperties,
) : StorageService {
    private val rootPath: Path = Path.of(properties.localRootPath).toAbsolutePath().normalize()

    override fun store(file: MultipartFile, storedName: String): StoredFile {
        Files.createDirectories(rootPath)

        val target = rootPath.resolve(storedName).normalize()
        if (!target.startsWith(rootPath)) {
            throw BusinessException(ErrorCode.INVALID_FILE, "Invalid storage path")
        }

        file.inputStream.use { input ->
            Files.copy(input, target, StandardCopyOption.REPLACE_EXISTING)
        }

        return StoredFile(
            storedName = storedName,
            storagePath = rootPath.relativize(target).toString(),
        )
    }

    override fun load(storagePath: String): Resource {
        val path = rootPath.resolve(storagePath).normalize()
        if (!path.startsWith(rootPath)) {
            throw BusinessException(ErrorCode.INVALID_FILE, "Invalid storage path")
        }

        val resource = UrlResource(path.toUri())
        if (!resource.exists() || !resource.isReadable) {
            throw BusinessException(ErrorCode.FILE_NOT_FOUND, "Stored file not found")
        }
        return resource
    }
}
