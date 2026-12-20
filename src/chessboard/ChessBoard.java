package chessboard;

import java.util.ArrayList;
import java.util.Collection;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Random;
import java.util.Scanner;
import java.util.TreeMap;

import pieces.*;
import chessboard.Move.Promotion;
import engines.Heater;

public class ChessBoard{

    private Heater whiteHeater;
    private Heater blackHeater;
    private static final int DIM = 8;
    public static final int KING_VALUE = 0;
    public static final int PAWN_VALUE = 1;
    public static final int KNIGHT_VALUE = 3;
    public static final int BISHOP_VALUE = 3;
    public static final int ROOK_VALUE = 5;
    public static final int QUEEN_VALUE = 9;
    private static Scanner scanner = new Scanner(System.in);
    private Piece[][] grid;
    private List<Piece> whitePieces;
    private List<Piece> blackPieces;
    private boolean[][] whiteCover;
    private boolean[][] blackCover;
    private int whitePoints;
    private int blackPoints;
    private boolean inCheck;
    private boolean doubleCheck;
    private Piece pieceChecking;
    private Map<String, Integer> positionHistory;
    private int fiftyMovesRuleCounter;
    private String outcome;
    private ChooseMoveMode whiteMode;
    private ChooseMoveMode blackMode;
    private boolean whiteCastled;
    private boolean blackCastled;
    private boolean searching = false;

    public enum Color{WHITE, BLACK}
    private enum ChooseMoveMode{PLAYER, RANDOM, HEATER}

    public ChessBoard(){
        grid = new Piece[DIM][DIM];
        whiteCover = new boolean[DIM][DIM];
        blackCover = new boolean[DIM][DIM];
        whitePieces = new ArrayList<>();
        blackPieces = new ArrayList<>();
        positionHistory = new HashMap<>();
    }

    public void setSearching(boolean searching){
        this.searching = searching;
    }

    public static class UndoState{
        Piece capturedPiece;
        int capturedRow;
        int capturedCol;
        Piece promotedPawn;
        Piece promotedPiece;
        Pawn prevEnPassantPawn;
        boolean prevAlreadyMoved;
        int prevWhitePoints;
        int prevBlackPoints;
        int prevFiftyMovesRuleCounter;
        boolean prevWhiteCastled;
        boolean prevBlackCastled;
        boolean prevInCheck;
        boolean prevDoubleCheck;
        Piece prevPieceChecking;
    }

    public void makeMoveForSearch(Move m, Color turn, UndoState undo){
        int inRow = m.getInRow();
        int inColumn = m.getInColumn();
        int finRow = m.getFinRow();
        int finColumn = m.getFinColumn();
        Promotion promotion = m.getPromotion();

        undo.capturedPiece = null;
        undo.promotedPawn = null;
        undo.promotedPiece = null;
        undo.prevEnPassantPawn = null;
        undo.prevAlreadyMoved = false;
        undo.prevWhitePoints = whitePoints;
        undo.prevBlackPoints = blackPoints;
        undo.prevFiftyMovesRuleCounter = fiftyMovesRuleCounter;
        undo.prevWhiteCastled = whiteCastled;
        undo.prevBlackCastled = blackCastled;
        undo.prevInCheck = inCheck;
        undo.prevDoubleCheck = doubleCheck;
        undo.prevPieceChecking = pieceChecking;

        for(Piece piece : getCurrentPieces(turn)){
            if(piece instanceof Pawn){
                Pawn pawn = (Pawn) piece;
                if(pawn.getEnPassantAble()){
                    undo.prevEnPassantPawn = pawn;
                    pawn.setEnPassantAble(false);
                    break;
                }
            }
        }

        boolean isPawnMove = false;

        if(m.getEnpassant()){
            isPawnMove = true;
            undo.capturedPiece = grid[inRow][finColumn];
            undo.capturedRow = inRow;
            undo.capturedCol = finColumn;
            removePiece(turn, inRow, finColumn);
            basicMove(inRow, inColumn, finRow, finColumn);
        }
        else if(m.getCastleShort()){
            castleShortLogic(turn);
        }
        else if(m.getCastleLong()){
            if(turn == Color.WHITE){
                whiteCastled = true;
            }
            else{
                blackCastled = true;
            }
            castleLongLogic(turn);
        }
        else if(promotion != Promotion.NO_PROMOTION){
            isPawnMove = true;
            int pInRow = (turn == Color.WHITE) ? 1 : 6;
            int pFinRow = (turn == Color.WHITE) ? 0 : 7;
            undo.promotedPawn = grid[pInRow][inColumn];
            if(grid[pFinRow][finColumn] != null){
                undo.capturedPiece = grid[pFinRow][finColumn];
                undo.capturedRow = pFinRow;
                undo.capturedCol = finColumn;
            }
            promotionLogic(turn, inColumn, finColumn, promotion);
            undo.promotedPiece = grid[pFinRow][finColumn];
        }
        else{
            Piece movingPiece = grid[inRow][inColumn];
            if(movingPiece instanceof Pawn){
                isPawnMove = true;
                if(m.getEnPassantAble()){
                    ((Pawn) movingPiece).setEnPassantAble(true);
                }
            }
            else if(movingPiece instanceof Rook){
                Rook r = (Rook) movingPiece;
                undo.prevAlreadyMoved = r.getAlreadyMoved();
                r.setAlreadyMoved(true);
            }
            else if(movingPiece instanceof King){
                King k = (King) movingPiece;
                undo.prevAlreadyMoved = k.getAlreadyMoved();
                k.setAlreadyMoved(true);
            }

            if(grid[finRow][finColumn] != null){
                undo.capturedPiece = grid[finRow][finColumn];
                undo.capturedRow = finRow;
                undo.capturedCol = finColumn;
                removePiece(turn, finRow, finColumn);
            }
            basicMove(inRow, inColumn, finRow, finColumn);
        }

        if(undo.capturedPiece != null){
            if(turn == Color.WHITE){
                blackPoints -= undo.capturedPiece.getValue();
            }
            else{
                whitePoints -= undo.capturedPiece.getValue();
            }
        }
        if(undo.promotedPiece != null){
            int gain = undo.promotedPiece.getValue() - PAWN_VALUE;
            if(turn == Color.WHITE){
                whitePoints += gain;
            }
            else{
                blackPoints += gain;
            }
        }

        if(isPawnMove || undo.capturedPiece != null){
            fiftyMovesRuleCounter = 0;
        }
        else{
            fiftyMovesRuleCounter++;
        }

        updateCheckLogic(turn);
        updatePins();
        refreshCovers();
    }

    public void unmakeMoveForSearch(Move m, Color turn, UndoState undo){
        int inRow = m.getInRow();
        int inColumn = m.getInColumn();
        int finRow = m.getFinRow();
        int finColumn = m.getFinColumn();

        if(m.getCastleShort()){
            int row = (turn == Color.WHITE) ? 7 : 0;
            King k = (King) grid[row][6];
            Rook r = (Rook) grid[row][5];
            k.setAlreadyMoved(false);
            r.setAlreadyMoved(false);
            grid[row][4] = k;
            grid[row][7] = r;
            grid[row][6] = null;
            grid[row][5] = null;
            k.setColumn(4);
            r.setColumn(7);
        }
        else if(m.getCastleLong()){
            int row = (turn == Color.WHITE) ? 7 : 0;
            King k = (King) grid[row][2];
            Rook r = (Rook) grid[row][3];
            k.setAlreadyMoved(false);
            r.setAlreadyMoved(false);
            grid[row][4] = k;
            grid[row][0] = r;
            grid[row][2] = null;
            grid[row][3] = null;
            k.setColumn(4);
            r.setColumn(0);
        }
        else if(undo.promotedPiece != null){
            int pInRow = (turn == Color.WHITE) ? 1 : 6;
            int pFinRow = (turn == Color.WHITE) ? 0 : 7;
            List<Piece> ownPieces = getCurrentPieces(turn);
            ownPieces.remove(undo.promotedPiece);
            ownPieces.add(undo.promotedPawn);
            grid[pInRow][inColumn] = undo.promotedPawn;
            grid[pFinRow][finColumn] = null;
        }
        else{
            Piece movedPiece = grid[finRow][finColumn];
            basicMove(finRow, finColumn, inRow, inColumn);

            if(m.getEnPassantAble()){
                ((Pawn) movedPiece).setEnPassantAble(false);
            }
            else if(movedPiece instanceof Rook){
                ((Rook) movedPiece).setAlreadyMoved(undo.prevAlreadyMoved);
            }
            else if(movedPiece instanceof King){
                ((King) movedPiece).setAlreadyMoved(undo.prevAlreadyMoved);
            }
        }

        if(undo.capturedPiece != null){
            grid[undo.capturedRow][undo.capturedCol] = undo.capturedPiece;
            if(turn == Color.WHITE){
                blackPieces.add(undo.capturedPiece);
            }
            else{
                whitePieces.add(undo.capturedPiece);
            }
        }

        if(undo.prevEnPassantPawn != null){
            undo.prevEnPassantPawn.setEnPassantAble(true);
        }

        whitePoints = undo.prevWhitePoints;
        blackPoints = undo.prevBlackPoints;
        fiftyMovesRuleCounter = undo.prevFiftyMovesRuleCounter;
        whiteCastled = undo.prevWhiteCastled;
        blackCastled = undo.prevBlackCastled;
        inCheck = undo.prevInCheck;
        doubleCheck = undo.prevDoubleCheck;
        pieceChecking = undo.prevPieceChecking;
    }

    public void refreshSearchState(){
        updatePins();
        refreshCovers();
    }

    public boolean[][] getBGrid(Color turn){
        if(turn == Color.WHITE)
            return blackCover;
        return whiteCover;
    }

    public boolean isInCheck(){
        return inCheck || doubleCheck;
    }

    public void startingPosition(){
        for(int i = 0; i < DIM; i++){
            whitePieces.add(grid[6][i] = new Pawn(PAWN_VALUE, Color.WHITE, 6, i, false)); 
            blackPieces.add(grid[1][i] = new Pawn(PAWN_VALUE, Color.BLACK, 1, i, false));
        }
        for(int i = 0; i <= 1; i++){
            whitePieces.add(grid[7][i*7] = new Rook(ROOK_VALUE, Color.WHITE, 7, i*7, false));
            blackPieces.add(grid[0][i*7] = new Rook(ROOK_VALUE, Color.BLACK, 0, i*7, false));
        }
        for(int i = 0; i <= 1; i++){
            whitePieces.add(grid[7][1+i*5] = new Knight(KNIGHT_VALUE, Color.WHITE, 7, 1+i*5));
            blackPieces.add(grid[0][1+i*5] = new Knight(KNIGHT_VALUE, Color.BLACK, 0, 1+i*5));
        }
        for(int i = 0; i <= 1; i++){
            whitePieces.add(grid[7][2+i*3] = new Bishop(BISHOP_VALUE, Color.WHITE, 7, 2+i*3));
            blackPieces.add(grid[0][2+i*3] = new Bishop(BISHOP_VALUE, Color.BLACK, 0, 2+i*3));
        }
        whitePieces.add(grid[7][3] = new Queen(QUEEN_VALUE, Color.WHITE, 7, 3));
        blackPieces.add(grid[0][3] = new Queen(QUEEN_VALUE, Color.BLACK, 0, 3));
        whitePieces.add(grid[7][4] = new King(KING_VALUE, Color.WHITE, 7, 4, false, this));
        blackPieces.add(grid[0][4] = new King(KING_VALUE, Color.BLACK, 0, 4, false, this));
        for(Piece p : whitePieces)
            p.cover(grid, whiteCover);
        for(Piece p: blackPieces)
            p.cover(grid, blackCover);
        whitePoints = 39;
        blackPoints = 39;
        fiftyMovesRuleCounter = 0;
        pieceChecking = null;
        inCheck = false;
        doubleCheck = false;
        updatePositionHistory(Color.WHITE, false, -1, -1);
    }

    public void configuration(){
        IO.print("\nAvailable modes:\n\n1) Player\n2) Random\n3) Heater");
        IO.print("\n\nChoose a mode for white: ");
        whiteMode = getValidMode();
        if(whiteMode == ChooseMoveMode.HEATER)
            whiteHeater = configureHeater(Color.WHITE);
        IO.print("\nChoose a mode for black: ");
        blackMode = getValidMode();
        if(blackMode == ChooseMoveMode.HEATER)
            blackHeater = configureHeater(Color.BLACK);
    }

    public Piece getPiece(int row, int column){
        return grid[row][column];
    }

    public List<Move> getMoveList(Color turn){
        List<Move> moves = new ArrayList<>();
        boolean[][] squaresForCheck;
        Piece king = getKing(turn);

        if (!doubleCheck){
            for (Piece p : getCurrentPieces(turn)){
                if (!(p instanceof King))
                    moves.addAll(p.getMoves(grid));
            }
            if (inCheck){
                List<Move> movesInCheck = new ArrayList<>();
                squaresForCheck = pieceChecking.squaresForCheck(king.getRow(), king.getColumn());
                for (Move move : moves){
                    boolean blocksOrCaptures = squaresForCheck[move.getFinRow()][move.getFinColumn()];
                    boolean capturesCheckerEnPassant = move.getEnpassant() && squaresForCheck[move.getInRow()][move.getFinColumn()];
                    if (blocksOrCaptures || capturesCheckerEnPassant)
                        movesInCheck.add(move);
                }
                moves = movesInCheck;
            }
        }
        moves.addAll(king.getMoves(grid));
        return moves;
    }

    public Map<String, Move> getMoves(Color turn){
    Map<String, Move> movesCoord = new TreeMap<>();
    for (Move move : getMoveList(turn))
        movesCoord.put(move.toString(), move);
    return movesCoord;
    }

    public Move chooseMove(Map<String, Move> moves, Color turn){
        ChooseMoveMode currentMode = (turn == Color.WHITE) ? whiteMode : blackMode;
        Move chosenMove = null;
        switch(currentMode){
            case PLAYER -> chosenMove = getPlayerMove(moves); 
            case RANDOM -> chosenMove = getRandomMove(moves);
            case HEATER -> {
                Heater currentHeater = (turn == Color.WHITE) ? whiteHeater : blackHeater;
                chosenMove = currentHeater.findBestMove(this, turn);
                IO.print("\n\nHeater plays " + chosenMove + ".\n");
            }
        }
        return chosenMove;
    }

    public void move(Move m, Color turn){
        
        int inRow = m.getInRow();
        int inColumn = m.getInColumn();
        int finRow = m.getFinRow();
        int finColumn = m.getFinColumn();
        Promotion promotion = m.getPromotion();
        
        enPassantRefresh(turn);
        alreadyMovedLogic(inRow, inColumn);

        if(m.getEnpassant()){
            removePiece(turn, inRow, finColumn);
            basicMove(inRow, inColumn, finRow, finColumn);
        }   
        else if(m.getCastleShort()){
            castleShortLogic(turn);
        }
        else if(m.getCastleLong()){
            castleLongLogic(turn);
        }
        else if(promotion != Promotion.NO_PROMOTION){
            promotionLogic(turn, inColumn, finColumn, promotion);
        }
        else{
            if(m.getEnPassantAble())
                enPassantAbleLogic(inRow, inColumn);
            removePiece(turn, finRow, finColumn);
            basicMove(inRow, inColumn, finRow, finColumn);
        }
        updateCheckLogic(turn);
        updatePins();
        refreshCovers();
        int previousPoints = (turn == Color.WHITE) ? whitePoints : blackPoints;
        int previousEnemyPoints = (turn == Color.WHITE) ? blackPoints : whitePoints;
        refreshPoints();
        updateFiftyMovesRuleCounter(previousPoints, previousEnemyPoints, grid[finRow][finColumn]);
        updatePositionHistory((turn == Color.WHITE ? Color.BLACK : Color.WHITE), m.getEnPassantAble(), finRow, finColumn);

    }

    public boolean gameEnded(Collection<Move> moves, Color turn) {
        if(moves.isEmpty() && (inCheck || doubleCheck)){
            outcome = (turn == Color.WHITE) ? "Black wins (by checkmate)" : "White wins (by checkmate)";
            return true;
        }
        else if(moves.isEmpty()){
            outcome = "Draw (by stall)";
            return true;
        }
        else if(fiftyMovesRuleCounter >= 100){
            outcome = "Draw (by 50 moves rule)";
            return true;
        }
        else if(insufficientMaterial()){
            outcome = "Draw (by insufficient material)";
            return true;
        }
        else if(threefoldRepetition()){
            outcome = "Draw (by threefold repetition)";
            return true;
        }
        return false;
    }

    public void printChessBoard(){
        char element;
        IO.println();
        IO.print("   ");
        for(int k = 0; k < 49; k++)
                IO.print("-");
        IO.println();
        for(int i = 0; i < DIM; i++){
            IO.print(8 - i + "  ");
            for(int j = 0; j < DIM; j++){
                if(grid[i][j] != null)
                    element = grid[i][j].getSymbol();
                else
                    element = ' ';
                if(grid[i][j] instanceof Piece && grid[i][j].getColor() == Color.BLACK)
                    element = Character.toLowerCase(element);
                IO.print("|  " + element + "  ");
            }
            IO.println("|");
            IO.print("   ");
            for(int k = 0; k < 49; k++)
                IO.print("-");
            IO.println();
        }
        IO.print("      ");
        char[] coords = {'a', 'b', 'c', 'd', 'e', 'f', 'g', 'h'};
        for(char coord : coords)
            IO.print(coord + "     ");
        IO.print("\n\n");
        if(whitePoints > blackPoints)
            IO.print("White is leading material-wise (+" + (whitePoints - blackPoints) + ").");
        else if(blackPoints > whitePoints)
            IO.print("Black is leading material-wise (+" + (blackPoints - whitePoints) + ").");
        else
            IO.print("Position is equal material-wise.");
    
    }

    public void printOutcome(){
        IO.println("\n\n" + outcome + ".\n");
    }

    public double getPositionEvaluation(Collection<Move> moves, Color turn, int currentDepth){
        if(moves.isEmpty() && (inCheck || doubleCheck))
            return (turn == Color.WHITE) ?  - (10000 + currentDepth) : (10000 + currentDepth);
        else if((moves.isEmpty() && !inCheck && !doubleCheck) || fiftyMovesRuleCounter >= 100 || insufficientMaterial() || threefoldRepetition())
            return 0;
        double evaluation = whitePoints - blackPoints;
        evaluation += controlPoints(Color.WHITE) - controlPoints(Color.BLACK);
        evaluation += developmentPoints(Color.WHITE) - developmentPoints(Color.BLACK);
        evaluation += pieceBlockingPoints(Color.WHITE) - pieceBlockingPoints(Color.BLACK);
        evaluation += doublePawnPoints(Color.WHITE) - doublePawnPoints(Color.BLACK);
        evaluation += bishopPairPoints(Color.WHITE) - bishopPairPoints(Color.BLACK);
        evaluation += kingSafetyPoints(Color.WHITE) - kingSafetyPoints(Color.BLACK);
        evaluation += centerPawnPoints(Color.WHITE) - centerPawnPoints(Color.BLACK);
        evaluation += mobilityPoints(Color.WHITE) - mobilityPoints(Color.BLACK);
        return evaluation;
    }

    private double controlPoints(Color turn){
        double controlPoints = 0;
        boolean[][] currentCover = (turn == Color.WHITE) ? whiteCover : blackCover;
        for(int i = 3; i < 5; i++){
            for(int j = 3; j < 5; j++)
                if(currentCover[i][j])
                    controlPoints += 0.1;
        }
        for(int i = 2; i < 6; i += 3){
            for(int j = 2; j < 6; j+= 3)
                if(currentCover[i][j])
                    controlPoints += 0.05;
        }
        for(int i = 3; i < 5; i++){
            for(int j = 2; j < 6; j += 3)
                if(currentCover[i][j])
                    controlPoints += 0.05;
        }
        for(int i = 2; i < 6; i += 3){
            for(int j = 3; j < 5; j++)
                if(currentCover[i][j])
                    controlPoints += 0.1;
        }
        return controlPoints;
    }

    private double developmentPoints(Color turn){
        double developmentPoints = 0;
        boolean actualCastle = (turn == Color.WHITE) ? whiteCastled : blackCastled;
        if(!actualCastle)
            developmentPoints -= 0.6;
        int row = (turn == Color.WHITE) ? 7 : 0;
        if(grid[row][1] instanceof Knight && grid[row][1].getColor() == turn)
            developmentPoints -= 0.2;
        if(grid[row][6] instanceof Knight && grid[row][6].getColor() == turn)
            developmentPoints -= 0.2;
        if(grid[row][2] instanceof Bishop && grid[row][2].getColor() == turn)
            developmentPoints -= 0.2;
        if(grid[row][5] instanceof Bishop && grid[row][5].getColor() == turn)
            developmentPoints -= 0.2;
        return developmentPoints;
    }

    private double pieceBlockingPoints(Color turn){
        double pieceBlockingPoints = 0;
        int offset = (turn == Color.WHITE) ? -1 : 1;
        for(Piece piece : getCurrentPieces(turn)){
            if(piece instanceof Pawn && (piece.getColumn() == 3 || piece.getColumn() == 4) &&(grid[piece.getRow() + offset][piece.getColumn()] instanceof Queen || grid[piece.getRow() + offset][piece.getColumn()] instanceof Bishop) && grid[piece.getRow() + offset][piece.getColumn()].getColor() == turn)
                    pieceBlockingPoints -= 0.5;
        }
        return pieceBlockingPoints;
    }

    private double doublePawnPoints(Color turn){
        double doublePawnPoints = 0;
        int count;
        for(int i = 0; i < DIM; i++){
            count = 0;
            for(int j = 0; j < DIM; j++){
                if(grid[j][i] instanceof Pawn && grid[j][i].getColor() == turn)
                    count ++;
                }
            if(count > 1)
                doublePawnPoints -= (count - 1) * 0.2; 
        }
        return doublePawnPoints;
    }

    private double bishopPairPoints(Color turn){
        int count = 0;
        for(Piece piece : getCurrentPieces(turn)){
            if(piece instanceof Bishop)
                count ++;
        }
        if(count >= 2)
            return 0.3;
        return 0;

    }

    private double kingSafetyPoints(Color turn){
        int row = (turn == Color.WHITE) ? 7 : 0;
        int offset = (turn == Color.WHITE) ? -1 : 1;
        int offset2 = (turn == Color.WHITE) ? -2 : 2;

        if(grid[row][6] instanceof King && grid[row][6].getColor() == turn){
            boolean fPawn = isFriendlyPawn(row + offset, 5, turn);
            boolean hPawn = isFriendlyPawn(row + offset, 7, turn) || isFriendlyPawn(row + offset2, 7, turn);
            boolean gStandard = isFriendlyPawn(row + offset, 6, turn);
            boolean gFianchetto = isFriendlyBishop(row + offset, 6, turn) && isFriendlyPawn(row + offset2, 6, turn);

            if(fPawn && hPawn && (gStandard || gFianchetto)){
                return 0.8;
            }
        }
        else if((grid[row][2] instanceof King && grid[row][2].getColor() == turn)
                || (grid[row][1] instanceof King && grid[row][1].getColor() == turn)){
            boolean aPawn = isFriendlyPawn(row + offset, 0, turn) || isFriendlyPawn(row + offset2, 0, turn);
            boolean cPawn = isFriendlyPawn(row + offset, 2, turn);
            boolean bStandard = isFriendlyPawn(row + offset, 1, turn);
            boolean bFianchetto = isFriendlyBishop(row + offset, 1, turn) && isFriendlyPawn(row + offset2, 1, turn);

            if(aPawn && cPawn && (bStandard || bFianchetto)){
                return (grid[row][1] instanceof King) ? 0.5 : 0.4;
            }
        }

        return 0;
    }

    private double centerPawnPoints(Color turn){
        double points = 0;
        int enemyHalfRow = (turn == Color.WHITE) ? 3 : 4;
        int supportRowOffset = (turn == Color.WHITE) ? 1 : -1;

        for(int row = 3; row <= 4; row++){
            for(int col = 3; col <= 4; col++){
                if(grid[row][col] instanceof Pawn && grid[row][col].getColor() == turn){
                    points += 0.25;
                    if(row == enemyHalfRow){
                        points += 0.15;
                        int supportRow = row + supportRowOffset;
                        if((col > 0 && isFriendlyPawn(supportRow, col - 1, turn))
                                || (col < DIM - 1 && isFriendlyPawn(supportRow, col + 1, turn))){
                            points += 0.15;
                        }
                    }
                }
            }
        }
        return points;
    }

    private double mobilityPoints(Color turn){
        double mobility = 0;
        boolean[][] currentCover = (turn == Color.WHITE) ? whiteCover : blackCover;
        for(int row = 0; row < DIM; row++){
            for(int col = 0; col < DIM; col++){
                if(currentCover[row][col]){
                    mobility += 0.02;
                }
            }
        }
        return mobility;
    }

    private boolean isFriendlyPawn(int row, int column, Color turn){
        return grid[row][column] instanceof Pawn && grid[row][column].getColor() == turn;
    }

    private boolean isFriendlyBishop(int row, int column, Color turn){
        return grid[row][column] instanceof Bishop && grid[row][column].getColor() == turn;
    }

    //Start of private methods

    private Heater configureHeater(Color turn){
        String side = (turn == Color.WHITE) ? "white" : "black";
        IO.print("\nChoose max depth for " + side + " Heater (>= 1): ");
        int depth = getValidDepth();
        IO.print("\nChoose thinking time in seconds for " + side + " Heater (0 for no limit): ");
        long timeLimitMs = getValidTimeLimitMs();
        return new Heater(depth, timeLimitMs);
    }

    private int getValidDepth(){
        String input;
        while(true){
            input = scanner.nextLine();
            try{
                int depth = Integer.parseInt(input);
                if(depth >= 1)
                    return depth;
            }
            catch(NumberFormatException ignored){}
        }
    }

    private long getValidTimeLimitMs(){
        String input;
        while(true){
            input = scanner.nextLine().replace(',', '.');
            try{
                double seconds = Double.parseDouble(input);
                if(Double.isFinite(seconds) && seconds >= 0){
                    if(seconds == 0)
                        return 0L;
                    return Math.max(1L, Math.round(seconds * 1000.0));
                }
            }
            catch(NumberFormatException ignored){}
        }
    }

    private Move getPlayerMove(Map<String, Move> moves){
        String move = "";
        IO.print("\n");
        while(!moves.containsKey(move)){
            IO.print("\nInsert your move: ");
            move = scanner.nextLine();
        }
        return moves.get(move);
    }

    private Move getRandomMove(Map<String, Move> moves){
        List<Move> moveList = new ArrayList<>(moves.values());
        Random random = new Random();
        int index = random.nextInt(moveList.size());
        Move move = moveList.get(index);
        IO.print("\n\nComputer plays " + move + ".");
        IO.print("\n");
        return move;
    }

    private ChooseMoveMode getValidMode(){
        String mode;
        while(true){
            mode = scanner.nextLine();
            if(mode.compareTo("1") == 0)
                return ChooseMoveMode.PLAYER;
            if(mode.compareTo("2") == 0)
                return ChooseMoveMode.RANDOM;
            if(mode.compareTo("3") == 0)
                return ChooseMoveMode.HEATER;
        }
    }

    private boolean threefoldRepetition(){
        if(searching || positionHistory == null){
            return false;
        }
        for(int repetitions : positionHistory.values()){
            if(repetitions >= 3){
                return true;
            }
        }
        return false;
    }

    private void updatePositionHistory(Color turn, boolean enPassantAble, int rowENP, int columnENP){
        String position = getPositionID(turn, enPassantAble, rowENP, columnENP);
        Integer repetitions = positionHistory.get(position);
        if(repetitions == null)
            positionHistory.put(position, 1);
        else
            positionHistory.put(position, repetitions + 1);
    }
     
    private String getPositionID(Color turn, boolean enPassantAble, int rowENP, int columnENP){
        StringBuilder sb = new StringBuilder();
        for (int i = 0; i < DIM; i++){
            for (int j = 0; j < DIM; j++){
                if(grid[i][j] != null)
                    sb.append(grid[i][j].getSymbol()).append(grid[i][j].getColor()).append(i).append(j).append('_');
            }
        }
        sb.append(turn).append('_');
        if(enPassantAble)
            sb.append('y').append(rowENP).append(columnENP).append('_');
        else
            sb.append("n_");
        sb.append(getCastleID());
        return sb.toString();
    }

    private String getCastleID(){
        StringBuilder sb = new StringBuilder();
        sb.append('w');
        if(grid[7][4] != null && grid[7][4] instanceof King && pieceAlreadyMoved(grid[7][4]))
            sb.append("nn");
        else{
            if(grid[7][7] != null && grid[7][7] instanceof Rook && !pieceAlreadyMoved(grid[7][7]))
                sb.append('y');
            else
                sb.append('n');
            if(grid[7][0] != null && grid[7][0] instanceof Rook && !pieceAlreadyMoved(grid[7][0]))
                sb.append('y');
            else
                sb.append('n');
        }
        sb.append("_b");
        if(grid[0][4] != null && grid[0][4] instanceof King && pieceAlreadyMoved(grid[0][4]))
            sb.append("nn");
        else{
            if(grid[0][7] != null && grid[0][7] instanceof Rook && !pieceAlreadyMoved(grid[0][7]))
                sb.append('y');
            else
                sb.append('n');
            if(grid[0][0] != null && grid[0][0] instanceof Rook && !pieceAlreadyMoved(grid[0][0]))
                sb.append('y');
            else
                sb.append('n');
        }
        return sb.toString();
    }
    
    private boolean pieceAlreadyMoved(Piece piece){
        if(piece instanceof Rook){
            Rook rook = (Rook) piece;
            return(rook.getAlreadyMoved());
        }
        else if(piece instanceof King){
            King king = (King) piece;
            return(king.getAlreadyMoved());
        }
        return false;
    }

    private boolean insufficientMaterial(){
        int whiteBishops = 0;
        int blackBishops = 0;
        int whiteKnights = 0;
        int blackKnights = 0;
        for(Piece piece : whitePieces){
            if(piece instanceof Pawn || piece instanceof Rook || piece instanceof Queen)
                return false;
            else if(piece instanceof Bishop)
                whiteBishops++;
            else if(piece instanceof Knight)
                whiteKnights++;
        }
        for(Piece piece : blackPieces){
            if(piece instanceof Pawn || piece instanceof Rook || piece instanceof Queen)
                return false;
            else if(piece instanceof Bishop)
                blackBishops++;
            else if(piece instanceof Knight)
                blackKnights++;
        }
        if((whiteBishops + whiteKnights <= 1 && blackBishops + blackKnights <= 1) || (whiteKnights + blackKnights <= 2 && whiteBishops + blackBishops == 0))
            return true;
        return false;
    }

    private void updateFiftyMovesRuleCounter(int previousPoints, int previousEnemyPoints, Piece piece){
        int currentPoints = (piece.getColor() == Color.WHITE) ? whitePoints : blackPoints;
        int currentEnemyPoints = (piece.getColor() == Color.WHITE) ? blackPoints : whitePoints;
        if(piece instanceof Pawn || currentPoints - previousPoints != 0 || currentEnemyPoints - previousEnemyPoints != 0)
            fiftyMovesRuleCounter = 0;
        else
            fiftyMovesRuleCounter++;
    }

    private List<Piece> getCurrentPieces(Color turn){
        return (turn == Color.WHITE) ? whitePieces : blackPieces;
    }

    private Piece getKing(Color turn){
        for(Piece p : getCurrentPieces(turn)){
            if(p instanceof King)
                return p;
        }
        return null;
    }

    private void updatePins(){
        for(Piece piece : whitePieces)
            piece.resetPins();
        for(Piece piece : blackPieces)
            piece.resetPins();
        for(Piece piece : whitePieces)
            piece.pins(grid);
        for(Piece piece : blackPieces)
            piece.pins(grid);
    }

    private void refreshPoints(){
        whitePoints = 0;
        blackPoints = 0;
        for(Piece piece : whitePieces)
            whitePoints += piece.getValue();
        for(Piece piece : blackPieces)
            blackPoints += piece.getValue();
    }

    private void enPassantAbleLogic(int row, int column){
        Pawn p = (Pawn) grid[row][column];
        p.setEnPassantAble(true);
    }

    private void promotionLogic(Color turn, int inColumn, int finColumn, Promotion promotion){
        int inRow = (turn == Color.WHITE) ? 1 : 6;
        int finRow = (turn == Color.WHITE) ? 0 : 7;
        removePiece(turn, finRow, finColumn);
        switch(promotion){
            case Promotion.KNIGHT:
                grid[finRow][finColumn] = new Knight(KNIGHT_VALUE, turn, finRow, finColumn);
                break;
            case Promotion.BISHOP:
                grid[finRow][finColumn] = new Bishop(BISHOP_VALUE, turn, finRow, finColumn);
                break;
            case Promotion.ROOK:
                grid[finRow][finColumn] = new Rook(ROOK_VALUE, turn, finRow, finColumn, true);
                break;
            case Promotion.QUEEN:
                grid[finRow][finColumn] = new Queen(QUEEN_VALUE, turn, finRow, finColumn);
                break;
            case Promotion.NO_PROMOTION:
                break;
        }
        if(turn == Color.WHITE){
            whitePieces.remove(grid[inRow][inColumn]);
            whitePieces.add(grid[finRow][finColumn]);
        }
        else{
            blackPieces.remove(grid[inRow][inColumn]);
            blackPieces.add(grid[finRow][finColumn]);    
        }
        grid[inRow][inColumn] = null;
    }

    private void castleLongLogic(Color turn){
        if(turn == Color.WHITE)
            whiteCastled = true;
        else
            blackCastled = true;
        int inRow = (turn == Color.WHITE) ? 7 : 0;
        King k = (King) grid[inRow][4];
        k.setAlreadyMoved();
        Rook r = (Rook) grid[inRow][0];
        r.setAlreadyMoved();
        grid[inRow][2] = grid[inRow][4];
        grid[inRow][3] = grid[inRow][0];
        grid[inRow][4] = null;
        grid[inRow][0] = null;
        grid[inRow][2].setColumn(2);
        grid[inRow][3].setColumn(3);
    }

    private void castleShortLogic(Color turn){
        if(turn == Color.WHITE)
            whiteCastled = true;
        else
            blackCastled = true;
        int inRow = (turn == Color.WHITE) ? 7 : 0;
        King k = (King) grid[inRow][4];
            k.setAlreadyMoved();
            Rook r = (Rook) grid[inRow][7];
            r.setAlreadyMoved();
            grid[inRow][6] = grid[inRow][4];
            grid[inRow][5] = grid[inRow][7];
            grid[inRow][4] = null;
            grid[inRow][7] = null;
            grid[inRow][6].setColumn(6);
            grid[inRow][5].setColumn(5);
    }

    private void basicMove(int inRow, int inColumn, int finRow, int finColumn){
        grid[finRow][finColumn] = grid[inRow][inColumn];
        grid[inRow][inColumn] = null;
        grid[finRow][finColumn].setRow(finRow);
        grid[finRow][finColumn].setColumn(finColumn);
    }

    private void removePiece(Color turn, int row, int column){
        if(grid[row][column] != null){
            if(turn == Color.WHITE)
                blackPieces.remove(grid[row][column]);
            else
                whitePieces.remove(grid[row][column]);
            grid[row][column] = null;
        }
    }

    private void alreadyMovedLogic(int inRow, int inColumn){
        if(grid[inRow][inColumn] instanceof Rook){
            Rook r = (Rook) grid[inRow][inColumn];
            r.setAlreadyMoved();
        }
        else if(grid[inRow][inColumn] instanceof King){
            King k = (King) grid[inRow][inColumn];
            k.setAlreadyMoved();
        }
    }

    private void enPassantRefresh(Color turn){
        for(Piece piece : getCurrentPieces(turn)){
            if(piece instanceof Pawn){
                Pawn pawn = (Pawn) piece;
                pawn.setEnPassantAble(false);
            }
        }
    }

    private void refreshCovers(){
        for(int i = 0; i < whiteCover.length; i++){
            for(int j = 0; j < whiteCover[i].length; j++){
                whiteCover[i][j] = false;
            }
        }
        for(int i = 0; i < blackCover.length; i++){
            for(int j = 0; j < blackCover[i].length; j++){
                blackCover[i][j] = false;
            }
        }
        for(Piece piece: whitePieces)
            piece.cover(grid, whiteCover);
        for(Piece piece: blackPieces)
            piece.cover(grid, blackCover);
    }

    private void updateCheckLogic(Color turn){
        int countChecks = 0;
        Piece pChecking = null;
        inCheck = false;
        doubleCheck = false;
        for(Piece piece : getCurrentPieces(turn)){
            if(piece.isChecking(grid)){
                countChecks++;
                pChecking = piece;
            }
        }
        if(countChecks == 1){
            inCheck = true;
            pieceChecking = pChecking;
        }
        else if(countChecks == 2)
            doubleCheck = true;
    }

}
