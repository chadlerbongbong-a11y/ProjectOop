# Cờ Tỷ Phú (Monopoly Game)

![Java](https://img.shields.io/badge/Language-Java%2017%2B-blue)
![Architecture](https://img.shields.io/badge/Architecture-OOP%20%7C%20MVC-success)
![UI](https://img.shields.io/badge/UI-Java%20Swing-orange)
![Status](https://img.shields.io/badge/Status-Completed%20%26%20Playable-brightgreen)

Đồ án môn học **Lập trình Hướng đối tượng (OOP)**: Xây dựng hệ thống trò chơi **Cờ Tỷ Phú (Monopoly)** theo luật chuẩn quốc tế kết hợp bản đồ địa danh các tỉnh thành Việt Nam.

Dự án áp dụng mô hình kiến trúc phân lớp hướng đối tượng (**Layered Architecture / MVC**), phân tách triệt để giữa **Tầng dữ liệu & nghiệp vụ lõi (Domain Model)** với **Tầng giao diện người dùng (Presentation / View)**. Hệ thống hỗ trợ song song hai phương thức trải nghiệm: **Giao diện đồ họa trực quan Java Swing** và **Giao diện dòng lệnh Console**.

---

## Kiến trúc Hệ thống (System Architecture)

Dự án được thiết kế chặt chẽ theo mô hình **MVC (Model - View - Controller)**, phân định rõ ràng trách nhiệm của từng tầng mã nguồn:

```text
📦 ProjectOop
┣ 📂 Model (Domain Logic)                     # Nghiệp vụ lõi, hoàn toàn độc lập với giao diện
┃ ┣ 📂 board                                  # Quản lý bàn cờ 40 ô địa danh Việt Nam & bộ bài
┃ ┃ ┗ 📜 Board.java
┃ ┣ 📂 square                                 # Hệ thống 40 ô cờ đa hình (Polymorphism)
┃ ┃ ┣ 📜 Square.java                          # Lớp trừu tượng cơ sở (Abstract Class)
┃ ┃ ┣ 📜 AssetSquare.java                     # Lớp cha cho tài sản (mua, thế chấp, tính tiền thuê)
┃ ┃ ┣ 📜 PropertySquare.java                  # Ô đất màu: 8 nhóm màu, xây nhà 1-4, khách sạn, bán nhà
┃ ┃ ┣ 📜 RailroadSquare.java                  # 4 ô nhà ga (tiền thuê lũy tiến x1, x2, x4, x8)
┃ ┃ ┣ 📜 UtilitySquare.java                   # 2 ô tiện ích (tiền thuê tính theo số điểm xúc xắc)
┃ ┃ ┣ 📜 ColorGroup.java                      # Enum 8 nhóm màu đất & số ô mỗi nhóm
┃ ┃ ┣ 📜 TaxSquare.java                       # Ô Thuế Thu nhập ($200) & Thuế Cao cấp ($100)
┃ ┃ ┣ 📜 JailSquare.java                      # Ô Thăm tù (10) & Vào tù (30)
┃ ┃ ┣ 📜 CardSquare.java                      # Ô sự kiện Cơ Hội / Khí Vận
┃ ┃ ┣ 📜 ChanceSquare.java                    # Kế thừa CardSquare (tương thích ngược)
┃ ┃ ┣ 📜 GoSquare.java                        # Ô xuất phát GO
┃ ┃ ┗ 📜 FreeParkingSquare.java               # Ô bãi đỗ xe miễn phí
┃ ┣ 📂 player                                 # Quản lý thông tin & trạng thái người chơi
┃ ┃ ┗ 📜 Player.java                          # Tiền mặt, vị trí, danh sách tài sản, thẻ ra tù, số lượt tù
┃ ┣ 📂 dice                                   # Bộ sinh số ngẫu nhiên & quy tắc gieo xúc xắc
┃ ┃ ┗ 📜 Dice.java                            # Tung 2 xúc xắc, nhận diện đổ đôi & phạt tù vì chạy quá tốc độ
┃ ┣ 📂 card                                   # Hệ thống 32 thẻ bài áp dụng Strategy / Command Pattern
┃ ┃ ┣ 📜 Card.java                            # Lớp trừu tượng thẻ bài
┃ ┃ ┣ 📜 ActionCard.java                      # Thẻ bài thực thi hiệu ứng động
┃ ┃ ┣ 📜 CardDeck.java                        # Xáo bài, rút bài, hoàn trả về đáy & Factory 32 lá bài
┃ ┃ ┣ 📜 CardEffect.java                      # Functional Interface (Strategy Pattern)
┃ ┃ ┗ 📜 CardType.java                        # Enum CHANCE (Cơ Hội) / COMMUNITY_CHEST (Khí Vận)
┃ ┗ 📂 trade                                  # Hệ thống giao dịch thương lượng 2 chiều (Atomic Swap)
┃   ┣ 📜 TradeOffer.java                      # Đóng gói đề nghị giao dịch (tiền, đất, thẻ ra tù)
┃   ┣ 📜 TradeValidator.java                  # Kiểm tra tính hợp lệ theo luật Monopoly
┃   ┣ 📜 TradeValidationResult.java           # Kết quả xác thực kèm thông báo lỗi
┃   ┗ 📜 TradeExecutor.java                   # Thực thi hoán đổi quyền sở hữu nguyên tử
┣ 📂 Controller                               # Điều phối vòng lặp và điều khiển trò chơi
┃ ┣ 📜 GameController.java                    # State Machine điều phối vòng lặp game, menu tương tác,
┃ ┃                                           # cưỡng chế thế chấp cứu nợ và giải quyết phá sản
┃ ┗ 📂 ui                                     # Các Controller bổ trợ cho tầng giao diện
┃   ┣ 📜 UIController.java                    # Cầu nối điều phối giữa Model và Swing View
┃   ┗ 📜 SetupController.java                 # Xử lý sự kiện màn hình cấu hình trận đấu
┣ 📂 View (Presentation)                      # Giao diện đồ họa trực quan Java Swing
┃ ┣ 📂 ui
┃ ┃ ┣ 📜 GameUI.java                          # Cửa sổ chính (JFrame Entry Point)
┃ ┃ ┣ 📜 BoardView.java                       # Vẽ bàn cờ 40 ô, token người chơi & nhà/khách sạn
┃ ┃ ┣ 📜 MainStagePanel.java                  # Panel trung tâm ghép nối các lớp hiển thị
┃ ┃ ┣ 📜 HudOverlayView.java                  # Bảng điều khiển HUD, lịch sử sự kiện & thanh trạng thái
┃ ┃ ┣ 📜 DiceOverlayView.java                 # Hoạt họa đổ xúc xắc trực quan
┃ ┃ ┣ 📜 SetupSceneView.java                  # Màn hình cài đặt đầu game (chọn 2-6 người chơi, token, tiền)
┃ ┃ ┣ 📜 OutcomePresenter.java                # Hiển thị thông báo kết quả, phá sản & vinh danh người thắng
┃ ┃ ┣ 📜 AssetLoader.java                     # Quản lý nạp và bộ nhớ đệm (cache) tài nguyên hình ảnh
┃ ┃ ┣ 📜 UIViewState.java                     # Lưu trữ trạng thái hiển thị của giao diện
┃ ┃ ┣ 📜 Hotspot.java & UIRenderer.java       # Vùng tương tác chuột & các hàm vẽ đồ họa
┃ ┃ ┗ 📂 modals                               # Hệ thống hộp thoại tương tác chuyên biệt:
┃ ┃   ┣ 📜 BuyPropertyModalView.java          # Hộp thoại hỏi mua đất/tài sản
┃ ┃   ┣ 📜 EventModalView.java                # Hộp thoại hiển thị sự kiện rút thẻ, nộp phạt, vào tù
┃ ┃   ┣ 📜 ManageAssetsModalView.java         # Hộp thoại quản lý xây nhà, bán nhà, thế chấp, chuộc tài sản
┃ ┃   ┣ 📜 TradeModalView.java                # Hộp thoại đàm phán giao dịch song phương
┃ ┃   ┗ 📜 ViewAllAssetsModalView.java        # Hộp thoại tổng quan bảng tài sản tất cả người chơi
┃ ┗ 📂 assets                                 # Tài nguyên hình ảnh (nền bàn cờ, thẻ bài, xúc xắc, token)
┣ 📂 docs                                     # Tài liệu đặc tả kỹ thuật & phân tích thiết kế
┃ ┣ 📜 GameController.md
┃ ┣ 📜 Kiến trúc hệ thống (Architecture).md
┃ ┣ 📜 Quy ước chung về Card.md
┃ ┣ 📜 Quy ước chung về Square.md
┃ ┣ 📜 Quy ước chung về giao dịch (trade).md
┃ ┣ 📜 Quy ước chung về phá sản (bankruptcy).md
┃ ┣ 📜 Quy ước về UI.md
┃ ┣ 📜 RULES.md
┃ ┗ 📜 Tiến độ công việc.md
┣ 📜 run_game.bat                             # Script biên dịch và khởi chạy bản đồ họa Swing
┗ 📜 README.md                                # Tài liệu tổng quan dự án
```

---

## Các Tính năng Cốt lõi đã Hoàn thành

Dự án đã hiện thực hóa trọn vẹn bộ quy tắc trò chơi Cờ Tỷ Phú:

### 1. Bản đồ 40 ô địa danh Việt Nam & Phân cấp Ô cờ Đa hình
- **22 Ô đất (PropertySquare):** Chia thành 8 nhóm màu (`ColorGroup`). Khi người chơi sở hữu trọn bộ màu, tiền thuê đất gốc tự động nhân đôi và mở khóa tính năng nâng cấp công trình.
- **Quy tắc xây nhà đều tay (Even Building Rule):** Hỗ trợ xây dựng từ 1 đến 4 nhà và cấp 5 là Khách sạn; bắt buộc nâng cấp đều nhau giữa các ô trong cùng nhóm màu.
- **Bán nhà thu hồi vốn (`sellHouse()`):** Cho phép người chơi chủ động bán nhà lại cho Ngân hàng để nhận lại **50% chi phí xây dựng** (tuân thủ nguyên tắc bán đều tay) nhằm huy động vốn khi cần thiết.
- **4 Ô nhà ga (RailroadSquare):** Tiền thuê tăng lũy tiến theo số ga người chơi đang nắm giữ ($25 \rightarrow \$50 \rightarrow \$100 \rightarrow \$200$).
- **2 Ô tiện ích (UtilitySquare):** Tiền thuê được tính theo bội số của số điểm xúc xắc vừa đổ ($4\times$ nếu sở hữu 1 tiện ích, $10\times$ nếu sở hữu cả 2 tiện ích).
- **2 Ô thuế (TaxSquare):** Thuế Thu nhập ($200) và Thuế Cao cấp ($100).
- **Các ô chức năng đặc biệt:** Ô Khởi hành GO (nhận $200 khi đi qua hoặc dừng lại), Ô Bãi đỗ xe miễn phí (dừng chân an toàn), Ô Thăm tù và Ô Vào tù.

### 2. Hệ thống Thẻ bài Tuần hoàn (32 Lá bài)
- Gồm **16 thẻ Cơ Hội (Chance)** và **16 thẻ Khí Vận (Community Chest)**. Sau khi một lá bài được rút và kích hoạt hiệu ứng, thẻ sẽ tự động được hoàn trả về đáy bộ bài.
- **Đa dạng nhóm hiệu ứng nghiệp vụ:**
  - *Di chuyển vị trí:* Tiến tới ô GO, vào thẳng nhà tù, lùi 3 ô, đi tới nhà ga hoặc tiện ích gần nhất.
  - *Tài chính cá nhân:* Nhận tiền thưởng thành tích, nộp phạt viện phí, đóng học phí.
  - *Tương tác đa người chơi:* Thu/chi tiền mừng sinh nhật, thù lao bầu làm chủ tịch Hội đồng quản trị từ tất cả đối thủ.
  - *Bảo trì tài sản:* Đánh thuế sửa chữa công trình tính theo tổng số nhà và khách sạn hiện sở hữu.
  - *Thẻ Ra tù miễn phí:* Người chơi được giữ lại lá bài để sử dụng khi vào tù hoặc đưa vào gói trao đổi giao dịch.

### 3. Quy tắc Đổ Xúc xắc & Cơ chế Tù đày
- **Đổ 2 xúc xắc:** Khi đổ được 2 mặt số giống nhau (đổ đôi), người chơi được quyền đi tiếp một lượt nữa.
- **Phạt tù vì chạy quá tốc độ (Speeding Rule):** Nếu một người chơi đổ đôi liên tiếp 3 lần trong cùng một lượt, hệ thống sẽ tự động áp giải người đó vào tù và hủy bỏ phần di chuyển còn lại.
- **Thoát tù:** Người chơi bị giam có 3 phương án để ra tù:
  1. Nộp $50 tiền bảo lãnh trước khi gieo xúc xắc.
  2. Sử dụng thẻ "Ra tù miễn phí" đang sở hữu.
  3. Gieo xúc xắc tìm kiếm mặt đôi (tối đa trong 3 lượt; nếu sau 3 lượt vẫn không đổ được đôi, bắt buộc phải trả $50 để được tự do).
- Người chơi đang ở trong tù vẫn có quyền thu tiền thuê đất và tham gia đàm phán giao dịch.

### 4. Hệ thống Giao dịch Tự do giữa Người chơi (Trade System)
- Đóng gói riêng biệt trong package `trade`, vận hành theo cơ chế **giao dịch nguyên tử (Atomic Swap)**:
  - Cho phép đàm phán hoán đổi hai chiều giữa hai người chơi bất kỳ: **Tiền mặt**, **Bất động sản**, và **Thẻ ra tù**.
  - **Kiểm soát tính hợp lệ (TradeValidator):** Tự động chặn các giao dịch gian lận (thiếu tiền mặt, không sở hữu tài sản) và **cấm sang nhượng đất khi trong nhóm màu vẫn còn công trình nhà chưa dỡ bỏ**.
  - Hỗ trợ sang nhượng bất động sản đang trong trạng thái thế chấp theo chuẩn luật Monopoly quốc tế.

### 5. Thế chấp Tài sản & Xử lý Phá sản (Bankruptcy)
- **Thế chấp chủ động & Chuộc lại:** Thế chấp nhận ngay 50% giá trị ô đất từ Ngân hàng; chuộc lại nộp đủ 110% (50% tiền thế chấp + 10% phí lãi suất). Ô đất đang thế chấp không được phép thu tiền thuê.
- **Thế chấp cưỡng chế cứu nguy:** Khi người chơi rơi vào tình trạng âm tiền (do nợ tiền thuê, nộp thuế hoặc rút trúng thẻ phạt), hệ thống tự động kiểm tra tổng giá trị thực có và hỗ trợ cưỡng chế bán nhà, thế chấp tài sản để thanh toán nợ.
- **Giải quyết phá sản:** Khi người chơi không còn khả năng huy động vốn:
  - *Nợ người chơi khác:* Toàn bộ tiền mặt và tài sản hiện có được chuyển giao trọn gói cho chủ nợ.
  - *Nợ Ngân hàng:* Toàn bộ tài sản bị tịch thu, gỡ bỏ trạng thái thế chấp và chuyển trả về trạng thái vô chủ của Ngân hàng.
  - Người chơi bị tuyên bố phá sản và rời khỏi ván đấu. Trò chơi kết thúc khi xác định được người chơi duy nhất còn trụ lại.

---

## Ứng dụng Nguyên lý OOP & Thiết kế Hệ thống

1. **Encapsulation (Tính đóng gói):** Dữ liệu tài chính, trạng thái giam giữ và quyền sở hữu tài sản được bảo vệ bằng phạm vi truy cập nghiêm ngặt (`private/protected`), chỉ tương tác qua các phương thức nghiệp vụ hợp lệ.
2. **Inheritance (Tính kế thừa):** Phân cấp kế thừa rõ ràng trong hệ thống ô cờ (`Square` $\rightarrow$ `AssetSquare` $\rightarrow$ `PropertySquare`, `RailroadSquare`, `UtilitySquare`) và hệ thống thẻ bài (`Card` $\rightarrow$ `ActionCard`).
3. **Polymorphism (Tính đa hình):**
   - Phương thức trừu tượng `applyEffect(Player)` thực thi logic tương ứng với từng loại ô khi người chơi đặt chân tới.
   - Phương thức `getRent(Player, int)` tính toán động mức phí thuê dựa trên đặc thù của từng loại hình bất động sản.
4. **Abstraction (Tính trừu tượng):** Áp dụng Functional Interface `CardEffect` (kết hợp biểu thức Lambda) cho phép định nghĩa các lá bài hành động độc lập, dễ dàng mở rộng mà không cần sửa đổi mã nguồn khung.
5. **Separation of Concerns & MVC:** Phân định ranh giới tách bạch giữa Domain Model và Presentation. Tầng logic hoàn toàn không phụ thuộc vào thư viện Java Swing, giúp mã nguồn dễ bảo trì và kiểm thử.

---

## Hướng dẫn Biên dịch & Khởi chạy

**Yêu cầu môi trường:** Đã cài đặt **JDK 17** trở lên. Mở Terminal / Command Prompt / PowerShell tại thư mục gốc của dự án (`ProjectOop`).

### 1. Khởi chạy Giao diện Đồ họa trực quan Java Swing (GUI)
- **Cách 1 (Nhanh trên Windows):** Chạy trực tiếp file script:
  ```bat
  run_game.bat
  ```
- **Cách 2 (Biên dịch và chạy bằng dòng lệnh):**
  ```powershell
  # Biên dịch toàn bộ mã nguồn
  javac -encoding UTF-8 -d out board/*.java card/*.java dice/*.java player/*.java square/*.java trade/*.java GameController.java ui/*.java ui/modals/*.java

  # Khởi chạy giao diện Swing
  java -cp out ProjectOop.ui.GameUI
  ```

### 2. Khởi chạy Phiên bản Dòng lệnh (Console Mode)
Sau khi đã biên dịch ra thư mục `out/`:
```powershell
java -cp out ProjectOop.GameController
```

---

## Lộ trình Mở rộng (Future Enhancements)

- 🔲 **Người chơi Máy (AI / Bot):** Phát triển các thuật toán bot tự động với các mức độ chiến thuật đầu tư, mua bán và ra giá trao đổi khác nhau.
- 🔲 **Hiệu ứng Âm thanh & Nhạc nền (Audio System):** Bổ sung âm thanh xúc xắc lăn, tiếng đếm tiền, còi tàu, âm thanh khi vào tù và chiến thắng.
- 🔲 **Chế độ Chơi Mạng Lan (Network Multiplayer):** Tích hợp Socket TCP/IP để hỗ trợ nhiều người chơi trên các thiết bị khác nhau trong cùng mạng cục bộ.

*(Ghi chú: Tính năng Đấu giá tài sản (Auction) đã được loại bỏ khỏi lộ trình theo quyết định tinh giản vòng lặp trò chơi của nhóm).*

---

## Danh mục Tài liệu Kỹ thuật Tham khảo

Để tra cứu chi tiết hơn về các đặc tả thiết kế và quy ước nghiệp vụ của dự án, vui lòng tham khảo các tài liệu sau:

- [Kiến trúc hệ thống (Architecture).md](Ki%E1%BA%BFn%20tr%C3%BAc%20h%E1%BB%87%20th%E1%BB%91ng%20(Architecture).md) — Sơ đồ kiến trúc tổng thể, mô hình lớp UML và quy trình tương tác Sequence.
- [docs/RULES.md](RULES.md) — Bộ luật trò chơi Cờ Tỷ Phú và thông số chi tiết của 40 ô cờ.
- [docs/GameController.md](GameController.md) — Đặc tả máy trạng thái (State Machine) và luồng điều khiển vòng lặp Console.
- [docs/Quy ước chung về phá sản (bankruptcy).md](Quy%20%C6%B0%E1%BB%9Bc%20chung%20v%E1%BB%81%20ph%C3%A1%20s%E1%BA%A3n%20(bankruptcy).md) — Quy ước cứu nợ bằng thế chấp cưỡng chế và trình tự xử lý phá sản.
- [docs/Quy ước chung về giao dịch (trade).md](Quy%20%C6%B0%E1%BB%9Bc%20chung%20v%E1%BB%81%20giao%20d%E1%BB%8Bch%20(trade).md) — Đặc tả kiểm tra tính hợp lệ và hoán đổi nguyên tử trong giao dịch.
- [docs/Quy ước về UI.md](Quy%20%C6%B0%E1%BB%9Bc%20v%E1%BB%81%20UI.md) — Đặc tả bố cục, tương tác người dùng và hệ thống hộp thoại đồ họa Swing.
