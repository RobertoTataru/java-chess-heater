package pieces;

import java.util.ArrayList;
import java.util.List;

import chessboard.Move;
import chessboard.ChessBoard;
import chessboard.ChessBoard.Color;;

public class Bishop extends Piece{

    public Bishop(int value, Color color, int row, int column){   
        super(value, color, row, column);
    }

    @Override
    public char getSymbol(){
        return 'B';
    }

    @Override
    public List<Move> getMoves(Piece[][] grid){
        List<Move> movesList = new ArrayList<>();
        if(pinnedR || pinnedU)
            return movesList;
        if(!pinnedUL){
            addLineMoves(grid, movesList, -1, 1);
            addLineMoves(grid, movesList, 1, -1);
        }
        if(!pinnedUR){
            addLineMoves(grid, movesList, 1, 1);
            addLineMoves(grid, movesList, -1, -1);
        }        
        return movesList;
    }

    @Override 
    public boolean isChecking(Piece[][] grid){
        return (checkLine(grid, 1, 1)) || checkLine(grid, 1, -1) || checkLine(grid, -1, 1) || checkLine(grid, -1, -1);
    }

    @Override 
    public void cover(Piece[][] grid, boolean[][] bGrid){
        coverLine(grid, bGrid, 1, 1);
        coverLine(grid, bGrid, 1, -1);
        coverLine(grid, bGrid, -1, 1);
        coverLine(grid, bGrid, -1, -1);
    }

    @Override
    public boolean[][] squaresForCheck(int enemyKingRow, int enemyKingColumn){
        return squaresForCheckLine(enemyKingRow, enemyKingColumn);
    }

    @Override 
    public void pins(Piece[][] grid){
        if(pinsLine(grid, 1, 1, Pin.UL)) return;
        if(pinsLine(grid, -1, -1, Pin.UL)) return;
        if(pinsLine(grid, 1, -1, Pin.UR)) return;
        if(pinsLine(grid, -1, 1, Pin.UR)) return;
    }

    @Override 
    public Piece clone(){
        Piece clone = new Bishop(ChessBoard.BISHOP_VALUE, color, row, column);
        clone.copyPins(this);
        return clone;
    }

}
