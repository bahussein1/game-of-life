import { Component, OnDestroy, OnInit } from '@angular/core';
import { CommonModule } from '@angular/common';
import { FormsModule } from '@angular/forms';
import { HttpClientModule } from '@angular/common/http';
import { GameService } from './services/game.service';
import { PresetService } from './services/preset.service';
import { GridConfig, PresetName } from './models/game.models';

/**
 * Root component and single entry point for the Game of Life UI.
 *
 * Responsibilities:
 * - Owns the 2-D boolean grid that represents the current cell state.
 * - Delegates HTTP calls to {@link GameService} and pattern generation to
 *   {@link PresetService}.
 * - Manages the auto-play interval and cleans it up on destroy.
 *
 * The component intentionally keeps all state local (no NgRx / signals) to
 * remain simple and self-contained.
 */
@Component({
  selector: 'app-root',
  standalone: true,
  imports: [CommonModule, FormsModule, HttpClientModule],
  templateUrl: './app.component.html',
  styleUrls: ['./app.component.css'],
})
export class AppComponent implements OnInit, OnDestroy {

  // -------------------------------------------------------------------------
  // Constants
  // -------------------------------------------------------------------------

  /** Default number of grid columns on first load. */
  private static readonly DEFAULT_GRID_WIDTH = 40;

  /** Default number of grid rows on first load. */
  private static readonly DEFAULT_GRID_HEIGHT = 30;

  /** Default auto-play interval in milliseconds (corresponds to "Normal" speed). */
  private static readonly DEFAULT_PLAY_SPEED_MS = 200;

  /**
   * Probability that any given cell is alive when the grid is randomised.
   * 0.3 gives a visually interesting starting density without immediately
   * overcrowding and dying.
   */
  private static readonly RANDOM_FILL_PROBABILITY = 0.3;

  /** Upper bound for the "Fast" speed label on the slider. */
  private static readonly FAST_SPEED_THRESHOLD_MS = 100;

  /** Upper bound for the "Normal" speed label on the slider. */
  private static readonly NORMAL_SPEED_THRESHOLD_MS = 300;

  // -------------------------------------------------------------------------
  // Public state (bound to the template)
  // -------------------------------------------------------------------------

  /** Active grid width – updated only when the user clicks "Apply Size". */
  gridWidth: number = AppComponent.DEFAULT_GRID_WIDTH;

  /** Active grid height – updated only when the user clicks "Apply Size". */
  gridHeight: number = AppComponent.DEFAULT_GRID_HEIGHT;

  /**
   * Pending grid dimensions entered by the user.  Stored separately from
   * {@link gridWidth} / {@link gridHeight} so the grid does not resize
   * on every keystroke – only when the user confirms with "Apply Size".
   */
  pendingGridConfig: GridConfig = {
    width: AppComponent.DEFAULT_GRID_WIDTH,
    height: AppComponent.DEFAULT_GRID_HEIGHT,
  };

  /** Two-dimensional array where {@code true} means the cell is alive. */
  grid: boolean[][] = [];

  /** Current generation number, kept in sync with the backend response. */
  generation: number = 0;

  /** Whether the auto-play interval is currently active. */
  isPlaying: boolean = false;

  /** Auto-play tick interval in milliseconds. Lower = faster. */
  playSpeed: number = AppComponent.DEFAULT_PLAY_SPEED_MS;

  /** {@code true} while a tick HTTP request is in-flight. */
  isLoading: boolean = false;

  /** Non-empty string means an error message should be shown to the user. */
  errorMessage: string = '';

  // -------------------------------------------------------------------------
  // Private state
  // -------------------------------------------------------------------------

  /** Reference to the active setInterval handle, or {@code null} when stopped. */
  private playIntervalHandle: ReturnType<typeof setInterval> | null = null;

  constructor(
    private readonly gameService: GameService,
    private readonly presetService: PresetService,
  ) {}

  // -------------------------------------------------------------------------
  // Lifecycle hooks
  // -------------------------------------------------------------------------

  /** Initialises the grid to its default empty state on component creation. */
  ngOnInit(): void {
    this.initGrid();
  }

  /**
   * Clears the auto-play interval when the component is removed from the DOM
   * to prevent memory leaks.
   */
  ngOnDestroy(): void {
    this.stopAutoPlay();
  }

  // -------------------------------------------------------------------------
  // Grid management
  // -------------------------------------------------------------------------

  /**
   * Resets the grid to an all-dead state with the current dimensions and
   * synchronises the server-side generation counter.
   */
  initGrid(): void {
    this.grid = Array.from({ length: this.gridHeight }, () =>
      Array<boolean>(this.gridWidth).fill(false)
    );
    this.generation = 0;

    // Keep the backend generation counter in sync with the client
    this.gameService.reset().subscribe();
  }

  /**
   * Applies the pending grid dimensions entered by the user.
   *
   * Stops auto-play first so the running simulation does not continue
   * with an out-of-date grid size.
   */
  applyGridSize(): void {
    this.gridWidth  = this.pendingGridConfig.width;
    this.gridHeight = this.pendingGridConfig.height;
    this.stopAutoPlay();
    this.initGrid();
  }

  /**
   * Toggles a single cell between alive and dead.
   *
   * Called by clicking directly on a cell in the grid.
   *
   * @param row - Zero-based row index of the clicked cell.
   * @param col - Zero-based column index of the clicked cell.
   */
  toggleCell(row: number, col: number): void {
    this.grid[row][col] = !this.grid[row][col];
  }

  // -------------------------------------------------------------------------
  // Simulation controls
  // -------------------------------------------------------------------------

  /**
   * Sends the current grid state to the backend and updates the grid with
   * the next-generation response.
   *
   * Disables the "Step" button while the request is in-flight to prevent
   * duplicate ticks.  On error, stops auto-play and shows an error banner.
   */
  tick(): void {
    const aliveCells = this.collectAliveCells();
    this.isLoading = true;
    this.errorMessage = '';

    this.gameService
      .tick({ width: this.gridWidth, height: this.gridHeight, cells: aliveCells })
      .subscribe({
        next: response => {
          this.applyNextGenerationToGrid(response.cells);
          this.generation = response.generation;
          this.isLoading = false;
        },
        error: () => {
          this.errorMessage = 'Failed to connect to the backend. Is the server running?';
          this.isLoading = false;
          this.stopAutoPlay();
        },
      });
  }

  /**
   * Toggles between running and paused auto-play.
   *
   * Delegates to {@link startAutoPlay} or {@link stopAutoPlay} depending on
   * the current state.
   */
  toggleAutoPlay(): void {
    if (this.isPlaying) {
      this.stopAutoPlay();
    } else {
      this.startAutoPlay();
    }
  }

  /**
   * Starts the auto-play interval, firing a {@link tick} at the current
   * {@link playSpeed}.
   */
  startAutoPlay(): void {
    this.isPlaying = true;
    this.playIntervalHandle = setInterval(() => this.tick(), this.playSpeed);
  }

  /**
   * Stops the auto-play interval and clears the interval handle.
   */
  stopAutoPlay(): void {
    this.isPlaying = false;
    if (this.playIntervalHandle !== null) {
      clearInterval(this.playIntervalHandle);
      this.playIntervalHandle = null;
    }
  }

  /**
   * Restarts the auto-play interval when the user moves the speed slider.
   *
   * The existing interval must be cancelled before a new one is created,
   * otherwise two intervals would run concurrently.
   */
  onSpeedChange(): void {
    if (this.isPlaying) {
      this.stopAutoPlay();
      this.startAutoPlay();
    }
  }

  // -------------------------------------------------------------------------
  // Grid actions
  // -------------------------------------------------------------------------

  /**
   * Stops auto-play and resets the grid to the all-dead state.
   */
  clear(): void {
    this.stopAutoPlay();
    this.initGrid();
  }

  /**
   * Stops auto-play, resets the generation counter, and populates the grid
   * with randomly alive cells using {@link RANDOM_FILL_PROBABILITY} as the
   * per-cell probability of being alive.
   */
  randomize(): void {
    this.stopAutoPlay();
    this.generation = 0;
    this.gameService.reset().subscribe();

    this.grid = Array.from({ length: this.gridHeight }, () =>
      Array.from({ length: this.gridWidth }, () =>
        Math.random() < AppComponent.RANDOM_FILL_PROBABILITY
      )
    );
  }

  /**
   * Loads a named preset pattern centred on the current grid, replacing any
   * existing cell state.
   *
   * @param name - The preset to load ('glider' | 'blinker' | 'pulsar').
   */
  loadPreset(name: PresetName): void {
    this.stopAutoPlay();
    this.initGrid();

    const patternCells = this.presetService.getPreset(name, this.gridWidth, this.gridHeight);

    // Paint each preset cell onto the grid, ignoring any out-of-bounds coords
    // that could occur if the grid is smaller than the pattern's bounding box.
    patternCells.forEach(([row, col]) => {
      const withinBounds =
        row >= 0 && row < this.gridHeight && col >= 0 && col < this.gridWidth;
      if (withinBounds) {
        this.grid[row][col] = true;
      }
    });
  }

  // -------------------------------------------------------------------------
  // Computed properties (used in the template)
  // -------------------------------------------------------------------------

  /** Total number of currently alive cells, shown in the status bar. */
  get aliveCellCount(): number {
    return this.grid.reduce(
      (total, row) => total + row.filter(isAlive => isAlive).length,
      0
    );
  }

  /**
   * Row index array used by the {@code @for} loop in the template.
   *
   * Returning indices (rather than row data) keeps change detection
   * efficient because the array reference only changes when the height does.
   */
  get rowIndices(): number[] {
    return Array.from({ length: this.gridHeight }, (_, index) => index);
  }

  /**
   * Column index array used by the inner {@code @for} loop in the template.
   *
   * Same rationale as {@link rowIndices}.
   */
  get colIndices(): number[] {
    return Array.from({ length: this.gridWidth }, (_, index) => index);
  }

  /**
   * Human-readable speed label derived from the current {@link playSpeed}.
   *
   * Thresholds:
   * - ≤ {@link FAST_SPEED_THRESHOLD_MS} ms → "Fast"
   * - ≤ {@link NORMAL_SPEED_THRESHOLD_MS} ms → "Normal"
   * - anything above → "Slow"
   */
  get speedLabel(): string {
    if (this.playSpeed <= AppComponent.FAST_SPEED_THRESHOLD_MS) return 'Fast';
    if (this.playSpeed <= AppComponent.NORMAL_SPEED_THRESHOLD_MS) return 'Normal';
    return 'Slow';
  }

  // -------------------------------------------------------------------------
  // Private helpers
  // -------------------------------------------------------------------------

  /**
   * Scans the grid and returns the coordinates of every alive cell as
   * {@code [row, col]} tuples.  The result is sent to the backend on each
   * tick request.
   *
   * @returns Array of {@code [row, col]} pairs for all alive cells.
   */
  private collectAliveCells(): [number, number][] {
    const aliveCells: [number, number][] = [];

    for (let row = 0; row < this.gridHeight; row++) {
      for (let col = 0; col < this.gridWidth; col++) {
        if (this.grid[row][col]) {
          aliveCells.push([row, col]);
        }
      }
    }

    return aliveCells;
  }

  /**
   * Replaces the current grid with the next-generation state received from
   * the backend.  Starts from an all-dead grid and sets only the cells
   * present in {@code nextGenCells}.
   *
   * @param nextGenCells - Live cell coordinates returned by the tick endpoint.
   */
  private applyNextGenerationToGrid(nextGenCells: [number, number][]): void {
    // Reset to all-dead first
    this.grid = Array.from({ length: this.gridHeight }, () =>
      Array<boolean>(this.gridWidth).fill(false)
    );

    // Activate only the cells that survived or were born
    nextGenCells.forEach(([row, col]) => {
      const withinBounds =
        row >= 0 && row < this.gridHeight && col >= 0 && col < this.gridWidth;
      if (withinBounds) {
        this.grid[row][col] = true;
      }
    });
  }
}
