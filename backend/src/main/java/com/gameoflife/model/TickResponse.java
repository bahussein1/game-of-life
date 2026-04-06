package com.gameoflife.model;

import java.util.List;

/**
 * Represents the result of a single Game of Life generation tick.
 *
 * <p>The response contains the complete set of live cells after applying
 * Conway's four rules, along with the current generation number so the
 * frontend can display it without maintaining its own counter.</p>
 *
 * @param cells      list of live-cell coordinates in the new generation as
 *                   {@code [row, col]} pairs
 * @param generation the generation number after this tick (starts at 1,
 *                   resets to 0 via the {@code /reset} endpoint)
 */
public record TickResponse(List<int[]> cells, int generation) {}
