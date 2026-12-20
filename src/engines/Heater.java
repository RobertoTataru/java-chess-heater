package engines;

import chessboard.ChessBoard;
import chessboard.ChessBoard.Color;
import chessboard.ChessBoard.UndoState;
import chessboard.Move;
import chessboard.Move.Promotion;
import pieces.*;

import java.util.ArrayList;
import java.util.List;
import java.util.Random;

public class Heater{

    private static final int DEFAULT_MAX_DEPTH = 10;
    private static final int TT_SIZE = 1 << 20;
    private static final int TT_MASK = TT_SIZE - 1;
    private static final int TT_EXACT = 0;
    private static final int TT_LOWERBOUND = 1;
    private static final int TT_UPPERBOUND = 2;
    private static final int MAX_Q_DEPTH = 8;

    private static final double INF = 100_000.0;
    private static final double MATE_THRESHOLD = 9_000.0;

    private static final long[][][] ZOBRIST_PIECES = new long[12][8][8];
    private static final long ZOBRIST_BLACK_TURN;
    private static final long[] ZOBRIST_CASTLING = new long[4];
    private static final long[] ZOBRIST_EN_PASSANT = new long[8];

    static{
        Random rng = new Random(20260519L);
        for(int p = 0; p < 12; p++){
            for(int r = 0; r < 8; r++){
                for(int c = 0; c < 8; c++){
                    ZOBRIST_PIECES[p][r][c] = rng.nextLong();
                }
            }
        }
        ZOBRIST_BLACK_TURN = rng.nextLong();
        for(int i = 0; i < 4; i++){
            ZOBRIST_CASTLING[i] = rng.nextLong();
        }
        for(int c = 0; c < 8; c++){
            ZOBRIST_EN_PASSANT[c] = rng.nextLong();
        }
    }

    private static class TTEntry{
        long key;
        double value;
        int depth;
        int flag;
        Move bestMove;

        TTEntry(long key, double value, int depth, int flag, Move bestMove){
            this.key = key;
            this.value = value;
            this.depth = depth;
            this.flag = flag;
            this.bestMove = bestMove;
        }
    }

    private final int maxDepth;
    private final long timeLimitMs;
    private final Move[][] killerMoves;
    private final int[][][] history;
    private final TTEntry[] transpositionTable;
    private final UndoState[] undoStack;

    private long deadlineNanos;
    private boolean timeUp;

    public Heater(){
        this(DEFAULT_MAX_DEPTH, 0L);
    }

    public Heater(int maxDepth){
        this(maxDepth, 0L);
    }

    public Heater(int maxDepth, long timeLimitMs){
        this.maxDepth = maxDepth;
        this.timeLimitMs = timeLimitMs;
        int stackSize = maxDepth + MAX_Q_DEPTH + 4;
        this.killerMoves = new Move[stackSize][2];
        this.history = new int[2][64][64];
        this.transpositionTable = new TTEntry[TT_SIZE];
        this.undoStack = new UndoState[stackSize];
        for(int i = 0; i < stackSize; i++){
            this.undoStack[i] = new UndoState();
        }
    }

    public Move findBestMove(ChessBoard board, Color turn){
        List<Move> rootMoves = board.getMoveList(turn);
        if(rootMoves.isEmpty()){
            return null;
        }

        decayHistory();
        this.timeUp = false;
        this.deadlineNanos = (timeLimitMs > 0) ? System.nanoTime() + timeLimitMs * 1_000_000L : Long.MAX_VALUE;

        Move bestMove = rootMoves.get(0);
        boolean maximizing = (turn == Color.WHITE);
        Color nextTurn = maximizing ? Color.BLACK : Color.WHITE;

        board.setSearching(true);
        try{
            long rootHash = computeHash(board, turn);

            for(int currentDepth = 1; currentDepth <= maxDepth; currentDepth++){
                TTEntry ttEntry = probeTT(rootHash);
                Move ttMove = (ttEntry != null && ttEntry.bestMove != null) ? ttEntry.bestMove : bestMove;

                int[] scores = scoreMoves(board, rootMoves, turn, 0, ttMove);
                double alpha = -INF;
                double beta = INF;
                Move currentBestMove = null;
                double bestValue = maximizing ? -INF : INF;

                for(int i = 0; i < rootMoves.size(); i++){
                    Move move = pickNextMove(rootMoves, scores, i);

                    board.makeMoveForSearch(move, turn, undoStack[0]);
                    double value = minimax(board, currentDepth - 1, 1, alpha, beta, nextTurn);
                    board.unmakeMoveForSearch(move, turn, undoStack[0]);

                    if(timeUp){
                        break;
                    }

                    if(maximizing){
                        if(value > bestValue){
                            bestValue = value;
                            currentBestMove = move;
                        }
                        if(value > alpha){
                            alpha = value;
                        }
                    }
                    else{
                        if(value < bestValue){
                            bestValue = value;
                            currentBestMove = move;
                        }
                        if(value < beta){
                            beta = value;
                        }
                    }

                    if(alpha >= beta){
                        break;
                    }
                }

                board.refreshSearchState();

                if(timeUp){
                    break;
                }

                if(currentBestMove != null){
                    bestMove = currentBestMove;
                    storeTT(rootHash, bestValue, currentDepth, TT_EXACT, bestMove);
                }

                if(Math.abs(bestValue) >= MATE_THRESHOLD){
                    break;
                }
            }
        }
        finally{
            board.refreshSearchState();
            board.setSearching(false);
        }

        return bestMove;
    }

    private double minimax(ChessBoard board, int depth, int ply, double alpha, double beta, Color currentTurn){
        if(isTimeUp()){
            return 0.0;
        }

        double alphaOrig = alpha;
        double betaOrig = beta;

        long hash = computeHash(board, currentTurn);
        TTEntry ttEntry = probeTT(hash);
        Move ttMove = null;

        if(ttEntry != null){
            ttMove = ttEntry.bestMove;
            if(ttEntry.depth >= depth && ply > 0 && Math.abs(ttEntry.value) < MATE_THRESHOLD){
                if(ttEntry.flag == TT_EXACT){
                    return ttEntry.value;
                }
                else if(ttEntry.flag == TT_LOWERBOUND){
                    alpha = Math.max(alpha, ttEntry.value);
                }
                else if(ttEntry.flag == TT_UPPERBOUND){
                    beta = Math.min(beta, ttEntry.value);
                }
                if(alpha >= beta){
                    return ttEntry.value;
                }
            }
        }

        List<Move> moves = board.getMoveList(currentTurn);
        if(board.gameEnded(moves, currentTurn)){
            return board.getPositionEvaluation(moves, currentTurn, depth);
        }

        if(depth <= 0){
            return quiescence(board, alpha, beta, currentTurn, 0);
        }

        boolean maximizing = (currentTurn == Color.WHITE);
        Color nextTurn = maximizing ? Color.BLACK : Color.WHITE;

        int[] scores = scoreMoves(board, moves, currentTurn, ply, ttMove);
        Move bestMove = null;
        double bestEval;

        if(maximizing){
            bestEval = -INF;
            for(int i = 0; i < moves.size(); i++){
                Move move = pickNextMove(moves, scores, i);
                boolean isQuiet = isQuietMove(board, move);

                board.makeMoveForSearch(move, currentTurn, undoStack[ply]);
                double eval = minimax(board, depth - 1, ply + 1, alpha, beta, nextTurn);
                board.unmakeMoveForSearch(move, currentTurn, undoStack[ply]);

                if(timeUp){
                    return 0.0;
                }

                if(eval > bestEval){
                    bestEval = eval;
                    bestMove = move;
                }
                if(eval > alpha){
                    alpha = eval;
                }

                if(beta <= alpha){
                    if(isQuiet){
                        recordCutoff(move, currentTurn, depth, ply);
                    }
                    break;
                }
            }
        }
        else{
            bestEval = INF;
            for(int i = 0; i < moves.size(); i++){
                Move move = pickNextMove(moves, scores, i);
                boolean isQuiet = isQuietMove(board, move);

                board.makeMoveForSearch(move, currentTurn, undoStack[ply]);
                double eval = minimax(board, depth - 1, ply + 1, alpha, beta, nextTurn);
                board.unmakeMoveForSearch(move, currentTurn, undoStack[ply]);

                if(timeUp){
                    return 0.0;
                }

                if(eval < bestEval){
                    bestEval = eval;
                    bestMove = move;
                }
                if(eval < beta){
                    beta = eval;
                }

                if(beta <= alpha){
                    if(isQuiet){
                        recordCutoff(move, currentTurn, depth, ply);
                    }
                    break;
                }
            }
        }

        int flag;
        if(bestEval <= alphaOrig){
            flag = TT_UPPERBOUND;
        }
        else if(bestEval >= betaOrig){
            flag = TT_LOWERBOUND;
        }
        else{
            flag = TT_EXACT;
        }
        storeTT(hash, bestEval, depth, flag, bestMove);

        return bestEval;
    }

    private double quiescence(ChessBoard board, double alpha, double beta, Color currentTurn, int qPly){
        if(isTimeUp()){
            return 0.0;
        }

        List<Move> moves = board.getMoveList(currentTurn);
        if(board.gameEnded(moves, currentTurn)){
            return board.getPositionEvaluation(moves, currentTurn, 0);
        }

        boolean inCheck = board.isInCheck();
        boolean maximizing = (currentTurn == Color.WHITE);
        Color nextTurn = maximizing ? Color.BLACK : Color.WHITE;
        double standPat = 0.0;

        if(!inCheck){
            standPat = board.getPositionEvaluation(moves, currentTurn, 0);
            if(qPly >= MAX_Q_DEPTH){
                return standPat;
            }

            if(maximizing){
                if(standPat >= beta){
                    return standPat;
                }
                if(standPat > alpha){
                    alpha = standPat;
                }
            }
            else{
                if(standPat <= alpha){
                    return standPat;
                }
                if(standPat < beta){
                    beta = standPat;
                }
            }

            List<Move> noisyMoves = new ArrayList<>();
            for(Move m : moves){
                if(isCapture(board, m) || m.getPromotion() != Promotion.NO_PROMOTION){
                    noisyMoves.add(m);
                }
            }
            moves = noisyMoves;

            if(moves.isEmpty()){
                return standPat;
            }
        }
        else if(qPly >= MAX_Q_DEPTH){
            return board.getPositionEvaluation(moves, currentTurn, 0);
        }

        int[] scores = scoreMoves(board, moves, currentTurn, maxDepth + qPly, null);
        UndoState undo = undoStack[maxDepth + qPly];

        if(maximizing){
            double maxEval = inCheck ? -INF : standPat;
            for(int i = 0; i < moves.size(); i++){
                Move move = pickNextMove(moves, scores, i);

                board.makeMoveForSearch(move, currentTurn, undo);
                double eval = quiescence(board, alpha, beta, nextTurn, qPly + 1);
                board.unmakeMoveForSearch(move, currentTurn, undo);

                if(timeUp){
                    return 0.0;
                }

                if(eval > maxEval){
                    maxEval = eval;
                }
                if(eval > alpha){
                    alpha = eval;
                }
                if(beta <= alpha){
                    break;
                }
            }
            return maxEval;
        }
        else{
            double minEval = inCheck ? INF : standPat;
            for(int i = 0; i < moves.size(); i++){
                Move move = pickNextMove(moves, scores, i);

                board.makeMoveForSearch(move, currentTurn, undo);
                double eval = quiescence(board, alpha, beta, nextTurn, qPly + 1);
                board.unmakeMoveForSearch(move, currentTurn, undo);

                if(timeUp){
                    return 0.0;
                }

                if(eval < minEval){
                    minEval = eval;
                }
                if(eval < beta){
                    beta = eval;
                }
                if(beta <= alpha){
                    break;
                }
            }
            return minEval;
        }
    }

    private boolean isTimeUp(){
        if(timeUp){
            return true;
        }
        if(timeLimitMs > 0 && System.nanoTime() >= deadlineNanos){
            timeUp = true;
        }
        return timeUp;
    }

    private boolean isQuietMove(ChessBoard board, Move move){
        return !isCapture(board, move)
                && move.getPromotion() == Promotion.NO_PROMOTION
                && !move.getCastleShort()
                && !move.getCastleLong();
    }

    private int[] scoreMoves(ChessBoard board, List<Move> moves, Color turn, int ply, Move ttMove){
        int[] scores = new int[moves.size()];
        boolean[][] enemyCover = board.getBGrid(turn);
        int colorIdx = (turn == Color.WHITE) ? 0 : 1;

        for(int i = 0; i < moves.size(); i++){
            Move m = moves.get(i);

            if(ttMove != null && m.sameMove(ttMove)){
                scores[i] = 100_000;
                continue;
            }

            if(m.getCastleShort() || m.getCastleLong()){
                scores[i] = 8_500;
                continue;
            }

            int score = 0;
            Piece attacker = board.getPiece(m.getInRow(), m.getInColumn());
            Piece victim = board.getPiece(m.getFinRow(), m.getFinColumn());
            int attackerVal = (attacker != null) ? attacker.getValue() : 0;

            if(victim != null || m.getEnpassant()){
                int victimVal = m.getEnpassant() ? ChessBoard.PAWN_VALUE : victim.getValue();
                score += 10_000 + (victimVal * 100) - attackerVal;
            }

            if(m.getPromotion() != Promotion.NO_PROMOTION){
                score += 9_000 + getPromotionValue(m.getPromotion()) * 100;
            }

            if(score == 0){
                if(ply < killerMoves.length && killerMoves[ply][0] != null && m.sameMove(killerMoves[ply][0])){
                    score += 8_000;
                }
                else if(ply < killerMoves.length && killerMoves[ply][1] != null && m.sameMove(killerMoves[ply][1])){
                    score += 7_000;
                }
                else{
                    int fromSq = m.getInRow() * 8 + m.getInColumn();
                    int toSq = m.getFinRow() * 8 + m.getFinColumn();
                    score += Math.min(history[colorIdx][fromSq][toSq], 6_000);
                }
            }

            if(enemyCover[m.getFinRow()][m.getFinColumn()] && attackerVal > ChessBoard.PAWN_VALUE){
                score -= attackerVal * 50;
            }

            scores[i] = score;
        }
        return scores;
    }

    private Move pickNextMove(List<Move> moves, int[] scores, int startIndex){
        int bestIdx = startIndex;
        int bestScore = scores[startIndex];

        for(int j = startIndex + 1; j < moves.size(); j++){
            if(scores[j] > bestScore){
                bestScore = scores[j];
                bestIdx = j;
            }
        }

        if(bestIdx != startIndex){
            Move tempMove = moves.get(startIndex);
            moves.set(startIndex, moves.get(bestIdx));
            moves.set(bestIdx, tempMove);

            int tempScore = scores[startIndex];
            scores[startIndex] = scores[bestIdx];
            scores[bestIdx] = tempScore;
        }
        return moves.get(startIndex);
    }

    private void recordCutoff(Move move, Color turn, int depth, int ply){
        if(ply < killerMoves.length && (killerMoves[ply][0] == null || !move.sameMove(killerMoves[ply][0]))){
            killerMoves[ply][1] = killerMoves[ply][0];
            killerMoves[ply][0] = move;
        }
        int colorIdx = (turn == Color.WHITE) ? 0 : 1;
        int fromSq = move.getInRow() * 8 + move.getInColumn();
        int toSq = move.getFinRow() * 8 + move.getFinColumn();
        history[colorIdx][fromSq][toSq] += depth * depth;
    }

    private void decayHistory(){
        for(int c = 0; c < 2; c++){
            for(int from = 0; from < 64; from++){
                for(int to = 0; to < 64; to++){
                    history[c][from][to] >>= 1;
                }
            }
        }
    }

    private TTEntry probeTT(long hash){
        TTEntry entry = transpositionTable[(int) (hash & TT_MASK)];
        if(entry != null && entry.key == hash){
            return entry;
        }
        return null;
    }

    private void storeTT(long hash, double value, int depth, int flag, Move bestMove){
        int idx = (int) (hash & TT_MASK);
        TTEntry existing = transpositionTable[idx];
        if(existing == null || existing.key != hash || depth >= existing.depth){
            transpositionTable[idx] = new TTEntry(hash, value, depth, flag, bestMove);
        }
    }

    private long computeHash(ChessBoard board, Color turn){
        long hash = 0L;
        for(int r = 0; r < 8; r++){
            for(int c = 0; c < 8; c++){
                Piece p = board.getPiece(r, c);
                if(p != null){
                    int idx = getPieceZobristIndex(p);
                    if(idx >= 0){
                        hash ^= ZOBRIST_PIECES[idx][r][c];
                    }
                    if(p instanceof Pawn && p.getColor() != turn && ((Pawn) p).getEnPassantAble()){
                        hash ^= ZOBRIST_EN_PASSANT[c];
                    }
                }
            }
        }

        if(canCastle(board, 7, 4, 7, 7, Color.WHITE)){
            hash ^= ZOBRIST_CASTLING[0];
        }
        if(canCastle(board, 7, 4, 7, 0, Color.WHITE)){
            hash ^= ZOBRIST_CASTLING[1];
        }
        if(canCastle(board, 0, 4, 0, 7, Color.BLACK)){
            hash ^= ZOBRIST_CASTLING[2];
        }
        if(canCastle(board, 0, 4, 0, 0, Color.BLACK)){
            hash ^= ZOBRIST_CASTLING[3];
        }

        if(turn == Color.BLACK){
            hash ^= ZOBRIST_BLACK_TURN;
        }
        return hash;
    }

    private int getPieceZobristIndex(Piece p){
        int offset = (p.getColor() == Color.WHITE) ? 0 : 6;
        if(p instanceof Pawn){
            return offset;
        }
        if(p instanceof Knight){
            return offset + 1;
        }
        if(p instanceof Bishop){
            return offset + 2;
        }
        if(p instanceof Rook){
            return offset + 3;
        }
        if(p instanceof Queen){
            return offset + 4;
        }
        if(p instanceof King){
            return offset + 5;
        }
        return -1;
    }

    private boolean isCapture(ChessBoard board, Move move){
        if(move.getCastleShort() || move.getCastleLong()){
            return false;
        }
        return move.getEnpassant() || board.getPiece(move.getFinRow(), move.getFinColumn()) != null;
    }

    private int getPromotionValue(Promotion p){
        return switch(p){
            case QUEEN -> ChessBoard.QUEEN_VALUE;
            case ROOK -> ChessBoard.ROOK_VALUE;
            case BISHOP -> ChessBoard.BISHOP_VALUE;
            case KNIGHT -> ChessBoard.KNIGHT_VALUE;
            case NO_PROMOTION -> 0;
        };
    }

    private boolean canCastle(ChessBoard board, int kingRow, int kingCol, int rookRow, int rookCol, Color color){
        Piece king = board.getPiece(kingRow, kingCol);
        Piece rook = board.getPiece(rookRow, rookCol);
        if(!(king instanceof King) || king.getColor() != color || ((King) king).getAlreadyMoved()){
            return false;
        }
        if(!(rook instanceof Rook) || rook.getColor() != color || ((Rook) rook).getAlreadyMoved()){
            return false;
        }
        return true;
    }
}