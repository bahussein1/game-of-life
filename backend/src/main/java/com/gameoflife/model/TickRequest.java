package com.gameoflife.model;

import java.util.List;

/**
 * Represents a single Game of Life tick request from the client.
 *
 * <p>The client describes the current state of the grid by supplying the
 * grid dimensions and the coordinates of every currently live cell.  The
 * backend uses this information to compute the next generation.</p>
 *
 * @param width  the number of columns in the grid (must be &gt; 0)
 * @param height the number of rows in the grid (must be &gt; 0)
 * @param cells  list of live-cell coordinates as {@code [row, col]} pairs;
 *               coordinates outside {@code [0, height)} × {@code [0, width)}
 *               are silently ignored
 */
public record TickRequest(int width, int height, List<int[]> cells) {}
