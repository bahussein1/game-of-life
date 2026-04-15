# Conway's Game of Life

A full-stack implementation of [Conway's Game of Life](https://en.wikipedia.org/wiki/Conway%27s_Game_of_Life) — a zero-player cellular automaton devised by mathematician John Horton Conway in 1970.

The application is split into a stateless **Spring Boot REST backend** that computes each generation tick, and an **Angular 17+ frontend** that renders the interactive grid and drives the simulation.

## Tech Stack

| Layer    | Technology                              |
|----------|-----------------------------------------|
| Backend  | Spring Boot 3.2, Java 17+, Maven 3.9+  |
| Frontend | Angular 17+, TypeScript 5.4            |
| API Docs | SpringDoc OpenAPI 2 (Swagger UI)        |
| DevOps   | Docker, Docker Compose                  |

---

## Quick Start with Docker Compose

The easiest way to run the whole stack:

```bash
git clone https://github.com/bahussein1/game-of-life.git
cd game-of-life

# If Docker Desktop (Windows/Mac) or newer Docker:
docker compose up --build

# If older Docker on Linux:
docker-compose up --build
```

| Service  | URL                                          |
|----------|----------------------------------------------|
| Frontend | <http://localhost:4200>                      |
| Backend  | <http://localhost:8080>                      |
| Swagger  | <http://localhost:8080/swagger-ui.html>      |

Stop everything with `Ctrl+C` then `docker compose down`.

---

## Running Locally (without Docker)

### Prerequisites

| Tool    | Minimum version |
|---------|-----------------|
| Java    | 17              |
| Maven   | 3.9             |
| Node.js | 20              |
| npm     | 9               |

### 1 – Backend

```bash
cd backend
mvn spring-boot:run
```

The backend starts on **port 8080**.

### 2 – Frontend

```bash
cd frontend
npm install --legacy-peer-deps
npm start
```

The Angular dev server starts on **port 4200** and communicates directly with `http://localhost:8080`.

### 3 – Backend Tests

```bash
cd backend
mvn test
```

All 8 unit tests cover the four Conway rules, the Glider pattern, generation tracking, and toroidal wrap-around.

---

## Project Structure

```
game-of-life/
├── backend/
│   ├── Dockerfile
│   ├── pom.xml
│   └── src/
│       ├── main/java/com/gameoflife/
│       │   ├── GameOfLifeApplication.java      # Spring Boot entry point
│       │   ├── config/
│       │   │   └── CorsConfig.java             # CORS for the Angular dev server
│       │   ├── controller/
│       │   │   └── GameController.java         # POST /api/game/tick  &  /reset
│       │   ├── model/
│       │   │   ├── TickRequest.java            # Request record {width, height, cells}
│       │   │   └── TickResponse.java           # Response record {cells, generation}
│       │   └── service/
│       │       └── GameService.java            # All four Conway rules + toroidal grid
│       └── test/java/com/gameoflife/service/
│           └── GameServiceTest.java            # 8 unit tests (JUnit 5 + AssertJ)
│
├── frontend/
│   ├── Dockerfile
│   ├── nginx.conf                              # Production reverse-proxy config
│   ├── angular.json
│   ├── package.json
│   └── src/
│       ├── main.ts                             # Bootstrap (provideHttpClient)
│       ├── styles.css                          # Global dark-theme styles
│       └── app/
│           ├── app.component.{ts,html,css}     # Root standalone component
│           ├── models/
│           │   └── game.models.ts              # TickRequest, TickResponse, GridConfig
│           ├── services/
│           │   ├── game.service.ts             # HTTP wrapper for the backend API
│           │   └── preset.service.ts           # Glider, Blinker, Pulsar patterns
│           └── environments/
│               ├── environment.ts              # Dev: points to localhost:8080
│               └── environment.prod.ts         # Prod: uses nginx /api proxy path
│
├── docker-compose.yml
└── README.md
```

---

## API Reference

### `POST /api/game/tick`

Advances the simulation by one generation and returns the resulting live-cell set.

**Request body**

```json
{
  "width": 40,
  "height": 30,
  "cells": [[0, 1], [1, 2], [2, 0], [2, 1], [2, 2]]
}
```

| Field    | Type              | Description                                      |
|----------|-------------------|--------------------------------------------------|
| `width`  | `int`             | Number of grid columns                           |
| `height` | `int`             | Number of grid rows                              |
| `cells`  | `[[row, col], …]` | Coordinates of every currently live cell         |

**Response body** – `200 OK`

```json
{
  "cells": [[1, 0], [1, 2], [2, 1], [2, 2], [3, 1]],
  "generation": 1
}
```

| Field        | Type              | Description                          |
|--------------|-------------------|--------------------------------------|
| `cells`      | `[[row, col], …]` | Live cells after applying the rules  |
| `generation` | `int`             | Incremented generation counter       |

---

### `POST /api/game/reset`

Resets the server-side generation counter to zero.

**Response** – `200 OK` with an empty body.

---

### Swagger UI

Interactive API documentation is available at
`http://localhost:8080/swagger-ui.html` when the backend is running.

---

## Game of Life Rules

| # | Rule            | Description                                                 |
|---|-----------------|-------------------------------------------------------------|
| 1 | Underpopulation | A live cell with fewer than 2 live neighbours dies          |
| 2 | Survival        | A live cell with 2 or 3 live neighbours survives            |
| 3 | Overpopulation  | A live cell with more than 3 live neighbours dies           |
| 4 | Reproduction    | A dead cell with exactly 3 live neighbours becomes alive    |

The grid wraps **toroidally**: cells on the right edge are adjacent to cells on the left edge, and cells on the bottom edge are adjacent to cells on the top edge.

---

## Frontend Features

| Feature            | Description                                              |
|--------------------|----------------------------------------------------------|
| Interactive grid   | Click any cell to toggle it alive or dead                |
| Step (Tick)        | Advance one generation by calling the backend            |
| Auto Play          | Continuously tick at the selected speed                  |
| Speed control      | Slider from ~50 ms (fast) to 1000 ms (slow)             |
| Randomize          | Fill the grid with random cells (~30 % density)          |
| Clear              | Reset the grid to all-dead                               |
| Presets            | Load a Glider, Blinker, or Pulsar pattern instantly      |
| Grid size          | Configurable width × height (10–100 each axis)          |
| Stats bar          | Live generation counter and alive-cell count             |
| Responsive layout  | Works on mobile (controls move above the grid)           |
