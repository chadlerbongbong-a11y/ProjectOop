# Quy Ước Thiết Kế GameController

> Tài liệu này là **bản đặc tả kỹ thuật** cho class `GameController.java` — trung tâm điều phối toàn bộ trò chơi Cờ Tỷ Phú.
> Mọi thay đổi về luật chơi hoặc flow điều phối cần được cập nhật tại đây trước khi sửa code.

---

## 0. Nguyên Tắc Chung

- `GameController` là **lớp duy nhất** được phép chứa I/O (Scanner, System.out) ở giai đoạn Console.
- Tất cả các class khác (`Player`, `Board`, `Square`, `Card`…) **tuyệt đối không** chứa Scanner hay UI.
- `GameController` **không** tự tính tiền thuê, không tự đổ xúc xắc — nó chỉ **điều phối**: gọi đúng hàm, đúng thứ tự, trên đúng đối tượng.
- `setBankrupt(true)` **chỉ được gọi duy nhất** từ `GameController.declareBankruptcy()`. Các class khác chỉ được đọc `isBankrupt()`.

---

## 1. Cấu Trúc Fields (Thuộc Tính)

```java
public class GameController {
    // --- Thực thể cốt lõi ---
    private Board board;              // Bàn cờ 40 ô (đã khởi tạo đầy đủ trong Board())
    private Dice dice;                // Bộ xúc xắc 2 viên
    private List<Player> players;     // Danh sách TOÀN BỘ người chơi ban đầu
    private List<Player> activePlayers; // Danh sách người chơi CHƯA bị loại (dùng trong game loop)

    // --- Trạng thái lượt ---
    private int currentPlayerIndex;   // Chỉ số người đang đến lượt trong activePlayers
    private boolean gameOver;         // Cờ kết thúc game

    // --- Hằng số ---
    public static final int STARTING_BALANCE = 1500; // Tiền khởi điểm mỗi người chơi
    public static final int MAX_PLAYERS = 6;
    public static final int MIN_PLAYERS = 2;
}
```

---

## 2. Khởi Tạo Game (Bước 2.0 — Setup)

### 2.1. Constructor & Setup

```java
public GameController(List<String> playerNames, boolean randomizeTurnOrder) {
    this.board = new Board();       // Board tự khởi tạo 40 ô + xáo 2 bộ bài
    this.dice  = new Dice();
    this.players = new ArrayList<>();
    this.activePlayers = new ArrayList<>();

    for (String name : playerNames) {
        Player p = new Player(name, STARTING_BALANCE); // Sử dụng đúng hằng số STARTING_BALANCE
        players.add(p);
        activePlayers.add(p);
    }

    if (randomizeTurnOrder && activePlayers.size() > 1) {
        Collections.shuffle(activePlayers); // Bốc thăm ngẫu nhiên thứ tự lượt đi
    }

    this.currentPlayerIndex = 0;
    this.gameOver = false;
}

public GameController(List<String> playerNames) {
    this(playerNames, false);
}
```

> [!NOTE]
> - `STARTING_BALANCE` được truyền từ `GameController` sang `Player` (Single Source of Truth).
> - Người làm UI sau này chỉ cần thu thập `List<String> playerNames` từ màn hình Lobby và gọi `new GameController(playerNames, true)`.
> - `setupGameFromConsole()` cung cấp sẵn menu Console cho phép chọn chơi nhanh hoặc nhập tên & bốc thăm thứ tự.

---

## 3. Vòng Lặp Chính (Game Loop — Bước 2.1)

Vòng lặp chính là **vòng `while` chạy cho đến khi chỉ còn 1 người**:

```
GAME LOOP
  └─► while (activePlayers.size() > 1)
        ├─► Lấy người hiện tại: currentPlayer = activePlayers.get(currentPlayerIndex)
        ├─► playTurn(currentPlayer)
        ├─► checkWinCondition()
        └─► nextPlayer()   ← chỉ gọi nếu chưa game over
```

### Pseudocode:

```java
public void startGame() {
    while (!gameOver) {
        Player current = activePlayers.get(currentPlayerIndex);
        playTurn(current);
        checkWinCondition();
        if (!gameOver) nextPlayer();
    }
    announceWinner();
}

private void nextPlayer() {
    currentPlayerIndex = (currentPlayerIndex + 1) % activePlayers.size();
}
```

---

## 4. Luồng Một Lượt Chơi (`playTurn` — Bước 2.1 chi tiết)

### Sơ đồ tổng quan:

```
playTurn(currentPlayer)
  │
  ├─[Người đang ở tù?]──YES──► handleJailTurn(player)
  │                              └─► (xem §4.2)
  │
  └─[Không ở tù]──► handleNormalTurn(player)
                      └─► (xem §4.1)
```

---

### 4.1. Lượt Đi Bình Thường (`handleNormalTurn`)

```
handleNormalTurn(player)
  │
  ├─► dice.roll()
  ├─► player.handleDiceRoll(dice)
  │     ├─[Speeding — đổ đôi lần 3]──► sendToJail() → KẾT THÚC lượt
  │     └─[Bình thường]──────────────► tiếp tục
  │
  ├─► board.movePlayer(player, dice.getTotal())   ← di chuyển + kiểm tra GO
  ├─► Square sq = board.getSquare(player.getPosition())
  ├─► applySquareEffect(player, sq)              ← xem §5
  │
  └─[Đổ đôi & chưa vào tù?]──YES──► lặp lại handleNormalTurn (đổ tiếp)
                              NO ──► kết thúc lượt
```

> [!IMPORTANT]
> `board.movePlayer(player, steps)` đã xử lý cả việc gọi `player.passGo()` (+$200) khi vượt qua ô 0. `GameController` không cần tự cộng tiền GO.

---

### 4.2. Lượt Đi Khi Ở Tù (`handleJailTurn`)

```
handleJailTurn(player)
  │
  ├─► Hiển thị menu tùy chọn thoát tù:
  │     1) Nộp bảo lãnh $50  → JailSquare.payBail(player)
  │     2) Dùng thẻ ra tù    → JailSquare.useTicketToFree(player)
  │     3) Thử đổ đôi (mặc định nếu không chọn 1 hoặc 2)
  │
  ├─[Chọn 1 — payBail]──────► Thoát tù → handleNormalTurn (đổ bình thường)
  │
  ├─[Chọn 2 — useTicket]────► Thoát tù → handleNormalTurn (đổ bình thường)
  │
  └─[Chọn 3 — Thử đổ đôi]
       ├─► dice.roll()
       ├─► player.turnsInJail++
       ├─[Đổ đôi?]──YES──► player.releaseFromJail() → di chuyển (KHÔNG đổ thêm lượt)
       │
       └─[Không đôi]
             ├─[turnsInJail >= 3]──► Bắt buộc trả $50 → thoát tù → di chuyển theo điểm vừa đổ
             └─[turnsInJail < 3]───► Ở lại tù, kết thúc lượt
```

> [!WARNING]
> Khi thoát tù bằng cách **đổ được đôi** (lựa chọn 3), người chơi di chuyển theo điểm xúc xắc đó nhưng **KHÔNG được đổ thêm lượt nữa** (đây là ngoại lệ so với luật đôi thông thường).

> [!NOTE]
> Khi thoát tù bằng cách **nộp tiền hoặc dùng thẻ** (lựa chọn 1 & 2), người chơi sau đó đổ xúc xắc và di chuyển bình thường — nếu ra đôi thì được đổ thêm lượt như bình thường.

---

## 5. Xử Lý Hiệu Ứng Ô (`applySquareEffect` — Bước 2.2)

Đây là bước `GameController` phân loại ô và điều phối tương tác:

```java
private void applySquareEffect(Player player, Square sq) {
    sq.applyEffect(player);   // Gọi hiệu ứng bắt buộc (đa hình)

    // Sau khi applyEffect, kiểm tra các tương tác tự chọn:
    if (sq instanceof AssetSquare asset) {
        if (asset.getOwner() == null) {
            // Ô vô chủ → hỏi có muốn mua không
            handleUnownedAsset(player, asset);
        } else if (asset.getOwner() == player) {
            // Ô của chính mình → không có gì xảy ra tự động
        } else {
            // Ô của người khác → applyEffect() đã tính tiền thuê
            // → kiểm tra phá sản ngay sau
            checkBankruptcy(player, 0 /* đã deduct trong applyEffect */, asset.getOwner());
        }
    }
    // TaxSquare, CardSquare, GoToJail, FreePark → applyEffect() tự xử lý hoàn toàn
    // Sau TaxSquare → cũng cần checkBankruptcy(player, 0, null)
}
```

> [!NOTE]
> `applyEffect()` trên `AssetSquare` đã tự trừ tiền người chơi và cộng cho chủ. `GameController` chỉ cần gọi `checkBankruptcy` **sau** đó để xử lý trường hợp không đủ tiền.

---

### 5.1. Tương Tác Mua Tài Sản (`handleUnownedAsset` — Bước 2.2)

```
handleUnownedAsset(player, assetSquare)
  │
  ├─[player đủ tiền mua?]
  │   ├─YES──► Hỏi: "Mua [tên ô] với giá $X? (y/n)"
  │   │          ├─[y]──► assetSquare.buyAsset(player)   ← trừ tiền + gán owner + thêm vào ownedAssets
  │   │          └─[n]──► (bỏ qua — tương lai: mở đấu giá)
  │   └─NO───► Thông báo không đủ tiền, bỏ qua
  │
  └─► (Tương lai — Phase 3: Tổ chức đấu giá nếu người chơi từ chối mua)
```

---

### 5.2. Tương Tác Thẻ Bài (`CardSquare`)

`CardSquare.applyEffect(player, allPlayers, board)` đã xử lý nội bộ:
- Rút thẻ từ bộ bài (`deck.drawCard()`)
- Thực thi hiệu ứng (`card.applyEffect(player, allPlayers, board)`)
- Trả thẻ về cuối bộ nếu không phải thẻ giữ lại

`GameController` cần đảm bảo truyền đúng tham số `allPlayers` (dùng `activePlayers`) và `board`:

```java
// Trong applySquareEffect:
if (sq instanceof CardSquare cardSq) {
    cardSq.applyEffect(player, activePlayers, board);
    // Sau đó kiểm tra phá sản nếu thẻ có trừ tiền
}
```

---

### 5.3. Tương Tác Nâng Cấp Nhà (`handleUpgrade` — Bước 2.2)

Nâng cấp nhà là **hành động chủ động**, không phải bắt buộc khi dừng chân. `GameController` cho phép người chơi nâng cấp vào **đầu hoặc cuối lượt của họ** (trước khi đổ xúc xắc hoặc sau khi di chuyển).

```
handleUpgrade(player)
  │
  ├─► Liệt kê các PropertySquare đủ điều kiện nâng cấp
  │     Điều kiện: player.hasFullColorGroup(group) && prop.canUpgrade(player)
  │
  ├─► Hỏi người chơi chọn ô nào nâng cấp
  │
  └─► property.upgrade()   ← trừ houseCost, tăng houseLevel
```

> [!IMPORTANT]
> Luật "xây đều tay": Phải đảm bảo tất cả ô trong cùng ColorGroup có số nhà chênh nhau không quá 1. `PropertySquare.canUpgrade()` đã kiểm tra điều này — `GameController` chỉ cần gọi và hiển thị kết quả.

---

### 5.4. Tương Tác Thế Chấp / Chuộc Tài Sản

Người chơi có thể thế chấp bất kỳ lúc nào trong lượt của mình:

```java
// Thế chấp
if (asset.canMortgage(player)) {
    asset.mortgage();   // Tự động cộng getMortgageValue() vào balance của owner
}

// Chuộc lại
if (asset.canUnmortgage(player)) {
    asset.unmortgage(); // Tự động trừ getUnmortgageCost() = mortgage_value * 1.1
}
```

---

## 6. Cơ Chế Phá Sản (Bước 2.3)

> Toàn bộ logic phá sản xem chi tiết tại [`docs/Quy ước chung về phá sản (bankruptcy).md`](Quy%20ước%20chung%20về%20phá%20sản%20(bankruptcy).md).

### Tóm tắt flow trong `GameController`:

```
checkBankruptcy(debtor, amountStillOwed, creditor)
  │
  ├─[Còn đủ tiền mặt]──► deductMoney() → return false (không phá sản)
  │
  ├─[Có thể thế chấp thêm]──► forceMortgageToPayDebt(debtor, shortage)
  │                              └─► Tự động thế chấp các tài sản chưa thế chấp
  │                                  cho đến khi đủ tiền hoặc hết tài sản
  │
  ├─[Sau thế chấp đủ tiền]──► deductMoney() → return false
  │
  └─[Vẫn không đủ]──────────► declareBankruptcy(debtor, creditor)
                                  ├─[creditor == null]──► returnAssetsToBank(debtor)
                                  └─[creditor != null]──► transferAssets(debtor, creditor)
                                                           creditor.addMoney(debtor.balance)
                                  debtor.setBankrupt(true)
                                  activePlayers.remove(debtor)
                                  return true
```

### Checklist các hàm cần implement trong `GameController`:

- [ ] `int getNetWorth(Player p)` — tổng tài sản có thể huy động (thêm vào `Player` hoặc tính trong GC)
- [ ] `void forceMortgageToPayDebt(Player debtor, int shortage)` — tự động thế chấp để gom đủ tiền
- [ ] `void returnAssetsToBank(Player debtor)` — thu hồi tất cả tài sản về "ngân hàng" (reset owner = null)
- [ ] `void transferAssets(Player debtor, Player creditor)` — chuyển toàn bộ tài sản sang chủ nợ
- [ ] `boolean checkBankruptcy(Player debtor, int amountStillOwed, Player creditor)` — điều phối toàn bộ flow
- [ ] `void declareBankruptcy(Player debtor, Player creditor)` — tuyên bố phá sản, loại người chơi

---

## 7. Điều Kiện Thắng & Kết Thúc Game

```java
private void checkWinCondition() {
    if (activePlayers.size() == 1) {
        gameOver = true;
    }
}

private void announceWinner() {
    Player winner = activePlayers.get(0);
    System.out.println("🏆 " + winner.getName() + " đã chiến thắng!");
}
```

> [!NOTE]
> *Tương lai (nếu có giới hạn thời gian):* So sánh `netWorth` của tất cả người chơi còn lại để xác định người thắng khi hết giờ.

---

## 8. Luồng Thực Thi Đầy Đủ (Sequence Diagram)

```mermaid
sequenceDiagram
    autonumber
    actor User as "Người chơi (Console)"
    participant GC as GameController
    participant DC as Dice
    participant PL as Player
    participant BD as Board
    participant SQ as Square (đa hình)

    User->>GC: startGame()
    loop while activePlayers.size() > 1
        GC->>GC: playTurn(currentPlayer)
        alt Đang ở tù
            GC->>User: Hiển thị menu thoát tù
            User->>GC: Chọn 1 / 2 / 3
            GC->>PL: payBail() / useTicketToFree() / roll & check double
        end
        GC->>DC: dice.roll()
        DC-->>GC: die1, die2, total, isDouble
        GC->>PL: handleDiceRoll(dice)
        alt Speeding (đôi lần 3)
            PL->>PL: sendToJail()
            Note over PL: Kết thúc lượt ngay
        else Lượt bình thường
            GC->>BD: movePlayer(player, total)
            BD->>PL: move(steps) [+ passGo() nếu qua ô 0]
            BD-->>GC: currentSquare
            GC->>SQ: applyEffect(player [, allPlayers, board])
            alt AssetSquare — vô chủ
                GC->>User: "Mua X với giá $Y? (y/n)"
                User->>GC: y → asset.buyAsset(player)
            else AssetSquare — có chủ
                SQ->>PL: deductMoney(rent) + owner.addMoney(rent)
                GC->>GC: checkBankruptcy(player, 0, owner)
            else TaxSquare
                SQ->>PL: deductMoney(tax)
                GC->>GC: checkBankruptcy(player, 0, null)
            else CardSquare
                SQ->>SQ: deck.drawCard() → card.applyEffect(...)
            else GoToJail (ô 30)
                SQ->>PL: sendToJail()
            else GO / FreePark
                Note over SQ: Không có hiệu ứng thêm
            end
        end
        GC->>GC: checkWinCondition()
        GC->>GC: nextPlayer()
    end
    GC->>User: announceWinner()
```

---

## 9. Tổng Hợp Các Hàm Cần Viết trong `GameController`

| Hàm | Vai trò | Ưu tiên |
|:----|:--------|:-------:|
| `GameController(List<String> names)` | Constructor, khởi tạo Board, Dice, Players | ✅ Làm ngay |
| `startGame()` | Vòng lặp chính `while activePlayers > 1` | ✅ Làm ngay |
| `playTurn(Player)` | Điều phối 1 lượt (gọi normal / jail turn) | ✅ Làm ngay |
| `handleNormalTurn(Player)` | Đổ xúc xắc, di chuyển, gọi applySquareEffect | ✅ Làm ngay |
| `handleJailTurn(Player)` | Menu thoát tù, kiểm tra turnsInJail | ✅ Làm ngay |
| `applySquareEffect(Player, Square)` | Phân loại ô, điều phối tương tác | ✅ Làm ngay |
| `handleUnownedAsset(Player, AssetSquare)` | Hỏi mua, gọi buyAsset() | ✅ Làm ngay |
| `checkBankruptcy(Player, int, Player)` | Kiểm tra & xử lý phá sản | ✅ Làm ngay |
| `declareBankruptcy(Player, Player)` | Tuyên bố phá sản, loại người chơi | ✅ Làm ngay |
| `forceMortgageToPayDebt(Player, int)` | Tự động thế chấp để trả nợ | ✅ Làm ngay |
| `returnAssetsToBank(Player)` | Thu hồi tài sản về ngân hàng (reset owner) | ✅ Làm ngay |
| `transferAssets(Player debtor, Player creditor)` | Chuyển tài sản sang chủ nợ | ✅ Làm ngay |
| `checkWinCondition()` | Kiểm tra còn 1 người → kết thúc | ✅ Làm ngay |
| `announceWinner()` | In thông báo thắng | ✅ Làm ngay |
| `nextPlayer()` | Tăng currentPlayerIndex theo vòng tròn | ✅ Làm ngay |
| `handleActiveActionsMenu(Player)` | Menu hành động chủ động cuối lượt | ✅ Đã hoàn thành |
| `handleActiveUpgrade(Player)` | Liệt kê & nâng cấp nhà trên bất kỳ ô đất hợp lệ | ✅ Đã hoàn thành |
| `handleActiveMortgageMenu(Player)` | Menu chủ động thế chấp / chuộc lại đất | ✅ Đã hoàn thành |
| `handleMortgageAsset(Player)` | Chọn ô đất thế chấp vay tiền Ngân hàng | ✅ Đã hoàn thành |
| `handleUnmortgageAsset(Player)` | Chuộc lại ô đất (trả tiền thế chấp + 10% lãi) | ✅ Đã hoàn thành |
| `handleTradeMenu(Player)` | Menu thương lượng & giao dịch giữa 2 người chơi | 🔲 Giai đoạn 3 (Xem [Quy ước giao dịch](Quy%20ước%20chung%20về%20giao%20dịch%20(trade).md)) |

---

## 10. Mapping Với Bảng Tiến Độ

| Bước | Nội dung | Hàm chính trong GameController | Trạng thái |
|:-----|:---------|:-------------------------------|:----------:|
| **Bước 2.1** | Thiết kế Game Loop | `startGame()`, `playTurn()`, `handleNormalTurn()`, `handleJailTurn()`, `nextPlayer()` | ✅ 100% |
| **Bước 2.2** | Tương tác người chơi (Mua ô, Xây nhà, Nộp bảo lãnh, Menu chủ động) | `applySquareEffect()`, `handleUnownedAsset()`, `handleActiveActionsMenu()`, `handleActiveUpgrade()`, `handleActiveMortgageMenu()` | ✅ 100% |
| **Bước 2.3** | Cơ chế giải quyết Phá sản (`Bankruptcy`) | `resolveDebtShortage()`, `forceMortgageToPayDebt()`, `declareBankruptcy()`, `returnAssetsToBank()`, `transferAssets()` | ✅ 100% |

---

## 11. Trạng Thái Hiện Tại

| Thành phần | Trạng thái | Ghi chú |
|:-----------|:----------:|:--------|
| `Board.java` | ✅ Hoàn chỉnh | 40 ô đầy đủ, 2 bộ bài đã xáo |
| `Player.java` | ✅ Hoàn chỉnh | Đủ fields + hàm nghiệp vụ, thiếu `getNetWorth()` |
| `Dice.java` | ✅ Hoàn chỉnh | roll, isDouble, isSpeeding |
| `Square` / subclasses | ✅ Hoàn chỉnh | applyEffect đa hình, buyAsset, mortgage |
| `Card` / `CardDeck` | ✅ Hoàn chỉnh | 32 thẻ đủ, chu kỳ bài hoạt động |
| `GameController.java` | ❌ Chưa implement | **Toàn bộ §3–§9 cần viết mới** |
