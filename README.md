hệ thống GameController : Trung tâm điều phối. Quản lý vòng lặp lượt đi, danh sách người chơi, và xử lý điều kiện thắng thua.
Player : Lưu trữ trạng thái cá nhân: name (Tên), balance (Số dư tiền), position (Vị trí), propertiesOwned (Danh sách đất sở hữu), và trạng thái inJail (Có đang ở tù không)
Board : Quản lý bản đồ game. Chứa một mảng gồm 40 đối tượng Square.Square (Lớp Trừu tượng)Đại diện chung cho một ô trên bàn cờ, có phương thức trừu tượng onLand(Player p) (Hành động xảy ra khi người chơi bước vào)
Dice : Đối tượng sinh số ngẫu nhiên từ 1-6 và kiểm tra trường hợp đổ được xúc xắc đôi (Double).
