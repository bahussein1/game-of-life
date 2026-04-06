package com.gameoflife;

import io.swagger.v3.oas.annotations.OpenAPIDefinition;
import io.swagger.v3.oas.annotations.info.Info;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;

/**
 * Entry point for the Conway's Game of Life Spring Boot application.
 *
 * <p>The application exposes a stateless REST API that computes a single
 * generation tick of Conway's Game of Life given the current live-cell
 * coordinates and grid dimensions.</p>
 *
 * <p>Swagger UI is available at
 * <a href="http://localhost:8080/swagger-ui.html">http://localhost:8080/swagger-ui.html</a>
 * when the application is running.</p>
 */
@SpringBootApplication
@OpenAPIDefinition(
        info = @Info(
                title = "Conway's Game of Life API",
                version = "1.0.0",
                description = "Stateless REST API that advances the Game of Life by one generation per request."
        )
)
public class GameOfLifeApplication {

    /**
     * Application entry point.
     *
     * @param args command-line arguments passed to {@link SpringApplication}
     */
    public static void main(String[] args) {
        SpringApplication.run(GameOfLifeApplication.class, args);
    }
}
