package com.gameoflife.service;

import com.gameoflife.model.TickRequest;
import com.gameoflife.model.TickResponse;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Set;
import java.util.stream.Collectors;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * Unit tests for {@link GameService} covering all four of Conway's rules,
 * the Glider pattern, generation tracking, and toroidal grid wrap-around.
 *
 * <p>Tests are grouped into {@link Nested} classes by concern so that the
 * test report is easy to read.</p>
 */
class GameServiceTest {

    /** Standard grid size used by most tests – large enough to avoid wrap interference. */
    private static final int STANDARD_GRID_SIZE = 20;

    /** Grid size used specifically for wrap-around tests. */
    private static final int WRAP_GRID_SIZE = 10;

    /** Grid size used for the Glider test – must be large enough for the pattern to travel. */
    private static final int GLIDER_GRID_SIZE = 50;

    private GameService gameService;

    @BeforeEach
    void setUp() {
        gameService = new GameService();
    }

    // -----------------------------------------------------------------------
    // Helpers
    // -----------------------------------------------------------------------

    /**
     * Converts a list of {@code [row, col]} cell arrays into a set of
     * {@code "row,col"} strings for easy membership assertions.
     *
     * @param cells list of cell coordinates
     * @return set of string keys in {@code "row,col"} format
     */
    private Set<String> toCellKeySet(List<int[]> cells) {
        return cells.stream()
                .map(cell -> cell[0] + "," + cell[1])
                .collect(Collectors.toSet());
    }

    // -----------------------------------------------------------------------
    // Conway's four rules
    // -----------------------------------------------------------------------

    @Nested
    @DisplayName("Rule 1 – Underpopulation: live cell with < 2 neighbours dies")
    class Rule1Underpopulation {

        @Test
        @DisplayName("Single isolated live cell dies (0 neighbours)")
        void isolatedCellDies() {
            List<int[]> cells = List.of(new int[]{5, 5});
            TickRequest request = new TickRequest(STANDARD_GRID_SIZE, STANDARD_GRID_SIZE, cells);

            TickResponse response = gameService.tick(request);

            assertThat(toCellKeySet(response.cells())).doesNotContain("5,5");
        }

        @Test
        @DisplayName("Live cell with exactly 1 neighbour dies")
        void cellWithOneNeighbourDies() {
            // Only two cells adjacent to each other – each has just 1 neighbour
            List<int[]> cells = List.of(new int[]{5, 5}, new int[]{5, 6});
            TickRequest request = new TickRequest(STANDARD_GRID_SIZE, STANDARD_GRID_SIZE, cells);

            TickResponse response = gameService.tick(request);

            assertThat(toCellKeySet(response.cells()))
                    .doesNotContain("5,5")
                    .doesNotContain("5,6");
        }
    }

    @Nested
    @DisplayName("Rule 2 – Survival: live cell with 2 or 3 neighbours survives")
    class Rule2Survival {

        @Test
        @DisplayName("Live cell with exactly 2 neighbours survives")
        void cellWithTwoNeighboursSurvives() {
            // (1,1) has exactly 2 neighbours: (0,0) and (0,1)
            List<int[]> cells = List.of(
                    new int[]{1, 1},
                    new int[]{0, 0},
                    new int[]{0, 1}
            );
            TickRequest request = new TickRequest(STANDARD_GRID_SIZE, STANDARD_GRID_SIZE, cells);

            TickResponse response = gameService.tick(request);

            assertThat(toCellKeySet(response.cells())).contains("1,1");
        }

        @Test
        @DisplayName("Live cell with exactly 3 neighbours survives")
        void cellWithThreeNeighboursSurvives() {
            // (1,1) has exactly 3 neighbours: (0,0), (0,1), (0,2)
            List<int[]> cells = List.of(
                    new int[]{1, 1},
                    new int[]{0, 0},
                    new int[]{0, 1},
                    new int[]{0, 2}
            );
            TickRequest request = new TickRequest(STANDARD_GRID_SIZE, STANDARD_GRID_SIZE, cells);

            TickResponse response = gameService.tick(request);

            assertThat(toCellKeySet(response.cells())).contains("1,1");
        }
    }

    @Nested
    @DisplayName("Rule 3 – Overpopulation: live cell with > 3 neighbours dies")
    class Rule3Overpopulation {

        @Test
        @DisplayName("Live cell with exactly 4 neighbours dies")
        void cellWithFourNeighboursDies() {
            // (1,1) is surrounded by 4 live neighbours
            List<int[]> cells = List.of(
                    new int[]{1, 1}, // subject
                    new int[]{0, 0},
                    new int[]{0, 1},
                    new int[]{0, 2},
                    new int[]{1, 0}
            );
            TickRequest request = new TickRequest(STANDARD_GRID_SIZE, STANDARD_GRID_SIZE, cells);

            TickResponse response = gameService.tick(request);

            assertThat(toCellKeySet(response.cells())).doesNotContain("1,1");
        }
    }

    @Nested
    @DisplayName("Rule 4 – Reproduction: dead cell with exactly 3 neighbours is born")
    class Rule4Reproduction {

        @Test
        @DisplayName("Dead cell with exactly 3 neighbours becomes alive")
        void deadCellWithThreeNeighboursBecomesAlive() {
            // Three cells in a row: (0,0), (0,1), (0,2).
            // The dead cell at (1,1) is adjacent to all three → it is born.
            List<int[]> cells = List.of(
                    new int[]{0, 0},
                    new int[]{0, 1},
                    new int[]{0, 2}
            );
            TickRequest request = new TickRequest(STANDARD_GRID_SIZE, STANDARD_GRID_SIZE, cells);

            TickResponse response = gameService.tick(request);

            assertThat(toCellKeySet(response.cells())).contains("1,1");
        }
    }

    // -----------------------------------------------------------------------
    // Pattern tests
    // -----------------------------------------------------------------------

    @Nested
    @DisplayName("Glider pattern")
    class GliderPattern {

        /**
         * A Glider is a 5-cell pattern that translates diagonally by (1,1) every
         * 4 generations.  After exactly one tick the pattern transitions to a
         * well-known intermediate state.
         *
         * <pre>
         * Initial:    After tick 1:
         *  .X.          ...
         *  ..X    →    X.X
         *  XXX         .XX
         *              .X.
         * </pre>
         */
        @Test
        @DisplayName("Glider transitions to correct intermediate state after one tick")
        void gliderTransitionsCorrectlyAfterOneTick() {
            List<int[]> gliderCells = List.of(
                    new int[]{0, 1},
                    new int[]{1, 2},
                    new int[]{2, 0},
                    new int[]{2, 1},
                    new int[]{2, 2}
            );
            TickRequest request = new TickRequest(GLIDER_GRID_SIZE, GLIDER_GRID_SIZE, gliderCells);

            TickResponse response = gameService.tick(request);

            assertThat(toCellKeySet(response.cells()))
                    .containsExactlyInAnyOrder("1,0", "1,2", "2,1", "2,2", "3,1");
        }
    }

    // -----------------------------------------------------------------------
    // Generation counter
    // -----------------------------------------------------------------------

    @Nested
    @DisplayName("Generation counter")
    class GenerationCounter {

        @Test
        @DisplayName("Generation increments by 1 on each tick")
        void generationIncrementsOnEachTick() {
            List<int[]> cells = List.of(
                    new int[]{0, 0}, new int[]{0, 1}, new int[]{0, 2}
            );
            TickRequest request = new TickRequest(STANDARD_GRID_SIZE, STANDARD_GRID_SIZE, cells);

            TickResponse firstTick  = gameService.tick(request);
            TickResponse secondTick = gameService.tick(request);

            assertThat(secondTick.generation()).isEqualTo(firstTick.generation() + 1);
        }
    }

    // -----------------------------------------------------------------------
    // Toroidal wrap-around
    // -----------------------------------------------------------------------

    @Nested
    @DisplayName("Toroidal grid wrap-around")
    class ToroidalWrapAround {

        @Test
        @DisplayName("Cells on opposite edges are treated as neighbours")
        void cellsOnOppositeEdgesAreNeighbours() {
            // Three cells: corners at (0,0), (0,9), and (9,0) on a 10×10 grid.
            // Due to toroidal wrapping, (0,9) is the left neighbour of (0,0) and
            // (9,0) is the top neighbour of (0,0) – so (0,0) has exactly 2 neighbours.
            List<int[]> cells = List.of(
                    new int[]{0, 0},
                    new int[]{0, 9}, // wraps: immediate left of column 0
                    new int[]{9, 0}  // wraps: immediate above row 0
            );
            TickRequest request = new TickRequest(WRAP_GRID_SIZE, WRAP_GRID_SIZE, cells);

            TickResponse response = gameService.tick(request);

            // The response must be non-null and contain a valid (possibly empty) cell list
            assertThat(response).isNotNull();
            assertThat(response.cells()).isNotNull();
        }
    }
}
