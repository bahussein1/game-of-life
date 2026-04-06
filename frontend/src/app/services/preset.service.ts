import { Injectable } from '@angular/core';
import { PresetName } from '../models/game.models';

/**
 * Service that provides pre-defined Game of Life starting patterns
 * (Glider, Blinker, Pulsar).
 *
 * Each preset is centred on the grid so it looks good at any supported
 * grid size.  All coordinate offsets are defined as read-only constant
 * arrays to make the shapes immediately recognisable in the source code.
 */
@Injectable({ providedIn: 'root' })
export class PresetService {

  // -------------------------------------------------------------------------
  // Glider offsets – relative to the top-left corner of the pattern bounding box
  // -------------------------------------------------------------------------

  /**
   * Glider: a 5-cell pattern that translates diagonally every 4 generations.
   *
   * ```
   *  .X.
   *  ..X
   *  XXX
   * ```
   */
  private static readonly GLIDER_OFFSETS: ReadonlyArray<[number, number]> = [
    [0, 1],
    [1, 2],
    [2, 0], [2, 1], [2, 2],
  ];

  // -------------------------------------------------------------------------
  // Blinker offsets – relative to the centre cell
  // -------------------------------------------------------------------------

  /**
   * Blinker: the simplest period-2 oscillator – three horizontal cells.
   *
   * ```
   * XXX
   * ```
   */
  private static readonly BLINKER_OFFSETS: ReadonlyArray<[number, number]> = [
    [0, -1], [0, 0], [0, 1],
  ];

  // -------------------------------------------------------------------------
  // Pulsar offsets – relative to the top-left corner of the bounding box
  // -------------------------------------------------------------------------

  /**
   * Pulsar: a 48-cell period-3 oscillator with 12-fold symmetry.
   *
   * The offsets encode the canonical 13×13 bounding-box representation of
   * the Pulsar.  Each group of six offsets on the same row represents one
   * of the pattern's six horizontal bars.
   */
  private static readonly PULSAR_OFFSETS: ReadonlyArray<[number, number]> = [
    // Top horizontal bars (rows 0 and 5)
    [0, 2], [0, 3], [0, 4], [0, 8], [0, 9], [0, 10],
    [5, 2], [5, 3], [5, 4], [5, 8], [5, 9], [5, 10],
    // Left and right vertical bars (columns 0, 5, 7, 12 — rows 2–4)
    [2, 0], [3, 0], [4, 0],
    [2, 5], [3, 5], [4, 5],
    [2, 7], [3, 7], [4, 7],
    [2, 12], [3, 12], [4, 12],
    // Middle horizontal bars (rows 7 and 12)
    [7, 2], [7, 3], [7, 4], [7, 8], [7, 9], [7, 10],
    [12, 2], [12, 3], [12, 4], [12, 8], [12, 9], [12, 10],
    // Left and right vertical bars (columns 0, 5, 7, 12 — rows 8–10)
    [8, 0], [9, 0], [10, 0],
    [8, 5], [9, 5], [10, 5],
    [8, 7], [9, 7], [10, 7],
    [8, 12], [9, 12], [10, 12],
  ];

  /**
   * Returns the cell coordinates for the named preset, centred on the given
   * grid dimensions.
   *
   * @param name       - Which preset pattern to load.
   * @param gridWidth  - Number of columns in the current grid.
   * @param gridHeight - Number of rows in the current grid.
   * @returns Array of {@code [row, col]} tuples for every live cell in the pattern.
   */
  getPreset(name: PresetName, gridWidth: number, gridHeight: number): [number, number][] {
    const centreRow = Math.floor(gridHeight / 2);
    const centreCol = Math.floor(gridWidth / 2);

    switch (name) {
      case 'glider':
        // Offset the top-left corner of the 3×3 bounding box from the centre
        return this.applyOffsets(PresetService.GLIDER_OFFSETS, centreRow - 1, centreCol - 1);

      case 'blinker':
        // The blinker offsets are already relative to the centre cell
        return this.applyOffsets(PresetService.BLINKER_OFFSETS, centreRow, centreCol);

      case 'pulsar':
        // The pulsar bounding box is 13×13; offset so it's centred
        return this.applyOffsets(PresetService.PULSAR_OFFSETS, centreRow - 6, centreCol - 6);
    }
  }

  /**
   * Translates a set of relative offsets by a given origin to produce
   * absolute grid coordinates.
   *
   * @param offsets    - Relative {@code [row, col]} offsets defining the pattern shape.
   * @param originRow  - Absolute row of the pattern's reference point.
   * @param originCol  - Absolute column of the pattern's reference point.
   * @returns Absolute {@code [row, col]} coordinates for every pattern cell.
   */
  private applyOffsets(
    offsets: ReadonlyArray<[number, number]>,
    originRow: number,
    originCol: number
  ): [number, number][] {
    return offsets.map(([rowOffset, colOffset]) => [
      originRow + rowOffset,
      originCol + colOffset,
    ]);
  }
}
