package ProjectOop.board;

import ProjectOop.square.*;

public class Board {
    // Tao mang square
    private Square[] squares;
    public Board() {
        squares = new Square[40];
        initializeBoard();
    }
    // Ham khoi tao cac o
    private void initializeBoard() {
        // Ô GO
        squares[0] = new GoSquare(0,"GO");
         
    }

}