import { Injectable } from '@angular/core';
import { HttpClient } from '@angular/common/http';
import { Observable } from 'rxjs';
import { TickRequest, TickResponse } from '../models/game.models';
import { environment } from '../../environments/environment';

/**
 * Service responsible for all HTTP communication with the Game of Life
 * Spring Boot backend.
 *
 * Injected at the root level so a single instance is shared across the
 * whole application.  The base URL is taken from the Angular environment
 * configuration so it switches automatically between the development
 * server ({@code http://localhost:8080}) and the nginx reverse-proxy
 * path ({@code /api/game}) used in the Docker deployment.
 */
@Injectable({ providedIn: 'root' })
export class GameService {

  /** Base URL for all game endpoints, resolved from the current environment. */
  private readonly apiUrl: string = environment.apiUrl;

  constructor(private readonly http: HttpClient) {}

  /**
   * Advances the simulation by one generation.
   *
   * Sends the full current grid state to the backend and returns an
   * {@link Observable} that emits the next-generation state including the
   * updated generation counter.
   *
   * @param request - Current grid state: dimensions and live-cell coordinates.
   * @returns Observable that emits the next-generation {@link TickResponse}.
   */
  tick(request: TickRequest): Observable<TickResponse> {
    return this.http.post<TickResponse>(`${this.apiUrl}/tick`, request);
  }

  /**
   * Resets the server-side generation counter to zero.
   *
   * Should be called whenever the user clears or randomises the grid so the
   * generation number displayed in the header stays in sync with the backend.
   *
   * @returns Observable that completes when the reset succeeds.
   */
  reset(): Observable<void> {
    return this.http.post<void>(`${this.apiUrl}/reset`, {});
  }
}
