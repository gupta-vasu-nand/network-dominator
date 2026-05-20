package org.vng.networkdominator.util

import jakarta.servlet.http.HttpServletRequest
import mu.KotlinLogging
import java.net.InetAddress
import java.util.concurrent.*

object DeviceUtils {

    private val logger = KotlinLogging.logger {}
    private val executor = Executors.newSingleThreadExecutor()

    fun getClientIpAddress(request: HttpServletRequest): String {
        val headers = listOf(
            "X-Forwarded-For", "Proxy-Client-IP", "WL-Proxy-Client-IP", "HTTP_CLIENT_IP", "HTTP_X_FORWARDED_FOR"
        )

        for (header in headers) {
            val ip = request.getHeader(header)
            if (!ip.isNullOrEmpty() && ip != "unknown") {
                val firstIp = ip.split(",").first().trim()
                logger.debug { "Found IP from header $header: $firstIp" }
                return firstIp
            }
        }

        val remoteAddr = request.remoteAddr
        val finalIp = when (remoteAddr) {
            "0:0:0:0:0:0:0:1", "::1" -> "127.0.0.1"
            else -> remoteAddr
        }

        logger.debug { "Using remote address: $finalIp" }
        return finalIp
    }

    fun getHostnameWithTimeout(ip: String): String {
        return try {
            val future = executor.submit(Callable {
                InetAddress.getByName(ip).hostName
            })
            future.get(500, TimeUnit.MILLISECONDS)
        } catch (e: TimeoutException) {
            logger.debug { "Hostname resolution timeout for IP: $ip" }
            ip
        } catch (e: Exception) {
            logger.debug { "Hostname resolution failed for IP: $ip - ${e.message}" }
            ip
        }
    }

    fun parseUserAgent(userAgent: String): DeviceInfo {
        val ua = userAgent.lowercase()

        val deviceType = when {
            ua.contains("mobile") || (ua.contains("android") && ua.contains("mobi")) -> "MOBILE"
            ua.contains("tablet") || ua.contains("ipad") -> "TABLET"
            ua.contains("tv") || ua.contains("smart-tv") -> "TV"
            else -> "DESKTOP"
        }

        val browser = when {
            ua.contains("edg") || ua.contains("edge") -> "Edge"
            ua.contains("chrome") && !ua.contains("edg") -> "Chrome"
            ua.contains("firefox") -> "Firefox"
            ua.contains("safari") && !ua.contains("chrome") -> "Safari"
            ua.contains("opera") -> "Opera"
            else -> "Unknown"
        }

        val browserVersion = extractBrowserVersion(ua, browser)

        val os = when {
            ua.contains("windows nt 10") -> "Windows 10/11"
            ua.contains("windows nt 6.3") -> "Windows 8.1"
            ua.contains("windows nt 6.2") -> "Windows 8"
            ua.contains("windows nt 6.1") -> "Windows 7"
            ua.contains("windows") -> "Windows"
            ua.contains("mac os x") -> "macOS"
            ua.contains("linux") && !ua.contains("android") -> "Linux"
            ua.contains("android") -> "Android"
            ua.contains("ios") || ua.contains("iphone") || ua.contains("ipad") -> "iOS"
            else -> "Unknown"
        }

        val osVersion = extractOsVersion(ua, os)

        val deviceName = when (deviceType) {
            "MOBILE" -> if (ua.contains("iphone")) "iPhone" else "Mobile Device"
            "TABLET" -> if (ua.contains("ipad")) "iPad" else "Tablet"
            "TV" -> "Smart TV"
            else -> "Desktop"
        }

        return DeviceInfo(
            deviceName = deviceName,
            deviceType = deviceType,
            browser = browser,
            browserVersion = browserVersion,
            os = os,
            osVersion = osVersion,
            screenResolution = "Unknown"
        )
    }

    private fun extractBrowserVersion(ua: String, browser: String): String {
        return try {
            when (browser) {
                "Chrome" -> ua.substringAfter("chrome/").substringBefore(" ").substringBefore(".")
                "Firefox" -> ua.substringAfter("firefox/").substringBefore(" ").substringBefore(".")
                "Safari" -> ua.substringAfter("version/").substringBefore(" ").substringBefore(".")
                "Edge" -> ua.substringAfter("edg/").substringBefore(" ").substringBefore(".")
                else -> "Unknown"
            }
        } catch (e: Exception) {
            "Unknown"
        }
    }

    private fun extractOsVersion(ua: String, os: String): String {
        return try {
            when {
                os.startsWith("Windows") -> {
                    when {
                        ua.contains("windows nt 10") -> "10/11"
                        ua.contains("windows nt 6.3") -> "8.1"
                        ua.contains("windows nt 6.2") -> "8"
                        ua.contains("windows nt 6.1") -> "7"
                        else -> ""
                    }
                }

                os == "macOS" -> {
                    ua.substringAfter("mac os x ").substringBefore(";").substringBefore(" ").replace("_", ".")
                }

                os == "Android" -> {
                    ua.substringAfter("android ").substringBefore(";").substringBefore(" ")
                }

                os == "iOS" -> {
                    ua.substringAfter("os ").substringBefore(" ").substringBefore(" ").replace("_", ".")
                }

                else -> ""
            }
        } catch (e: Exception) {
            ""
        }
    }

    data class DeviceInfo(
        val deviceName: String,
        val deviceType: String,
        val browser: String,
        val browserVersion: String,
        val os: String,
        val osVersion: String,
        val screenResolution: String
    )
}