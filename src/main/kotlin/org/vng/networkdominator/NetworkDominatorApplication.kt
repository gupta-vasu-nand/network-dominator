package org.vng.networkdominator

import org.springframework.boot.autoconfigure.SpringBootApplication
import org.springframework.boot.context.properties.ConfigurationPropertiesScan
import org.springframework.boot.runApplication
import org.springframework.scheduling.annotation.EnableAsync

@SpringBootApplication
@ConfigurationPropertiesScan
@EnableAsync
class NetworkDominatorApplication

fun main(args: Array<String>) {
    runApplication<NetworkDominatorApplication>(*args)
}