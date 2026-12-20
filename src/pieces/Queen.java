package pieces;

import java.util.ArrayList;
import java.util.List;

import chessboard.Move;
import chessboard.ChessBoard;
import chessboard.ChessBoard.Color;;

public class Queen extends Piece{

    public Queen(int value, Color color, int row, int column){
        super(value, color, row, column);
    }

    @Override
    public char getSymbol(){
        return 'Q';
    }

    @Override
    public List<Move> getMoves(Piece[][] grid){
        List<Move> movesList = new ArrayList<>();
        if(!pinnedUL && !pinnedU && !pinnedR){
            addLineMoves(grid, movesList, -1, 1);
            addLineMoves(grid, movesList, 1, -1);
        }
        if(!pinnedUR && !pinnedU && !pinnedR){
            addLineMoves(grid, movesList, 1, 1);
            addLineMoves(grid, movesList, -1, -1);
        }
        if(!pinnedUR && !pinnedUL && !pinnedU){
            addLineMoves(grid, movesList, 0, 1);
            addLineMoves(grid, movesList, 0, -1);
        }
        if(!pinnedUR && !pinnedUL && !pinnedR){
            addLineMoves(grid, movesList, 1, 0);
            addLineMoves(grid, movesList, -1, 0);
        }    
        return movesList;
    }

    @Override 
    public boolean isChecking(Piece[][] grid){
        return (checkLine(grid, 1, 1)) || checkLine(grid, 1, -1) || checkLine(grid, -1, 1) || checkLine(grid, -1, -1) ||
               (checkLine(grid, 1, 0)) || checkLine(grid, -1, 0) || checkLine(grid, 0, 1) || checkLine(grid, 0, -1);
    }

    @Override 
    public void cover(Piece[][] grid, boolean[][] bGrid){
        coverLine(grid, bGrid, 1, 1);
        coverLine(grid, bGrid, 1, -1);
        coverLine(grid, bGrid, -1, 1);
        coverLine(grid, bGrid, -1, -1);
        coverLine(grid, bGrid, 1, 0);
        coverLine(grid, bGrid, -1, 0);
        coverLine(grid, bGrid, 0, 1);
        coverLine(grid, bGrid, 0, -1);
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
        if(pinsLine(grid, 1, 0, Pin.U)) return;
        if(pinsLine(grid, -1, 0, Pin.U)) return;
        if(pinsLine(grid, 0, 1, Pin.R)) return;
        if(pinsLine(grid, 0, -1, Pin.R)) return;
    }

    @Override 
    public Piece clone(){
        Piece clone = new Queen(ChessBoard.QUEEN_VALUE, color, row, column);
        clone.copyPins(this);
        return clone;
    }

}
