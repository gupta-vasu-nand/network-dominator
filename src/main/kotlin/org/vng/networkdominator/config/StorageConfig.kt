package org.vng.networkdominator.config

import org.springframework.boot.context.properties.ConfigurationProperties
import org.springframework.context.annotation.Bean
import org.springframework.context.annotation.Configuration
import java.nio.file.Path
import java.nio.file.Paths
import kotlin.io.path.createDirectories

@Configuration
@ConfigurationProperties(prefix = "file.storage")
class StorageConfig {
    lateinit var path: String

    @Bean
    fun storagePath(): Path {
        val storagePath = Paths.get(path)
        storagePath.createDirectories()
        return storagePath
    }
}