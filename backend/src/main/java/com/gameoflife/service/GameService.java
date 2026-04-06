package com.gameoflife.service;

import com.gameoflife.model.TickRequest;
import com.gameoflife.model.TickResponse;
import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.atomic.AtomicInteger;

/**
 * Core service that implements Conway's Game of Life rules.
 *
 * <p>The algorithm is <em>neighbour-count driven</em>: rather than iterating
 * over every cell in the grid (which would be expensive on a large or infinite
 * grid), it only visits cells that <em>neighbour</em> at least one live cell.
 * This keeps the time complexity proportional to the number of live cells
 * rather than the grid area.</p>
 *
 * <h2>Conway's four rules</h2>
 * <ol>
 *   <li><strong>Underpopulation</strong> – a live cell with &lt; 2 live
 *       neighbours dies.</li>
 *   <li><strong>Survival</strong> – a live cell with 2 or 3 live neighbours
 *       survives to the next generation.</li>
 *   <li><strong>Overpopulation</strong> – a live cell with &gt; 3 live
 *       neighbours dies.</li>
 *   <li><strong>Reproduction</strong> – a dead cell with exactly 3 live
 *       neighbours becomes alive.</li>
 * </ol>
 *
 * <p>The grid wraps <em>toroidally</em>: cells on the right edge are adjacent
 * to cells on the left edge, and cells on the bottom edge are adjacent to
 * cells on the top edge.</p>
 */
@Service
public class GameService {

    // -----------------------------------------------------------------------
    // Survival / reproduction thresholds (Conway's rules)
    // -----------------------------------------------------------------------

    /** Minimum number of live neighbours required for a live cell to survive. */
    private static final int MIN_NEIGHBOURS_TO_SURVIVE = 2;

    /** Maximum number of live neighbours a live cell can have without dying of overpopulation. */
    private static final int MAX_NEIGHBOURS_TO_SURVIVE = 3;

    /** Exact number of live neighbours a dead cell must have to be born. */
    private static final int NEIGHBOURS_TO_REPRODUCE = 3;

    /** Number of Moore-neighbourhood offsets (all 8 surrounding cells). */
    private static final int MOORE_NEIGHBOUR_COUNT = 8;

    // -----------------------------------------------------------------------
    // State
    // -----------------------------------------------------------------------

    /**
     * Monotonically increasing counter tracking how many generations have been
     * computed since the last {@link #resetGeneration()} call.
     * Uses {@link AtomicInteger} to be safe under concurrent requests.
     */
    private final AtomicInteger generation = new AtomicInteger(0);

    // -----------------------------------------------------------------------
    // Public API
    // -----------------------------------------------------------------------

    /**
     * Advances the simulation by one generation and returns the resulting
     * live-cell set together with the new generation number.
     *
     * <p>Algorithm overview:
     * <ol>
     *   <li>Convert the incoming live-cell list into a {@link Set} for O(1)
     *       membership checks.</li>
     *   <li>For every live cell, increment a neighbour-count for each of its
     *       eight Moore-neighbourhood cells (wrapping toroidally).</li>
     *   <li>Evaluate Conway's rules on every cell that appeared at least once
     *       in the neighbour map – these are the only cells whose state can
     *       change.</li>
     * </ol>
     * </p>
     *
     * @param request the current grid state containing width, height, and the
     *                list of live cell coordinates as {@code [row, col]} pairs
     * @return the next-generation grid state with the incremented generation
     *         counter
     */
    public TickResponse tick(TickRequest request) {
        // Build a fast-lookup set of currently live cells using "row,col" keys
        Set<String> liveCellKeys = buildLiveCellKeySet(request.cells());

        // Accumulate how many live neighbours each candidate cell has.
        // A candidate is any cell that is adjacent to at least one live cell.
        Map<String, Integer> neighbourCounts = computeNeighbourCounts(
                request.cells(), request.width(), request.height()
        );

        // Apply Conway's rules to determine the next generation
        List<int[]> nextGenerationCells = applyRules(liveCellKeys, neighbourCounts);

        return new TickResponse(nextGenerationCells, generation.incrementAndGet());
    }

    /**
     * Resets the generation counter to zero.
     *
     * <p>Should be called whenever the client starts a fresh simulation so
     * that the generation number displayed in the UI remains in sync with the
     * server.</p>
     */
    public void resetGeneration() {
        generation.set(0);
    }

    // -----------------------------------------------------------------------
    // Private helpers
    // -----------------------------------------------------------------------

    /**
     * Converts a list of live-cell coordinates into a {@link Set} of
     * {@code "row,col"} strings for O(1) membership tests.
     *
     * @param cells list of live cells as {@code [row, col]} arrays
     * @return set of cell keys for all currently live cells
     */
    private Set<String> buildLiveCellKeySet(List<int[]> cells) {
        Set<String> liveCellKeys = new HashSet<>();
        for (int[] cell : cells) {
            liveCellKeys.add(cellKey(cell[0], cell[1]));
        }
        return liveCellKeys;
    }

    /**
     * Builds a map that records how many live neighbours each candidate cell
     * has.  Only cells that neighbour at least one live cell are included,
     * which is exactly the set of cells whose state can change.
     *
     * @param liveCells the current live-cell list
     * @param gridWidth  the width of the toroidal grid
     * @param gridHeight the height of the toroidal grid
     * @return a map of {@code "row,col"} key → live-neighbour count
     */
    private Map<String, Integer> computeNeighbourCounts(
            List<int[]> liveCells, int gridWidth, int gridHeight) {

        Map<String, Integer> neighbourCounts = new HashMap<>();

        for (int[] cell : liveCells) {
            int cellRow = cell[0];
            int cellCol = cell[1];

            // Each live cell contributes +1 to the neighbour count of every
            // surrounding cell (Moore neighbourhood, 8 directions).
            for (int[] neighbour : getMooreNeighbours(cellRow, cellCol, gridWidth, gridHeight)) {
                String neighbourKey = cellKey(neighbour[0], neighbour[1]);
                neighbourCounts.merge(neighbourKey, 1, Integer::sum);
            }
        }

        return neighbourCounts;
    }

    /**
     * Evaluates Conway's four rules for every candidate cell and returns the
     * list of cells that will be alive in the next generation.
     *
     * <p>A candidate cell is any cell present in {@code neighbourCounts} –
     * i.e., every cell that is adjacent to at least one live cell.  Dead cells
     * with zero live neighbours cannot be born, so they are safely excluded.</p>
     *
     * @param liveCellKeys    fast-lookup set of currently live cell keys
     * @param neighbourCounts map of candidate cell key → live-neighbour count
     * @return list of cells alive in the next generation
     */
    private List<int[]> applyRules(
            Set<String> liveCellKeys, Map<String, Integer> neighbourCounts) {

        List<int[]> nextGenerationCells = new ArrayList<>();

        for (Map.Entry<String, Integer> entry : neighbourCounts.entrySet()) {
            String candidateKey   = entry.getKey();
            int    neighbourCount = entry.getValue();
            boolean currentlyAlive = liveCellKeys.contains(candidateKey);

            if (currentlyAlive) {
                // Rule 2 – Survival: live cell with 2 or 3 neighbours survives.
                // Rules 1 & 3 are implicit: any other count means the cell dies.
                boolean survives = neighbourCount >= MIN_NEIGHBOURS_TO_SURVIVE
                                && neighbourCount <= MAX_NEIGHBOURS_TO_SURVIVE;
                if (survives) {
                    nextGenerationCells.add(parseCellKey(candidateKey));
                }
            } else {
                // Rule 4 – Reproduction: dead cell with exactly 3 neighbours is born.
                boolean born = neighbourCount == NEIGHBOURS_TO_REPRODUCE;
                if (born) {
                    nextGenerationCells.add(parseCellKey(candidateKey));
                }
            }
        }

        return nextGenerationCells;
    }

    /**
     * Returns all eight Moore-neighbourhood cells surrounding the given
     * {@code (row, col)} position.  Coordinates wrap toroidally so that cells
     * on the edges are adjacent to cells on the opposite edges.
     *
     * <p>Toroidal wrap formula for a single axis:
     * {@code ((value % size) + size) % size}
     * The double-modulo handles negative values correctly in Java.</p>
     *
     * @param row        the row of the centre cell
     * @param col        the column of the centre cell
     * @param gridWidth  the width of the grid (number of columns)
     * @param gridHeight the height of the grid (number of rows)
     * @return array of exactly {@value #MOORE_NEIGHBOUR_COUNT} neighbour
     *         coordinates as {@code [row, col]} pairs
     */
    private int[][] getMooreNeighbours(int row, int col, int gridWidth, int gridHeight) {
        int[][] neighbours = new int[MOORE_NEIGHBOUR_COUNT][2];
        int neighbourIndex = 0;

        // Iterate over all 3×3 offsets, skipping the centre (0,0)
        for (int rowOffset = -1; rowOffset <= 1; rowOffset++) {
            for (int colOffset = -1; colOffset <= 1; colOffset++) {
                if (rowOffset == 0 && colOffset == 0) {
                    continue; // skip the cell itself
                }

                // Toroidal wrap: ensures coordinates stay within [0, size)
                int wrappedRow = ((row + rowOffset) % gridHeight + gridHeight) % gridHeight;
                int wrappedCol = ((col + colOffset) % gridWidth  + gridWidth)  % gridWidth;

                neighbours[neighbourIndex++] = new int[]{wrappedRow, wrappedCol};
            }
        }

        return neighbours;
    }

    /**
     * Encodes a {@code (row, col)} coordinate pair as a compact string key
     * suitable for use in hash maps and sets.
     *
     * @param row the row index
     * @param col the column index
     * @return the key string in the format {@code "row,col"}
     */
    private String cellKey(int row, int col) {
        return row + "," + col;
    }

    /**
     * Decodes a cell key produced by {@link #cellKey(int, int)} back into a
     * {@code [row, col]} integer array.
     *
     * @param key the key string in the format {@code "row,col"}
     * @return a two-element array {@code [row, col]}
     */
    private int[] parseCellKey(String key) {
        String[] parts = key.split(",");
        return new int[]{Integer.parseInt(parts[0]), Integer.parseInt(parts[1])};
    }
}
