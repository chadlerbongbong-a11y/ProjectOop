# Cờ Tỷ Phú (Monopoly Game)

**Cờ Tỷ Phú** là trò chơi mô phỏng board game Monopoly theo luật chuẩn quốc tế kết hợp bản đồ 40 ô địa danh các tỉnh thành Việt Nam, được phát triển bằng **Java** với giao diện đồ họa **Java Swing** (hỗ trợ kèm chế độ dòng lệnh Console).

## Yêu cầu hệ thống

Để biên dịch và chạy game, máy tính của bạn cần đáp ứng các yêu cầu sau:

- **Java Development Kit (JDK) 17 hoặc mới hơn**
- **Hệ điều hành:** Windows, macOS hoặc Linux (có môi trường giao diện đồ họa Desktop để chạy bản Java Swing)

## Hướng dẫn chạy game

Mở Terminal / Command Prompt / PowerShell tại thư mục gốc của dự án (`ProjectOop`).

### 1. Chạy nhanh trên Windows (Giao diện đồ họa)

Chạy trực tiếp file script đi kèm:

```bat
run_game.bat
```

### 2. Biên dịch và chạy thủ công (Windows / macOS / Linux)

**Bước 1: Tạo thư mục `out` (nếu chưa có) và biên dịch mã nguồn**

Trên Windows (PowerShell / CMD):
```powershell
if (!(Test-Path out)) { mkdir out }
javac -encoding UTF-8 -d out board/*.java card/*.java dice/*.java player/*.java square/*.java trade/*.java GameController.java ui/*.java ui/modals/*.java
```

Trên macOS / Linux:
```bash
mkdir -p out
javac -encoding UTF-8 -d out board/*.java card/*.java dice/*.java player/*.java square/*.java trade/*.java GameController.java ui/*.java ui/modals/*.java
```

**Bước 2: Khởi chạy game**

- **Giao diện đồ họa (Java Swing):**
  ```bash
  java -cp out ProjectOop.ui.GameUI
  ```
- **Chế độ dòng lệnh (Console):**
  ```bash
  java -cp out ProjectOop.GameController
  ```

---

> Tài liệu chi tiết về kiến trúc, tiến độ và đặc tả kỹ thuật xem tại [docs/Tiến độ công việc.md](docs/Ti%E1%BA%BFn%20%C4%91%E1%BB%99%20c%C3%B4ng%20vi%E1%BB%87c.md).
