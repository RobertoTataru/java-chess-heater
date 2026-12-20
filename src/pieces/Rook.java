package pieces;

import java.util.ArrayList;
import java.util.List;

import chessboard.Move;
import chessboard.ChessBoard;
import chessboard.ChessBoard.Color;

public class Rook extends Piece{

    private boolean alreadyMoved;
    
    public Rook(int value, Color color, int row, int column, boolean alreadyMoved){
        super(value, color, row, column);
        this.alreadyMoved = alreadyMoved;
    }

    public boolean getAlreadyMoved(){
        return alreadyMoved;
    }

    public void setAlreadyMoved(){
        alreadyMoved = true;
    }
    
    public void setAlreadyMoved(boolean alreadyMoved){
        this.alreadyMoved = alreadyMoved;
    }

    @Override
    public char getSymbol(){
        return 'R';
    }

    @Override
    public List<Move> getMoves(Piece[][] grid){
        List<Move> movesList = new ArrayList<>();
        if(pinnedUL || pinnedUR)
            return movesList;
        if(!pinnedU){
            addLineMoves(grid, movesList, 0, 1);
            addLineMoves(grid, movesList, 0, -1);
        }
        if(!pinnedR){
            addLineMoves(grid, movesList, 1, 0);
            addLineMoves(grid, movesList, -1, 0);
        }        
        return movesList;
    }

    @Override 
    public boolean isChecking(Piece[][] grid){
        return (checkLine(grid, 1, 0)) || checkLine(grid, -1, 0) || checkLine(grid, 0, 1) || checkLine(grid, 0, -1);
    }

    @Override 
    public void cover(Piece[][] grid, boolean[][] bGrid){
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
        if(pinsLine(grid, 1, 0, Pin.U)) return;
        if(pinsLine(grid, -1, 0, Pin.U)) return;
        if(pinsLine(grid, 0, 1, Pin.R)) return;
        if(pinsLine(grid, 0, -1, Pin.R)) return;
    }

    @Override 
    public Piece clone(){
        Piece clone = new Rook(ChessBoard.ROOK_VALUE, color, row, column, alreadyMoved);
        clone.copyPins(this);
        return clone;
    }

}
