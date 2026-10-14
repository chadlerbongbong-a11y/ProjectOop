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
        // Ô ĐẤT NÂU
        squares[1] = new PropertySquare(1, "Tuyên Quang", 60, 2, 50);
        // Ô CHANCE
        squares[2] = new ChanceSquare(2, "Cơ hội");
        // Ô ĐẤT NÂU
        squares[3] = new PropertySquare(3, "Lạng Sơn", 60, 4, 50);
        // Ô THUẾ
        squares[4] = new TaxSquare(4, "Thuế Thu nhập", 200);
        // Ô TÀU HỎA
        squares[5] = new RailroadSquare(5, "Ga Lào Cai", 200);
        // Ô ĐẤT XANH DA TRỜI
        squares[6] = new PropertySquare(6, "Thái Nguyên", 100, 6, 50);
        // Ô CHANCE
        squares[7] = new ChanceSquare(7, "Cơ hội");
        // Ô ĐẤT XANH DA TRỜI
        squares[8] = new PropertySquare(8, "Bắc Ninh", 100, 6, 50);
        // Ô ĐẤT XANH DA TRỜI
        squares[9] = new PropertySquare(9, "Phú Thọ", 120, 8, 50);
        // Ô THĂM TÙ
        squares[10] = new JailSquare(10, "Nhà Tù", false);
        // Ô ĐẤT HỒNG
        squares[11] = new PropertySquare(11, "Hải Phòng", 140, 10, 100);
        // Ô ĐIỆN 
        squares[12] = new UtilitySquare(12, "Điện lực EVN", 150);
        // Ô ĐẤT HỒNG
        squares[13] = new PropertySquare(13, "Hưng Yên", 140, 10, 100);
        // Ô ĐẤT HỒNG
        squares[14] = new PropertySquare(14, "Ninh Bình", 160, 12, 100);
        // Ô TÀU HỎA
        squares[15] = new RailroadSquare(15, "Ga Nam Định", 200);
        // Ô ĐẤT CAM
        squares[16] = new PropertySquare(16, "Thanh Hóa", 180, 14, 100);
        // Ô CHANCE
        squares[17] = new ChanceSquare(17, "Cơ hội");
        // Ô ĐẤT CAM
        squares[18] = new PropertySquare(18, "Nghệ An", 180, 14, 100);
        // Ô ĐẤT CAM
        squares[19] = new PropertySquare(19, "Hà Tĩnh", 200, 16, 100);
        // Ô BÃI ĐỖ XE
        squares[20] = new FreeParkingSquare(20, "Bãi đỗ xe");
        // Ô ĐẤT ĐỎ
        squares[21] = new PropertySquare(21, "Huế", 220, 18, 150);
        // Ô CHANCE
        squares[22] = new ChanceSquare(22, "Cơ hội");
        // Ô ĐẤT ĐỎ
        squares[23] = new PropertySquare(23, "Đà Nẵng", 220, 18, 150);
        // Ô ĐẤT ĐỎ
        squares[24] = new PropertySquare(24, "Nha Trang", 240, 20, 150);
        // Ô TÀU HỎA
        squares[25] = new RailroadSquare(25, "Ga Quy Nhơn", 200);
        // Ô ĐẤT VÀNG
        squares[26] = new PropertySquare(26, "Đà Lạt", 260, 22, 150);
        // Ô ĐẤT VÀNG
        squares[27] = new PropertySquare(27, "Lâm Đồng", 260, 22, 150);
        // Ô NƯỚC
        squares[28] = new UtilitySquare(28, "Nước sạch Sài Gòn", 150);
        // Ô ĐẤT VÀNG
        squares[29] = new PropertySquare(29, "Gia Lai", 280, 24, 150);
        // Ô VÀO TÙ
        squares[30] = new JailSquare(30, "Vào tù", true);
        // Ô ĐẤT XANH LÁ
        squares[31] = new PropertySquare(31, "Bình Dương", 300, 26, 200);
        // Ô ĐẤT XANH LÁ
        squares[32] = new PropertySquare(32, "Cần Thơ", 300, 26, 200);
        // Ô CHANCE
        squares[33] = new ChanceSquare(33, "Cơ hội");
        // Ô ĐẤT XANH LÁ
        squares[34] = new PropertySquare(34, "Vũng Tàu", 320, 28, 200);
        // Ô TÀU HỎA
        squares[35] = new RailroadSquare(35, "Ga Sài Gòn", 200);
        // Ô CHANCE
        squares[36] = new ChanceSquare(36, "Cơ hội");
        // Ô ĐẤT XANH DƯƠNG
        squares[37] = new PropertySquare(37, "TP.Hồ Chí Minh", 350, 35, 200);
        // Ô THUẾ
        squares[38] = new TaxSquare(38, "Thuế cao cấp", 100);
        // Ô ĐẤT XANH DƯƠNG
        squares[39] = new PropertySquare(39, "Hà Nội", 400, 50, 200);





    }

}