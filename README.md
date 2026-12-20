# Java Chess & Heater AI Engine

A modular, terminal-based chess application written in Java, featuring complete chess rules and **Heater**, a custom AI engine built from scratch using tree-search algorithms and optimization heuristics.

## Key Features
- Complete standard chess rules: castling, *en passant*, promotion, pins, double check, stalemate, 50-move rule, threefold repetition, and draw by insufficient material.
- Object-oriented architecture (OOP) separating board state, piece logic, game loop, and search engines.
- Three game modes independently selectable for White and Black, with customizable search depth and thinking time for Heater.

---

## Terminal Interface & Usage

The entire game runs directly in the **command line (terminal)**.

### Initial Setup
At startup, you independently select the control mode for **White** and **Black** from three options:
1. **Player** – Manual move input from the terminal.
2. **Random** – Automatically selects a random legal move among all available moves.
3. **Heater** – The custom AI engine. Whenever Heater is selected (for White, Black, or both), you can independently customize its **maximum search depth** (`>= 1`) and its **maximum thinking time** in seconds (entering `0` for no time limit).

### Board Representation
The board is always displayed from White's perspective: **White** plays at the bottom with pieces represented by **uppercase** letters (`P, N, B, R, Q, K`), while **Black** plays at the top with pieces represented by **lowercase** letters (`p, n, b, r, q, k`).

### Entering Moves (Player Mode)
- **Standard moves:** specify the piece's **starting square** and **destination square** (e.g., from `e2` to `e4`).
- **Short castling (kingside):** type `O-O`
- **Long castling (queenside):** type `O-O-O`

---

## Project Structure

The codebase is organized into modular packages separating game mechanics from AI search logic:

```text
src/
├── chessboard/
│   ├── ChessBoard.java    # Board state, move legality, game status, evaluation, and make/unmake logic
│   └── Move.java          # Move representation (origin, destination, promotions, castling, en passant)
├── pieces/
│   ├── Piece.java         # Base piece class and shared behavior
│   ├── Pawn.java          # Pawn logic, promotion, and en passant
│   ├── Knight.java        # Knight movement logic
│   ├── Bishop.java        # Bishop movement logic
│   ├── Rook.java          # Rook movement and castling state
│   ├── Queen.java         # Queen movement logic
│   └── King.java          # King movement, check handling, and castling state
├── engines/
│   └── Heater.java        # Custom AI search engine
├── game/
│   └── Game.java          # Game loop and turn management
└── App.java               # Entry point
```

---

## AI Engine: Heater

**Heater** (`engines.Heater`) is a chess engine designed to combine strong tactical play with low memory overhead during tree search.

### Search Architecture
- **Iterative Deepening with Time Management:** explores progressively deeper plies up to the configured maximum depth while monitoring the configurable thinking time limit (`timeLimitMs`, or unlimited when set to `0`). If time expires mid-iteration, the partial search is safely discarded and the best move from the last completed depth is returned.
- **Minimax with Alpha-Beta Pruning:** prunes branches that cannot improve the outcome for either side, drastically reducing the number of evaluated nodes.
- **Quiescence Search:** upon reaching depth 0, extends the search (up to 8 extra plies) over tactical moves—captures, promotions, and check evasions—to avoid the *horizon effect* and prevent evaluating unstable positions.

### Caching & Hashing
- **Transposition Table with Zobrist Hashing:** a 2^20-entry (~1 million positions) cache indexed by a 64-bit hash key computed via `XOR` over piece placements, side to move, castling rights, and *en passant* file. Stores exact evaluations as well as lower/upper bounds (`TT_EXACT`, `TT_LOWERBOUND`, `TT_UPPERBOUND`) alongside the best move for each position.

### Move Ordering
To maximize Alpha-Beta cutoffs, `scoreMoves` assigns priority scores to each legal move and `pickNextMove` performs a partial selection sort, avoiding sorting the entire list when an early cutoff occurs:
1. **Transposition Table Move:** tries the previously best-known move for the position first.
2. **Captures (MVV-LVA):** ranks captures via *Most Valuable Victim – Least Valuable Attacker*, prioritizing favorable trades.
3. **Promotions & Castling:** prioritized ahead of regular quiet moves.
4. **Killer Moves:** stores up to 2 quiet moves per ply that previously caused beta cutoffs.
5. **History Heuristic:** rewards quiet `from -> to` moves that generate cutoffs across the search tree proportionally to `depth * depth`, with gradual decay (`>>= 1`) between searches.
6. **Attacked-Square Penalty:** lowers priority when moving pieces more valuable than a pawn onto squares controlled by the opponent.

### Memory & Performance
- **In-Place `make/unmake` Logic:** instead of cloning the board at every node, Heater applies and undoes moves directly on the current instance via `makeMoveForSearch` / `unmakeMoveForSearch` backed by a pre-allocated `UndoState` stack.