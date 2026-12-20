package pieces;

import java.util.ArrayList;
import java.util.List;

import chessboard.*;
import chessboard.ChessBoard.Color;;

public class King extends Piece{
    
    private boolean alreadyMoved;
    private ChessBoard chessBoard;

    public King(int value, Color color, int row, int column, boolean alreadyMoved, ChessBoard chessBoard){
        super(value, color, row, column);
        this.alreadyMoved = alreadyMoved;
        this.chessBoard = chessBoard;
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

    public void setChessBoard(ChessBoard chessBoard){
        this.chessBoard = chessBoard;
    }

    @Override
    public char getSymbol(){
        return 'K';
    }

    @Override
    public List<Move> getMoves(Piece[][] grid){
        List<Move> movesList = new ArrayList<>();
        boolean[][] bGrid = chessBoard.getBGrid(color);
        if(row >= 1){
            if(!bGrid[row - 1][column] && (grid[row - 1][column] == null || grid[row - 1][column].color != color))
                movesList.add(new Move(row, column, row - 1, column));
            if(column >= 1 && !bGrid[row - 1][column - 1] && (grid[row - 1][column - 1] == null || grid[row - 1][column - 1].color != color))
                movesList.add(new Move(row, column, row - 1, column - 1));
            if(column <= 6 && !bGrid[row - 1][column + 1] && (grid[row - 1][column + 1] == null || grid[row - 1][column + 1].color != color))
                movesList.add(new Move(row, column, row - 1, column + 1));
        }
        if(row <= 6){
            if(!bGrid[row + 1][column] && (grid[row + 1][column] == null || grid[row + 1][column].color != color))
                movesList.add(new Move(row, column, row + 1, column));
            if(column >= 1 && !bGrid[row + 1][column - 1] && (grid[row + 1][column - 1] == null || grid[row + 1][column - 1].color != color))
                movesList.add(new Move(row, column, row + 1, column - 1));
            if(column <= 6 && !bGrid[row + 1][column + 1] && (grid[row + 1][column + 1] == null || grid[row + 1][column + 1].color != color))
                movesList.add(new Move(row, column, row + 1, column + 1));
        }
        if(column >= 1 && !bGrid[row][column - 1] && (grid[row][column - 1] == null || grid[row][column - 1].color != color))
            movesList.add(new Move(row, column, row, column - 1));
        if(column <= 6 && !bGrid[row][column + 1] && (grid[row][column + 1] == null || grid[row][column + 1].color != color))
            movesList.add(new Move(row, column, row, column + 1));
        
        if(!alreadyMoved){
            if(grid[row][7] instanceof Rook){
                Rook r = (Rook) grid[row][7];
                if(!r.getAlreadyMoved() && r.getColor() == color && grid[row][5] == null && grid[row][6] == null && !bGrid[row][4] && !bGrid[row][5] && !bGrid[row][6])
                    movesList.add(new Move(row, column, row, 6, false, false, true, false));
            }
            if(grid[row][0] instanceof Rook){
                Rook r = (Rook) grid[row][0];
                if(!r.getAlreadyMoved() && r.getColor() == color && grid[row][3] == null && grid[row][2] == null && grid[row][1] == null && !bGrid[row][4] && !bGrid[row][3] && !bGrid[row][2])
                    movesList.add(new Move(row, column, row, 2, false, false, false, true));
            }
        }
        return movesList;
    }

    @Override
    public boolean isChecking(Piece[][] grid){
        return false;
    }

    @Override 
    public void cover(Piece[][] grid, boolean[][] bGrid){
        if(row >= 1){
            bGrid[row - 1][column] = true;
            if(column >= 1)
                bGrid[row - 1][column - 1] = true;
            if(column <= 6)
                bGrid[row - 1][column + 1] = true;
        }
        if(row <= 6){
            bGrid[row + 1][column] = true;
            if(column >= 1)
                bGrid[row + 1][column - 1] = true;
            if(column <= 6)
                bGrid[row + 1][column + 1] = true;
        }
        if(column >= 1)
            bGrid[row][column - 1] = true;
        if(column <= 6)
            bGrid[row][column + 1] = true;
    }

    @Override
    public boolean[][] squaresForCheck(int enemyKingRow, int enemyKingColumn){
        boolean[][] squaresForCheck = new boolean[DIM][DIM];
        return squaresForCheck;
    }

    @Override
    public void pins(Piece[][] grid){ 
    }

    @Override 
    public Piece clone(){
        Piece clone = new King(ChessBoard.KING_VALUE, color, row, column, alreadyMoved, null);
        clone.copyPins(this);
        return clone;
    }

}
