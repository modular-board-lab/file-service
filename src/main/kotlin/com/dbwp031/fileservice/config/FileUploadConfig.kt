package com.dbwp031.fileservice.config

import com.dbwp031.fileservice.storage.StorageProperties
import org.springframework.boot.web.servlet.MultipartConfigFactory
import org.springframework.context.annotation.Bean
import org.springframework.context.annotation.Configuration
import org.springframework.util.unit.DataSize
import jakarta.servlet.MultipartConfigElement

@Configuration
class FileUploadConfig(
    private val storageProperties: StorageProperties,
) {
    @Bean
    fun multipartConfigElement(): MultipartConfigElement {
        val factory = MultipartConfigFactory()
        val maxSize: DataSize = storageProperties.maxFileSize
        factory.setMaxFileSize(maxSize)
        factory.setMaxRequestSize(maxSize)
        return factory.createMultipartConfig()
    }
}
