package game;

import java.util.Map;

import chessboard.ChessBoard;
import chessboard.Move;
import chessboard.ChessBoard.Color;

public class Game{
    
    private Color turn;

    public void startGame(){
        ChessBoard C = new ChessBoard();
        C.configuration();
        Map<String, Move> moves;
        C.startingPosition();
        turn = Color.WHITE;
        while(true){
            C.printChessBoard();
            moves = C.getMoves(turn);
            if(C.gameEnded(moves.values(), turn))
                break;
            printTurnMessage(turn);
            C.move(C.chooseMove(moves, turn), turn);
            changeTurn();
        }
        C.printOutcome();
    }

    private void changeTurn(){
        turn = (turn == Color.WHITE) ? Color.BLACK : Color.WHITE;
    }

    private void printMoves(Map<String, Move> moves){
        IO.println("\n\nPossible moves:\n");
        for(String move : moves.keySet())
            IO.println(move);
        IO.println();
    }

    private void printTurnMessage(Color turn){
        IO.print((turn == Color.WHITE) ? "\n\nWhite to play." : "\n\nBlack to play.");
    }

}