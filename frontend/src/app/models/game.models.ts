/**
 * @fileoverview Domain model types shared across the Game of Life frontend.
 *
 * All types mirror the JSON contract expected by the Spring Boot REST API.
 * Keeping them in a dedicated models file means components and services
 * stay decoupled from the raw HTTP shape.
 */

/**
 * Request payload sent to {@code POST /api/game/tick}.
 *
 * The client is responsible for tracking the full grid state and sending
 * the coordinates of every currently live cell on each tick.
 */
export interface TickRequest {
  /** Number of columns in the grid. */
  width: number;

  /** Number of rows in the grid. */
  height: number;

  /**
   * Coordinates of every live cell as {@code [row, col]} tuples.
   * An empty array represents a fully dead grid.
   */
  cells: [number, number][];
}

/**
 * Response payload returned by {@code POST /api/game/tick}.
 *
 * Contains the next-generation live cells and the server-side generation
 * counter so the UI stays in sync without tracking it locally.
 */
export interface TickResponse {
  /**
   * Coordinates of cells that are alive after the generation tick,
   * expressed as {@code [row, col]} tuples.
   */
  cells: [number, number][];

  /** Number of generations computed since the last reset. */
  generation: number;
}

/**
 * Width and height of the simulation grid.
 *
 * Used to represent "pending" dimension changes before the user confirms
 * them with the "Apply Size" button.
 */
export interface GridConfig {
  width: number;
  height: number;
}

/**
 * Union type of the built-in preset pattern names.
 *
 * Adding a new preset requires extending this type and implementing
 * the corresponding builder in {@link PresetService}.
 */
export type PresetName = 'glider' | 'blinker' | 'pulsar';
