package chessboard;

public class Move{
    private int inRow;
    private int inColumn;
    private int finRow;
    private int finColumn;
    private Promotion promotion = Promotion.NO_PROMOTION;
    private boolean enPassant = false;
    private boolean enPassantAble = false;
    private boolean castleShort = false;
    private boolean castleLong = false;

    public enum Promotion{NO_PROMOTION, KNIGHT, BISHOP, ROOK, QUEEN}

    public Move(int inRow, int inColumn, int finRow, int finColumn, Promotion promotion, boolean enPassant, boolean enPassantAble, boolean castleShort, boolean castleLong){
        this.inRow = inRow;
        this.inColumn = inColumn;
        this.finRow = finRow;
        this.finColumn = finColumn;
        this.promotion = promotion;
        this.enPassant = enPassant;
        this.enPassantAble = enPassantAble;
        this.castleShort = castleShort;
        this.castleLong = castleLong;
    }

    public Move(int inRow, int inColumn, int finRow, int finColumn, boolean enPassant, boolean enPassantAble, boolean castleShort, boolean castleLong){
        this.inRow = inRow;
        this.inColumn = inColumn;
        this.finRow = finRow;
        this.finColumn = finColumn;
        this.enPassant = enPassant;
        this.enPassantAble = enPassantAble;
        this.castleShort = castleShort;
        this.castleLong = castleLong;
    }

    public Move(int inRow, int inColumn, int finRow, int finColumn, Promotion promotion){
        this.inRow = inRow;
        this.inColumn = inColumn;
        this.finRow = finRow;
        this.finColumn = finColumn;
        this.promotion = promotion;
    }

    public Move(int inRow, int inColumn, int finRow, int finColumn){
        this.inRow = inRow;
        this.inColumn = inColumn;
        this.finRow = finRow;
        this.finColumn = finColumn;
    }

    public int getInRow(){
        return inRow;
    }

    public int getInColumn(){
        return inColumn;
    }

    public int getFinRow(){
        return finRow;
    }

    public int getFinColumn(){
        return finColumn;
    }

    public Promotion getPromotion(){
        return promotion;
    }

    public boolean getEnpassant(){
        return enPassant;
    }

    public boolean getEnPassantAble(){
        return enPassantAble;
    }

    public boolean getCastleShort(){
        return castleShort;
    }

    public boolean getCastleLong(){
        return castleLong;
    }

    public boolean sameMove(Move other){
        if(other == null){
            return false;
        }
        return this.inRow == other.inRow
            && this.inColumn == other.inColumn
            && this.finRow == other.finRow
            && this.finColumn == other.finColumn
            && this.promotion == other.promotion
            && this.castleShort == other.castleShort
            && this.castleLong == other.castleLong;
    }

    @Override
    public String toString(){
        if(getCastleShort()){
            return "O-O";
        }
        else if(getCastleLong()){
            return "O-O-O";
        }
        String promotionString = null;
        switch(promotion){
            case NO_PROMOTION -> promotionString = "";
            case QUEEN -> promotionString = " = Q";
            case ROOK -> promotionString = " = R";
            case BISHOP -> promotionString = " = B";
            case KNIGHT -> promotionString = " = N";
        }
        return getCoordinate(inRow, inColumn) + " to " + getCoordinate(finRow, finColumn) + promotionString;
    }

    private String getCoordinate(int row, int column){
        StringBuilder sb = new StringBuilder();
        sb.append((char) ('a' + column));
        sb.append(8 - row);
        return sb.toString();
    }
}