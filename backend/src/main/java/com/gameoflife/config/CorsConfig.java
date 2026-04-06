package com.gameoflife.config;

import org.springframework.context.annotation.Configuration;
import org.springframework.web.servlet.config.annotation.CorsRegistry;
import org.springframework.web.servlet.config.annotation.WebMvcConfigurer;

/**
 * Global CORS (Cross-Origin Resource Sharing) configuration for the application.
 *
 * <p>Allows the Angular development server running on {@code http://localhost:4200}
 * to call the backend API.  When the application is deployed behind an nginx
 * reverse-proxy (see {@code frontend/nginx.conf}), the proxy forwards
 * {@code /api/**} requests on the same origin, so no browser CORS pre-flight
 * is needed in production.</p>
 */
@Configuration
public class CorsConfig implements WebMvcConfigurer {

    /** Origin of the Angular development server. */
    private static final String ANGULAR_DEV_ORIGIN = "http://localhost:4200";

    /**
     * Registers CORS mappings so that the Angular frontend can reach every
     * endpoint under {@code /api/**} during local development.
     *
     * @param registry the Spring MVC CORS registry to configure
     */
    @Override
    public void addCorsMappings(CorsRegistry registry) {
        registry.addMapping("/api/**")
                .allowedOrigins(ANGULAR_DEV_ORIGIN)
                .allowedMethods("GET", "POST", "PUT", "DELETE", "OPTIONS")
                .allowedHeaders("*");
    }
}
