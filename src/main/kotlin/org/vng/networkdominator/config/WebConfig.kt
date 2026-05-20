package org.vng.networkdominator.config

import org.springframework.context.annotation.Configuration
import org.springframework.web.servlet.config.annotation.CorsRegistry
import org.springframework.web.servlet.config.annotation.InterceptorRegistry
import org.springframework.web.servlet.config.annotation.ResourceHandlerRegistry
import org.springframework.web.servlet.config.annotation.ViewControllerRegistry
import org.springframework.web.servlet.config.annotation.WebMvcConfigurer

@Configuration
class WebConfig(
    private val deviceTrackingInterceptor: DeviceTrackingInterceptor
) : WebMvcConfigurer {

    override fun addCorsMappings(registry: CorsRegistry) {
        registry.addMapping("/api/**")
            .allowedOrigins("*")
            .allowedMethods("GET", "POST", "PUT", "DELETE", "OPTIONS")
            .allowedHeaders("*")
            .maxAge(3600)
    }

    override fun addInterceptors(registry: InterceptorRegistry) {
        registry.addInterceptor(deviceTrackingInterceptor)
            .addPathPatterns("/api/**")
            .excludePathPatterns("/css/**", "/js/**", "/assets/**", "/*.html")
    }

    override fun addResourceHandlers(registry: ResourceHandlerRegistry) {
        // Explicitly map static resources
        registry.addResourceHandler("/css/**")
            .addResourceLocations("classpath:/static/css/")

        registry.addResourceHandler("/js/**")
            .addResourceLocations("classpath:/static/js/")

        registry.addResourceHandler("/assets/**")
            .addResourceLocations("classpath:/static/assets/")

        registry.addResourceHandler("/**")
            .addResourceLocations("classpath:/static/")
    }

    override fun addViewControllers(registry: ViewControllerRegistry) {
        // Map root to index.html
        registry.addViewController("/").setViewName("forward:/index.html")
    }
}