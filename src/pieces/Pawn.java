package pieces;

import java.util.ArrayList;
import java.util.List;

import chessboard.ChessBoard.Color;
import chessboard.Move;
import chessboard.Move.Promotion;
import chessboard.ChessBoard;

public class Pawn extends Piece{

    private boolean enPassantAble = false;

    public Pawn(int value, Color color, int row, int column, boolean enPassantAble){
        super(value, color, row, column);
        this.enPassantAble = enPassantAble; 
    }

    public boolean getEnPassantAble(){
        return enPassantAble;
    }

    public void setEnPassantAble(boolean b){
        enPassantAble = b;
    }

    @Override
    public char getSymbol(){
        return 'P';
    }

    @Override
    public List<Move> getMoves(Piece[][] grid){
        List<Move> movesList = new ArrayList<>();
        if(!pinnedR){
            if(!pinnedUL && !pinnedUR)
                addSingleAndDoubleMove(movesList, grid);
            if(!pinnedU){
                addEnPassant(movesList, grid);
                addCapture(movesList, grid);
            }
            addPromotions(movesList, grid);
        }
        return movesList;
    }

    @Override 
    public boolean isChecking(Piece[][] grid){
        if(color == Color.WHITE){
            if(column >= 1 && grid[row - 1][column - 1] instanceof King && grid[row - 1][column - 1].color == Color.BLACK)
                return true;
            if(column <= 6 && grid[row - 1][column + 1] instanceof King && grid[row - 1][column + 1].color == Color.BLACK)
                return true;
        }
        else{
            if(column >= 1 && grid[row + 1][column - 1] instanceof King && grid[row + 1][column - 1].color == Color.WHITE)
                return true;
            if(column <= 6 && grid[row + 1][column + 1] instanceof King && grid[row + 1][column + 1].color == Color.WHITE)
                return true;
        }
        return false;
    }

    @Override 
    public void cover(Piece[][] grid, boolean[][] bGrid){
        if(color == Color.WHITE){
            if(column >= 1)
                bGrid[row - 1][column - 1] = true;
            if(column <= 6)
                bGrid[row - 1][column + 1] = true;
        }
        else{
            if(column >= 1)
                bGrid[row + 1][column - 1] = true;
            if(column <= 6)
                bGrid[row + 1][column + 1] = true;
        }
    }

    @Override
    public void pins(Piece[][] grid){ 
    }

    private void promotions(List<Move> movesList, int inRow, int inColumn, int finRow, int finColumn){
        movesList.add(new Move(inRow, inColumn, finRow, finColumn, Promotion.QUEEN));
        movesList.add(new Move(inRow, inColumn, finRow, finColumn, Promotion.ROOK));
        movesList.add(new Move(inRow, inColumn, finRow, finColumn, Promotion.KNIGHT));
        movesList.add(new Move(inRow, inColumn, finRow, finColumn, Promotion.BISHOP));
    }

    private void addPromotions(List<Move> movesList, Piece[][] grid){
        if(color == Color.WHITE && row == 1){
            if(grid[row - 1][column] == null && !pinnedUL && !pinnedUR){
                promotions(movesList, row, column, row - 1, column);
            }
            if(!pinnedU){
                if(!pinnedUL && column <= 6){
                    if(grid[row - 1][column + 1] != null && grid[row - 1][column + 1].color != color)
                        promotions(movesList, row, column, row - 1, column + 1);
                    }
                if(!pinnedUR && column >= 1){
                    if(grid[row - 1][column - 1] != null && grid[row - 1][column - 1].color != color){
                        promotions(movesList, row, column, row - 1, column - 1);
                    }
                }
            }
        }
        else if(color == Color.BLACK && row == 6){
            if(grid[row + 1][column] == null && !pinnedUL && !pinnedUR){
                promotions(movesList, row, column, row + 1, column);
            }
            if(!pinnedU){
                if(!pinnedUR && column <= 6){
                    if(grid[row + 1][column + 1] != null && grid[row + 1][column + 1].color != color)
                        promotions(movesList, row, column, row + 1, column + 1);
                    }
                if(!pinnedUL && column >= 1){
                    if(grid[row + 1][column - 1] != null && grid[row + 1][column - 1].color != color){
                        promotions(movesList, row, column, row + 1, column - 1);
                    }
                }
            }
        }
    }
    
    private void addEnPassant(List<Move> movesList, Piece[][] grid){
        if(color == Color.WHITE && row == 3){
            if(column >= 1 && !pinnedUR && grid[row][column - 1] instanceof Pawn && grid[row][column - 1].color != color){
                Pawn p = (Pawn) grid[row][column - 1];
                if(p.enPassantAble)
                    movesList.add(new Move(row, column, row - 1, column - 1, true, false, false, false));
            }
            if(column <= 6 && !pinnedUL && grid[row][column + 1] instanceof Pawn && grid[row][column + 1].color != color){
                Pawn p = (Pawn) grid[row][column + 1];
                if(p.enPassantAble)
                    movesList.add(new Move(row, column, row - 1, column + 1, true, false, false, false));
            }
        }
        else if(color == Color.BLACK && row == 4){
            if(column >= 1 && !pinnedUL && grid[row][column - 1] instanceof Pawn && grid[row][column - 1].color != color){
                Pawn p = (Pawn) grid[row][column - 1];
                if(p.enPassantAble)
                    movesList.add(new Move(row, column, row + 1, column - 1, true, false, false, false));
            }
            if(column <= 6 && !pinnedUR && grid[row][column + 1] instanceof Pawn && grid[row][column + 1].color != color){
                Pawn p = (Pawn) grid[row][column + 1];
                if(p.enPassantAble)
                    movesList.add(new Move(row, column, row + 1, column + 1, true, false, false, false));
            }
        }
    
    }

    private void addSingleAndDoubleMove(List<Move> movesList, Piece[][] grid){
        if(color == Color.WHITE){
            if(grid[row - 1][column] == null){
                if(row == 6 && grid[row - 2][column] == null)
                    movesList.add(new Move(row, column, row - 2, column, false, true, false, false));
                if(row != 1)
                    movesList.add(new Move(row, column, row - 1, column));
            }
        }
        else{
            if(grid[row + 1][column] == null){
                if(row == 1 && grid[row + 2][column] == null)
                    movesList.add(new Move(row, column, row + 2, column, false, true, false, false));
                if(row != 6)
                    movesList.add(new Move(row, column, row + 1, column));
            }
        }

    }
    
    private void addCapture(List<Move> movesList, Piece[][] grid){
        if(color == Color.WHITE && row != 1){
            if(column >= 1 && !pinnedUR && grid[row - 1][column - 1] != null && grid[row - 1][column - 1].color != color)
                movesList.add(new Move(row, column, row - 1, column - 1));
            if(column <= 6 && !pinnedUL && grid[row - 1][column + 1] != null && grid[row - 1][column + 1].color != color)
                movesList.add(new Move(row, column, row - 1, column + 1));
        }
        else if(color == Color.BLACK && row != 6){
            if(column >= 1 && !pinnedUL && grid[row + 1][column - 1] != null && grid[row + 1][column - 1].color != color)
                movesList.add(new Move(row, column, row + 1, column - 1));
            if(column <= 6 && !pinnedUR && grid[row + 1][column + 1] != null && grid[row + 1][column + 1].color != color)
                movesList.add(new Move(row, column, row + 1, column + 1));    
        }
    }

    @Override 
    public Piece clone(){
        Piece clone = new Pawn(ChessBoard.PAWN_VALUE, color, row, column, enPassantAble);
        clone.copyPins(this);
        return clone;
    }

}