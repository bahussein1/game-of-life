package com.gameoflife.controller;

import com.gameoflife.model.TickRequest;
import com.gameoflife.model.TickResponse;
import com.gameoflife.service.GameService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * REST controller that exposes the Game of Life simulation endpoints.
 *
 * <p>All endpoints are prefixed with {@code /api/game}.  The controller is
 * intentionally thin: it delegates every business decision to
 * {@link GameService} and is responsible only for HTTP request/response
 * mapping.</p>
 */
@RestController
@RequestMapping("/api/game")
@Tag(name = "Game of Life", description = "Endpoints for advancing and resetting the Game of Life simulation")
public class GameController {

    private final GameService gameService;

    /**
     * Constructs the controller with its required service dependency.
     *
     * @param gameService the service that encapsulates Game of Life logic
     */
    public GameController(GameService gameService) {
        this.gameService = gameService;
    }

    /**
     * Advances the simulation by exactly one generation.
     *
     * <p>The caller supplies the full set of currently live cells together
     * with the grid dimensions.  The backend applies Conway's four rules and
     * returns the resulting live-cell coordinates plus the incremented
     * generation counter.</p>
     *
     * @param request the current grid state (width, height, live cells)
     * @return {@code 200 OK} with the next-generation grid state and
     *         generation number
     */
    @PostMapping("/tick")
    @Operation(
            summary = "Advance one generation",
            description = "Applies Conway's Game of Life rules to the supplied live-cell set " +
                          "and returns the resulting state after one generation tick. " +
                          "The grid wraps toroidally."
    )
    public ResponseEntity<TickResponse> tick(@RequestBody TickRequest request) {
        TickResponse response = gameService.tick(request);
        return ResponseEntity.ok(response);
    }

    /**
     * Resets the server-side generation counter back to zero.
     *
     * <p>Call this whenever the client starts a fresh simulation so that the
     * generation number displayed in the UI stays in sync with the backend.</p>
     *
     * @return {@code 200 OK} with an empty body
     */
    @PostMapping("/reset")
    @Operation(
            summary = "Reset generation counter",
            description = "Resets the server-side generation counter to 0. " +
                          "Should be called whenever the client clears or restarts the grid."
    )
    public ResponseEntity<Void> reset() {
        gameService.resetGeneration();
        return ResponseEntity.ok().build();
    }
}
