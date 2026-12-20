package pieces;

import java.util.ArrayList;
import java.util.List;

import chessboard.Move;
import chessboard.ChessBoard;
import chessboard.ChessBoard.Color;

public class Knight extends Piece{

    public Knight(int value, Color color, int row, int column){
        super(value, color, row, column);
    }

    @Override
    public char getSymbol(){
        return 'N';
    }

    @Override
    public List<Move> getMoves(Piece[][] grid){
        List<Move> movesList = new ArrayList<>();
        if(pinnedR || pinnedU || pinnedUL || pinnedUR)
            return movesList;
        if(row >= 2){
            if(column >= 1 && (grid[row - 2][column - 1] == null || grid[row - 2][column - 1].color != color))
                    movesList.add(new Move(row, column, row - 2, column - 1));
            if(column <= 6 && (grid[row - 2][column + 1] == null || grid[row - 2][column + 1].color != color))
                movesList.add(new Move(row, column, row - 2, column + 1));
        }
        if(row <= 5){
            if(column >= 1 && (grid[row + 2][column - 1] == null || grid[row + 2][column - 1].color != color))
                movesList.add(new Move(row, column, row + 2, column - 1));
            if(column <= 6 && (grid[row + 2][column + 1] == null || grid[row + 2][column + 1].color != color))
                movesList.add(new Move(row, column, row + 2, column + 1));
        }
        if(column >= 2){
            if(row >= 1 && (grid[row - 1][column - 2] == null || grid[row - 1][column - 2].color != color))
                movesList.add(new Move(row, column, row - 1, column - 2));
            if(row <= 6 && (grid[row + 1][column - 2] == null || grid[row + 1][column - 2].color != color))
                movesList.add(new Move(row, column, row + 1, column - 2));
        }
        if(column <= 5){
            if(row >= 1 && (grid[row - 1][column + 2] == null || grid[row - 1][column + 2].color != color))
                movesList.add(new Move(row, column, row - 1, column + 2));
            if(row <= 6 && (grid[row + 1][column + 2] == null || grid[row + 1][column + 2].color != color))
                movesList.add(new Move(row, column, row + 1, column + 2));
        }
        return movesList;
    }

    @Override 
    public boolean isChecking(Piece[][] grid){
        if(row >= 2){
            if(column >= 1 && grid[row - 2][column - 1] instanceof King && grid[row - 2][column - 1].color != color)
                return true;
            if(column <= 6 && grid[row - 2][column + 1] instanceof King && grid[row - 2][column + 1].color != color)
                return true;
        }
        if(row <= 5){
            if(column >= 1 && grid[row + 2][column - 1] instanceof King && grid[row + 2][column - 1].color != color)
                return true;
            if(column <= 6 && grid[row + 2][column + 1] instanceof King && grid[row + 2][column + 1].color != color)
                return true;
        }
        if(column >= 2){
            if(row >= 1 && grid[row - 1][column - 2] instanceof King && grid[row - 1][column - 2].color != color)
                return true;
            if(row <= 6 && grid[row + 1][column - 2] instanceof King && grid[row + 1][column - 2].color != color)
                return true;
        }
        if(column <= 5){
            if(row >= 1 && grid[row - 1][column + 2] instanceof King && grid[row - 1][column + 2].color != color)
                return true;
            if(row <= 6 && grid[row + 1][column + 2] instanceof King && grid[row + 1][column + 2].color != color)
                return true;
        }
        return false;
    }

    @Override 
    public void cover(Piece[][] grid, boolean[][] bGrid){
        if(row >= 2){
            if(column >= 1)
                bGrid[row - 2][column - 1] = true;
            if(column <= 6)
                bGrid[row - 2][column + 1] = true;
        }
        if(row <= 5){
            if(column >= 1)
                bGrid[row + 2][column - 1] = true;
            if(column <= 6)
                bGrid[row + 2][column + 1] = true;
        }
        if(column >= 2){
            if(row >= 1)
                bGrid[row - 1][column - 2] = true;
            if(row <= 6)
                bGrid[row + 1][column - 2] = true;
        }
        if(column <= 5){
            if(row >= 1)
                bGrid[row - 1][column + 2] = true;
            if(row <= 6)
                bGrid[row + 1][column + 2] = true;
        }
    }

    @Override
    public void pins(Piece[][] grid){ 
    }

    @Override 
    public Piece clone(){
        Piece clone = new Knight(ChessBoard.KNIGHT_VALUE, color, row, column);
        clone.copyPins(this);
        return clone;
    }

}
