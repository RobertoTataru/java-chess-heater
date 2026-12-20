package pieces;

import java.util.List;

import chessboard.Move;
import chessboard.ChessBoard.Color;

public abstract class Piece{

    protected static final int DIM = 8;
    protected Color color;
    protected int row;
    protected int column;
    protected int value;
    protected Move[] possibleMoves;
    protected boolean pinnedUL;
    protected boolean pinnedU;
    protected boolean pinnedUR;
    protected boolean pinnedR;

    protected enum Pin{UL, U, UR, R}

    public Piece(int value, Color color, int row, int column){
        this.value = value;
        this.color = color;
        this.row = row;
        this.column = column;
        this.pinnedUL = false;
        this.pinnedU = false;
        this.pinnedUR = false;
        this.pinnedR = false;
    }

    public int getValue(){
        return value;
    }

    public Color getColor(){
        return color;
    }

    public int getRow(){
        return row;
    }

    public int getColumn(){
        return column;
    }

    public void setRow(int row){
        this.row = row;
    }

    public void setColumn(int column){
        this.column = column;
    }

    public void setPin(Pin pinType){
        switch(pinType){
            case UL -> pinnedUL = true;
            case U -> pinnedU = true;
            case UR -> pinnedUR = true;
            case R -> pinnedR = true;
        }
    }

    public void resetPins(){
        pinnedUL = false;
        pinnedU = false;
        pinnedUR = false;
        pinnedR = false;
    }

    public boolean[][] squaresForCheck(int enemyKingRow, int enemyKingColumn){
        boolean[][] squaresForCheck = new boolean[DIM][DIM];
        squaresForCheck[row][column] = true;
        return squaresForCheck;
    }

    protected void addLineMoves(Piece[][] grid, List<Move> movesList, int rowIncrement, int columnIncrement){
        for(int i = row + rowIncrement, j = column + columnIncrement; i >= 0 && i < 8 && j >= 0 && j < 8; i += rowIncrement, j += columnIncrement){
            if(grid[i][j] != null){
                if(grid[i][j].color != color)
                    movesList.add(new Move(row, column, i, j));
                break;
            }
            movesList.add(new Move(row, column, i, j));
        }
    }

    protected boolean checkLine(Piece[][] grid, int rowIncrement, int columnIncrement){
        for(int i = row + rowIncrement, j = column + columnIncrement; i >= 0 && i < 8 && j >= 0 && j < 8; i += rowIncrement, j += columnIncrement){
            if(grid[i][j] != null){
                if(grid[i][j] instanceof King && grid[i][j].color != color)
                    return true;
            break;
            }
        }
        return false;
    }

    protected void coverLine(Piece[][] grid, boolean[][] bGrid, int rowIncrement, int columnIncrement){
        for(int i = row + rowIncrement, j = column + columnIncrement; i >= 0 && i < 8 && j >= 0 && j < 8; i += rowIncrement, j += columnIncrement){
            if(grid[i][j] == null)
                bGrid[i][j] = true;
            else{
                bGrid[i][j] = true;
                if(!(grid[i][j] instanceof King && grid[i][j].getColor() != color))
                    return;
            }
        }
    }

    protected boolean[][] squaresForCheckLine(int enemyKingRow, int enemyKingColumn){
        boolean[][] squaresForCheck = new boolean[DIM][DIM];
        int rowAdder = (enemyKingRow == row) ? 0 : ((enemyKingRow > row) ? 1 : -1);
        int columnAdder = (enemyKingColumn == column) ? 0 : ((enemyKingColumn > column) ? 1 : -1);
        int rowCheck = row;
        int colCheck = column;
        while(rowCheck != enemyKingRow || colCheck != enemyKingColumn){
            squaresForCheck[rowCheck][colCheck] = true;
            rowCheck += rowAdder;
            colCheck += columnAdder;
        }
        return squaresForCheck;
    }

    protected boolean pinsLine(Piece[][] grid, int rowIncrement, int columnIncrement, Pin pin){
        Piece enemyPiece = null;
        boolean isEnemyPiece = false;
        for(int i = row + rowIncrement, j = column + columnIncrement; i >= 0 && i < 8 && j >= 0 && j < 8; i += rowIncrement, j += columnIncrement){
            if(grid[i][j] instanceof Piece && grid[i][j].color == color)
                return false;
            else if(grid[i][j] instanceof King && grid[i][j].color != color){
                if(isEnemyPiece)
                    enemyPiece.setPin(pin);
                return true;
            }
            else if(grid[i][j] instanceof Piece && grid[i][j].color != color){
                if(isEnemyPiece)
                    return false;
                else{
                    isEnemyPiece = true;
                    enemyPiece = grid[i][j];
                }
            }
        }
        return false;
    }

    protected void copyPins(Piece piece){
        pinnedUL = piece.pinnedUL;
        pinnedU = piece.pinnedU;
        pinnedUR = piece.pinnedUR;
        pinnedR = piece.pinnedR;
    }

    
    public abstract char getSymbol();

    public abstract List<Move> getMoves(Piece[][] grid);

    public abstract void cover(Piece[][] grid, boolean[][] bGrid);
    
    public abstract boolean isChecking(Piece[][] grid);

    public abstract void pins(Piece[][] grid);

    public abstract Piece clone();

}
