# Scacchi in Java & Motore AI Heater

Applicazione scacchistica modulare in Java eseguibile interamente da terminale, dotata di regole complete e di **Heater**, un motore AI sviluppato da zero con algoritmi di ricerca su albero ed euristiche di ottimizzazione.

## Funzionalità principali
* Regole complete degli scacchi: arrocco, *en passant*, promozione, inchiodature, doppio scacco, stallo, regola delle 50 mosse, tripla ripetizione e patta per materiale insufficiente.
* Architettura orientata agli oggetti (OOP) che separa stato della scacchiera, logica dei pezzi e motori di gioco.
* Tre modalità di gioco selezionabili in modo indipendente per il Bianco e per il Nero (Umano vs Umano, Umano vs AI, AI vs AI, ecc.).

---

## Interfaccia da Terminale e Utilizzo

L'intera partita si svolge da **riga di comando (terminale)**.

### Configurazione iniziale
All'avvio del programma si sceglie separatamente la modalità di controllo per il **Bianco** e per il **Nero** tra tre opzioni:
1. **Giocatore normale** – Inserimento manuale delle mosse da terminale.
2. **Random** – Sceglie automaticamente una mossa casuale tra tutte quelle legali disponibili.
3. **Heater** – Il motore AI personalizzato.

### Inserimento delle mosse (modalità Giocatore)
* **Mosse standard:** indicare la **casella di partenza** del pezzo e la **casella di arrivo** (es. da `e2` a `e4`).
* **Arrocco corto:** digitare `O-O`
* **Arrocco lungo:** digitare `O-O-O`

---

## Struttura del Progetto

Il codice è organizzato in package modulari che separano la meccanica del gioco dalla logica di ricerca dei motori:

```text
src/
├── chessboard/
│   ├── ChessBoard.java    # Scacchiera, legalità delle mosse, stato partita, valutazione e make/unmake
│   └── Move.java          # Rappresentazione delle mosse (partenza, arrivo, promozioni, arrocco, en passant)
├── pieces/
│   ├── Piece.java         # Classe base dei pezzi e comportamenti comuni
│   ├── Pawn.java          # Logica del pedone, promozione ed en passant
│   ├── Knight.java        # Logica del cavallo
│   ├── Bishop.java        # Logica dell'alfiere
│   ├── Rook.java          # Logica della torre e stato arrocco
│   ├── Queen.java         # Logica della donna
│   └── King.java          # Logica del re, gestione scacco e arrocco
├── engines/
│   ├── Heater.java        # Motore AI personalizzato
│   └── ...                # Motore a mosse casuali (Random)
└── <MainClass>.java       # Interfaccia da terminale, ciclo di gioco e scelta modalità
```

---

## Motore AI: Heater

**Heater** (`engines.Heater`) è un motore scacchistico progettato per combinare solidità tattica e basso consumo di memoria durante la ricerca.

### Architettura di ricerca
* **Iterative Deepening con limite di tempo:** esplora profondità crescenti (profondità massima predefinita: 10) monitorando un limite di tempo configurabile (`timeLimitMs`). Se il tempo scade durante un'iterazione, il calcolo parziale viene scartato restituendo la mossa migliore dell'ultima profondità completata.
* **Minimax con potatura Alpha-Beta:** elimina i rami che non possono migliorare il risultato per nessuno dei due giocatori, riducendo drasticamente il numero di nodi esplorati.
* **Quiescence Search:** raggiunta la profondità 0, estende la ricerca (fino a 8 semimosse extra) sulle sole mosse tattiche — catture, promozioni e uscite dallo scacco — per evitare l'*effetto orizzonte* e non valutare posizioni instabili.

### Caching e Hashing
* **Transposition Table con Zobrist Hashing:** cache da 2^20 posizioni (~1 milione di entry) indicizzata tramite chiave hash a 64 bit calcolata via `XOR` su pezzi, turno, diritti di arrocco e colonna *en passant*. Salva valutazioni esatte e limiti inferiori/superiori (`TT_EXACT`, `TT_LOWERBOUND`, `TT_UPPERBOUND`) insieme alla mossa migliore della posizione.

### Ordinamento delle mosse (Move Ordering)
Per massimizzare i tagli Alpha-Beta, `scoreMoves` assegna un punteggio di priorità a ciascuna mossa e `pickNextMove` esegue un selection sort parziale, evitando di ordinare l'intera lista in caso di cutoff precoce:
1. **Mossa della Transposition Table:** prova per prima la mossa migliore già nota per quella posizione.
2. **Catture (MVV-LVA):** ordina le catture secondo *Most Valuable Victim – Least Valuable Attacker*, dando precedenza agli scambi favorevoli.
3. **Promozioni e Arrocchi:** prioritari rispetto alle normali mosse tranquille.
4. **Killer Moves:** memorizza fino a 2 mosse tranquille per livello (`ply`) che hanno già generato tagli beta.
5. **History Heuristic:** premia di `depth * depth` le mosse tranquille `from -> to` efficaci su tutto l'albero, attenuando progressivamente i punteggi (`>>= 1`) tra una ricerca e la successiva.
6. **Penalità per caselle controllate:** riduce la priorità quando un pezzo di valore superiore al pedone viene spostato su una casella attaccata dall'avversario.

### Memoria e Prestazioni
* **Logica `make/unmake` sul posto:** invece di clonare la scacchiera a ogni nodo, Heater applica e annulla le mosse direttamente sull'istanza corrente tramite `makeMoveForSearch` / `unmakeMoveForSearch`, usando uno stack `UndoState` pre-allocato.
* **Valutazione euristica:** valuta la posizione in base a bilancio materiale, controllo del centro, sviluppo dei pezzi e sicurezza del re.

---

## Compilazione ed Esecuzione

### Prerequisiti
* Java Development Kit (consigliato JDK 17 o superiore)

### Avvio da terminale
```bash
# Compilazione dei sorgenti Java
javac -d out $(find src -name "*.java")

# Esecuzione del gioco
java -cp out <MainClass>
```
