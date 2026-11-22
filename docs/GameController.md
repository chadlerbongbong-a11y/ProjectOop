# Quy Ước Thiết Kế GameController

> Tài liệu này là **bản đặc tả kỹ thuật** cho class `GameController.java` — trung tâm điều phối toàn bộ trò chơi Cờ Tỷ Phú.
> Mọi thay đổi về luật chơi hoặc flow điều phối cần được cập nhật tại đây trước khi sửa code.

---

## 0. Nguyên Tắc Chung

- `GameController` là **lớp điều phối Console duy nhất** được phép chứa I/O (`Scanner`, `System.out`).
- Ở tầng giao diện đồ họa, `ProjectOop.ui.GameUI` (Java Swing 60 FPS) đóng vai trò tầng trình bày/điều phối UI song song với `GameController` và tái sử dụng trực tiếp toàn bộ các lớp Core Domain.
- Tất cả các class Core Domain (`Player`, `Board`, `Square`, `Card`, `Dice`, `trade.*`…) **tuyệt đối không** chứa `Scanner` hay UI.
- `GameController` **không** tự tính tiền thuê, không tự đổ xúc xắc — nó chỉ **điều phối**: gọi đúng hàm, đúng thứ tự, trên đúng đối tượng.
- `setBankrupt(true)` **tuyệt đối không** đặt trong Core Domain (`Square`, `TaxSquare`, `Card`…), mà chỉ được gọi ở tầng điều phối (`GameController.declareBankruptcy()` / `GameUI.resolveDebtShortageUI()`). Các class khác chỉ được đọc `isBankrupt()`.

---

## 1. Cấu Trúc Fields (Thuộc Tính)

```java
public class GameController {
    // --- Thực thể cốt lõi ---
    private final Board        board;         // Bàn cờ 40 ô (đã khởi tạo đầy đủ trong Board())
    private final Dice         dice;          // Bộ xúc xắc 2 viên
    private final List<Player> players;       // Danh sách TOÀN BỘ người chơi ban đầu
    private final List<Player> activePlayers; // Danh sách người chơi CHƯA bị loại (dùng trong game loop)
    private final Scanner      scanner;       // Luồng nhập liệu Console

    // --- Trạng thái lượt ---
    private int     currentPlayerIndex;       // Chỉ số người đang đến lượt trong activePlayers
    private boolean gameOver;                 // Cờ kết thúc game

    // --- Hằng số ---
    public static final int STARTING_BALANCE = 1500; // Tiền khởi điểm mỗi người chơi
    public static final int MAX_PLAYERS      = 6;
    public static final int MIN_PLAYERS      = 2;
}
```

---

## 2. Khởi Tạo Game (Bước 2.0 — Setup)

### 2.1. Constructor & Setup

```java
public GameController(List<String> playerNames, boolean randomizeTurnOrder) {
    this.board         = new Board();       // Board tự khởi tạo 40 ô + xáo 2 bộ bài
    this.dice          = new Dice();
    this.players       = new ArrayList<>();
    this.activePlayers = new ArrayList<>();
    this.scanner       = new Scanner(System.in);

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
> - `GameUI` cũng đọc trực tiếp `GameController.STARTING_BALANCE` khi khởi tạo `Player` sau khi thu thập tên & thứ tự tung xúc xắc.
> - `setupGameFromConsole()` cung cấp sẵn menu Console cho phép chọn chơi nhanh hoặc nhập 2–6 người chơi & bốc thăm thứ tự.

---

## 3. Vòng Lặp Chính (Game Loop — Bước 2.1)

Vòng lặp chính là **vòng `while` chạy cho đến khi game kết thúc hoặc chỉ còn tối đa 1 người**:

```
GAME LOOP
  └─► while (!gameOver && activePlayers.size() > 1)
        ├─► Lấy người hiện tại: current = activePlayers.get(currentPlayerIndex)
        ├─► playTurn(current)
        ├─► checkWinCondition()
        └─► Nếu chưa gameOver:
              ├─ activePlayers còn chứa current → nextPlayer()
              └─ current đã bị loại (phá sản) → giữ index (reset về 0 nếu >= size())
```

### Code thực tế:

```java
public void startGame() {
    while (!gameOver && activePlayers.size() > 1) {
        Player current = activePlayers.get(currentPlayerIndex);
        playTurn(current);
        checkWinCondition();

        if (!gameOver) {
            if (activePlayers.contains(current)) {
                nextPlayer();
            } else if (currentPlayerIndex >= activePlayers.size()) {
                currentPlayerIndex = 0;
            }
        }
    }
    announceWinner();
}

private void nextPlayer() {
    if (!activePlayers.isEmpty()) {
        currentPlayerIndex = (currentPlayerIndex + 1) % activePlayers.size();
    }
}
```

---

## 4. Luồng Một Lượt Chơi (`playTurn` — Bước 2.1 chi tiết)

### Sơ đồ tổng quan:

```
playTurn(player)
  │
  ├─► dice.resetConsecutiveDoubles()
  │
  ├─[Người đang ở tù?]──YES──► handleJailTurn(player)      (xem §4.2)
  └─[Không ở tù]────────NO───► handleNormalTurn(player)    (xem §4.1)
  │
  ├─[!isBankrupt && !isInJail?]──► handleActiveActionsMenu(player)  (Nâng cấp / Thế chấp / Trade)
  └─[!isBankrupt?]───────────────► printTurnSummary(player)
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
  ├─► player.move(dice.getTotal())              ← di chuyển + tự động kiểm tra qua GO (+$200)
  ├─► Square currentSquare = board.getSquare(player.getPosition())
  ├─► applySquareEffect(player, currentSquare)  ← xem §5
  │
  └─[Đổ đôi & chưa vào tù & chưa phá sản?]──YES──► lặp lại handleNormalTurn (đổ tiếp)
                                              NO ──► kết thúc phần tung xúc xắc
```

> [!IMPORTANT]
> `player.move(steps)` đã xử lý cả việc gọi `player.passGo()` (+$200) khi vượt qua hoặc dừng tại ô 0. `GameController` không cần tự cộng tiền GO.

---

### 4.2. Lượt Đi Khi Ở Tù (`handleJailTurn` & `tryRollForJail`)

```
handleJailTurn(player)
  │
  ├─► Hiển thị menu tùy chọn thoát tù:
  │     1) Nộp bảo lãnh $50  → jailSquare.payBail(player)
  │     2) Dùng thẻ ra tù    → jailSquare.useTicketToFree(player) (+ hoàn thẻ về đáy bộ bài)
  │     3) Thử đổ đôi (mặc định nếu không chọn 1 hoặc 2)
  │
  ├─[Chọn 1 — payBail]──────► Thoát tù → handleNormalTurn(player)
  │
  ├─[Chọn 2 — useTicket]────► Thoát tù → handleNormalTurn(player)
  │
  └─[Chọn 3 — tryRollForJail]
       ├─► dice.roll()
       ├─► player.turnsInJail++
       ├─[Đổ đôi?]──YES──► player.releaseFromJail() → di chuyển & applySquareEffect (KHÔNG đổ thêm lượt)
       │
       └─[Không đôi]
             ├─[turnsInJail >= 3]──► Bắt buộc trả $50 (nếu thiếu gọi resolveDebtShortage)
             │                        → nếu chưa phá sản: releaseFromJail() → di chuyển & applySquareEffect
             └─[turnsInJail < 3]───► Ở lại tù, kết thúc lượt
```

> [!WARNING]
> Khi thoát tù bằng cách **đổ được đôi** (lựa chọn 3), người chơi di chuyển theo điểm xúc xắc đó nhưng **KHÔNG được đổ thêm lượt nữa** (đây là ngoại lệ so với luật đôi thông thường).

> [!NOTE]
> Khi thoát tù bằng cách **nộp tiền hoặc dùng thẻ** (lựa chọn 1 & 2), người chơi sau đó đổ xúc xắc và di chuyển bình thường — nếu ra đôi thì được đổ thêm lượt như bình thường.

---

## 5. Xử Lý Hiệu Ứng Ô (`applySquareEffect` — Bước 2.2)

Đây là bước `GameController` phân loại ô và điều phối tương tác dựa trên đa hình `Square`:

```java
private void applySquareEffect(Player player, Square sq) {
    if (sq instanceof AssetSquare asset) {
        handleAssetSquare(player, asset);

    } else if (sq instanceof CardSquare cardSq) {
        handleCardSquare(player, cardSq);

    } else if (sq instanceof TaxSquare taxSq) {
        handleTaxSquare(player, taxSq);

    } else {
        // GoSquare, FreeParkingSquare, JailSquare (ô 30 GoToJail)
        sq.applyEffect(player);
        printSquareMessage(player, sq);
    }
}
```

> [!NOTE]
> - `AssetSquare.applyEffect(player)` đã trừ phần tiền mặt khả dụng và chuyển cho chủ sở hữu (`owner`), còn `TaxSquare.applyEffect(player)` đã trừ tối đa số dư hiện có cho Ngân hàng.
> - Sau đó `handleAssetSquare()` / `handleTaxSquare()` tính phần còn thiếu (`shortage = rent - rentPaid` hoặc `tax - taxPaid`) và gọi `resolveDebtShortage(player, shortage, creditor)` để xử lý thế chấp cưỡng chế hoặc tuyên bố phá sản.

---

### 5.1. Tương Tác Tài Sản & Mua Đất (`handleAssetSquare` & `handleUnownedAsset` — Bước 2.2)

- Nếu `asset.getOwner() == null`: gọi `handleUnownedAsset(player, asset)`.
- Nếu `asset.getOwner() == player`: an toàn; nếu là `PropertySquare` sẽ gọi thêm `handleUpgradeOffer(player, prop)`.
- Nếu `asset.getOwner() != player`: nếu `asset.isMortgaged()` thì miễn tiền thuê; ngược lại gọi `asset.applyEffect(player)` và nếu `rentPaid < rent` thì gọi `resolveDebtShortage(player, shortage, owner)`.

```
handleUnownedAsset(player, assetSquare)
  │
  ├─[player đủ tiền mua?]
  │   ├─YES──► Hỏi: "Mua [tên ô] với giá $X? (y/n)"
  │   │          ├─[y/yes/có]──► assetSquare.buyAsset(player)   ← trừ tiền + gán owner + thêm vào ownedAssets
  │   │          └─[n]─────────► (bỏ qua — tương lai: mở phiên đấu giá)
  │   └─NO───► Thông báo không đủ tiền, bỏ qua
  │
  └─► (Lộ trình mở rộng: Tổ chức đấu giá nếu người chơi từ chối mua)
```

---

### 5.2. Tương Tác Thẻ Bài (`handleCardSquare` & `CardSquare`)

`CardSquare.applyEffect(player, activePlayers, board)` xử lý nội bộ:
- Rút thẻ từ bộ bài (`deck.drawCard()`)
- Thực thi hiệu ứng (`card.applyEffect(player, activePlayers, board)`)
- Trả thẻ về cuối bộ nếu không phải thẻ giữ lại (`!card.isKeptByPlayer()`)

Sau khi rút thẻ, `handleCardSquare` thực hiện 2 bước điều phối:
1. **Kiểm tra và xử lý thiếu nợ / phá sản (`handleCardFinancialShortage`):**
   - **Nợ Ngân hàng:** Các thẻ phạt cố định (`CH_13`, `CC_03`, `CC_11`, `CC_12`) hoặc phí sửa chữa/bảo trì tài sản (`CH_12`, `CC_14`). Nếu người chơi không đủ tiền mặt, chuyển hết số dư còn lại và gọi `resolveDebtShortage(player, shortage, null)`.
   - **Nợ người chơi khác:** Thẻ Chủ tịch HĐQT (`CH_16` — trả mỗi người $50) qua `handleChairmanPayout()`. Nếu thiếu tiền trả cho ai, chuyển nốt tiền mặt và gọi `resolveDebtShortage(player, shortage, recipient)`.
   - **Tiền thuê đặc biệt:** Các thẻ `CH_04`, `CH_05`, `CH_06` khi ô dừng chân đã có chủ sở hữu khác. Nếu thiếu tiền mặt gọi `resolveDebtShortage(player, shortage, owner)`.
   - Nếu người chơi phá sản sau bước này (`player.isBankrupt()`), kết thúc lượt ngay lập tức.
2. **Xử lý di chuyển nếu vị trí thay đổi (`newSquare != cardSq && !player.isInJail()`):**
   - Nếu ô dừng chân là tài sản đã được xử lý tiền thuê đặc biệt ở Bước 1, bỏ qua để không trừ tiền thuê lần 2.
   - Ngược lại (ô chưa có chủ hoặc các ô di chuyển thông thường), gọi `applySquareEffect(player, newSquare)` để hỏi mua hoặc áp dụng hiệu ứng ô mới.

```java
// Trong handleCardSquare:
int balanceBefore = player.getBalance();
int posBefore = player.getPosition();
Card drawnCard = cardSq.applyEffect(player, activePlayers, board);

// Bước 1: Xử lý nợ / phá sản từ thẻ bài
handleCardFinancialShortage(player, drawnCard, balanceBefore);
if (player.isBankrupt()) return;

// Bước 2: Xử lý di chuyển đến ô mới
Square newSquare = board.getSquare(player.getPosition());
if (player.getPosition() != posBefore && !player.isInJail()) {
    if (!isSpecialRentHandled(drawnCard, newSquare, player)) {
        applySquareEffect(player, newSquare);
    }
}
```

---

### 5.3. Tương Tác Nâng Cấp Nhà (`handleUpgradeOffer` & `handleActiveUpgrade` — Bước 2.2)

Nâng cấp nhà có thể thực hiện ngay khi dừng trên đất mình (`handleUpgradeOffer`) hoặc chủ động trong menu cuối lượt (`handleActiveUpgrade` từ `handleActiveActionsMenu`):

```
handleActiveUpgrade(player)
  │
  ├─► Lọc danh sách PropertySquare thỏa prop.canUpgrade(player)
  │     (Đủ ColorGroup, không ô nào thế chấp, xây đều tay, cấp < 5, đủ tiền)
  │
  ├─► Hỏi người chơi chọn ô nào nâng cấp
  │
  └─► chosen.upgrade(player)   ← trừ houseCost, tăng houseLevel
```

> [!IMPORTANT]
> Luật "xây đều tay": Phải đảm bảo tất cả ô trong cùng `ColorGroup` có số nhà chênh nhau không quá 1. `PropertySquare.canUpgrade(player)` đã kiểm tra điều này — `GameController` chỉ cần gọi và hiển thị kết quả.

---

### 5.4. Tương Tác Thế Chấp / Chuộc Tài Sản & Giao Dịch (`handleActiveActionsMenu`)

Cuối mỗi lượt (khi `!player.isBankrupt() && !player.isInJail()`), `handleActiveActionsMenu(player)` mở menu 4 lựa chọn:
1. `[1]` Kết thúc lượt
2. `[2]` Nâng cấp nhà (`handleActiveUpgrade(player)`)
3. `[3]` Quản lý Thế chấp / Chuộc lại đất (`handleActiveMortgageMenu(player)` → `handleMortgageAsset` / `handleUnmortgageAsset`)
4. `[4]` Thương lượng & Giao dịch (`handleTradeMenu(player)` dùng `TradeOffer`, `TradeValidator`, `TradeExecutor`)

```java
// Thế chấp
if (asset.canMortgage(player)) {
    asset.mortgage(player);   // Tự động cộng getMortgageValue() vào balance của owner
}

// Chuộc lại
if (asset.canUnmortgage(player)) {
    asset.unmortgage(player); // Tự động trừ getUnmortgageCost() = round(mortgage_value * 1.1)
}
```

---

## 6. Cơ Chế Phá Sản (Bước 2.3)

> Toàn bộ logic phá sản xem chi tiết tại [`docs/Quy ước chung về phá sản (bankruptcy).md`](Quy%20ước%20chung%20về%20phá%20sản%20(bankruptcy).md).

### Tóm tắt flow trong `GameController` (`resolveDebtShortage` — triển khai spec `checkBankruptcy`):

```
resolveDebtShortage(debtor, shortage, creditor)
  │
  ├─[shortage <= 0]────────────► return false
  │
  ├─[Thế chấp cưỡng chế]──────► forceMortgageToPayDebt(debtor, shortage)
  │                                └─► Tự động thế chấp các tài sản hợp lệ (canMortgage(debtor))
  │                                    cho đến khi đủ tiền hoặc hết tài sản
  │
  ├─[balance >= shortage]──────► debtor.deductMoney(shortage)
  │                              nếu creditor != null → creditor.addMoney(shortage)
  │                              return false (thoát hiểm thành công)
  │
  └─[Vẫn không đủ]─────────────► declareBankruptcy(debtor, creditor)
                                   ├─[creditor == null]──► returnAssetsToBank(debtor)
                                   │                       (owner=null, isMortgaged=false, houseLevel=0)
                                   └─[creditor != null]──► creditor.addMoney(debtor.getBalance())
                                                           transferAssets(debtor, creditor)
                                                           chuyển các outOfJailFreeTickets cho creditor
                                   debtor.deductMoney(debtor.getBalance())  // balance = 0
                                   debtor.setBankrupt(true)
                                   activePlayers.remove(debtor)
                                   return true
```

### Checklist các hàm đã triển khai trong `GameController` & `Player`:

- [x] `int getNetWorth(Player p)` — ủy quyền sang `player.getNetWorth()` (đã có trong `Player.java` và `GameController.java`)
- [x] `void forceMortgageToPayDebt(Player debtor, int shortage)` — tự động thế chấp để gom đủ tiền
- [x] `void returnAssetsToBank(Player debtor)` — thu hồi tất cả tài sản về "ngân hàng" (`owner = null`, `isMortgaged = false`, `houseLevel = 0`)
- [x] `void transferAssets(Player debtor, Player creditor)` — chuyển toàn bộ tài sản sang chủ nợ (giữ nguyên thế chấp)
- [x] `boolean resolveDebtShortage(Player debtor, int shortage, Player creditor)` — điều phối flow xử lý thiếu nợ (`checkBankruptcy` theo spec)
- [x] `void declareBankruptcy(Player debtor, Player creditor)` — tuyên bố phá sản, chuyển tiền/vé ra tù/tài sản và loại người chơi

---

## 7. Điều Kiện Thắng & Kết Thúc Game

```java
private void checkWinCondition() {
    if (activePlayers.size() <= 1) {
        gameOver = true;
    }
}

private void announceWinner() {
    if (activePlayers.isEmpty()) {
        System.out.println("\n💀 Tất cả người chơi đều đã phá sản! Trò chơi kết thúc hòa!");
        return;
    }
    Player winner = activePlayers.get(0);
    // In bảng chúc mừng người chiến thắng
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
    loop while !gameOver && activePlayers.size() > 1
        GC->>GC: playTurn(currentPlayer)
        GC->>DC: dice.resetConsecutiveDoubles()
        alt Đang ở tù
            GC->>User: Hiển thị menu thoát tù
            User->>GC: Chọn 1 / 2 / 3
            GC->>PL: payBail() / useTicketToFree() / tryRollForJail()
        end
        GC->>DC: dice.roll()
        DC-->>GC: die1, die2, total, isDouble
        GC->>PL: handleDiceRoll(dice)
        alt Speeding (đôi lần 3)
            PL->>PL: sendToJail()
            Note over PL: Kết thúc lượt ngay
        else Lượt bình thường
            GC->>PL: move(steps) [+ passGo() nếu qua ô 0]
            GC->>BD: getSquare(player.getPosition())
            BD-->>GC: currentSquare
            alt AssetSquare — vô chủ
                GC->>User: "Mua X với giá $Y? (y/n)"
                User->>GC: y → asset.buyAsset(player)
            else AssetSquare — có chủ
                GC->>SQ: asset.applyEffect(player)
                SQ->>PL: deductMoney(rent) + owner.addMoney(rent)
                opt rentPaid < rent
                    GC->>GC: resolveDebtShortage(player, shortage, owner)
                end
            else TaxSquare
                GC->>SQ: taxSq.applyEffect(player)
                SQ->>PL: deductMoney(tax)
                opt taxPaid < tax
                    GC->>GC: resolveDebtShortage(player, shortage, null)
                end
            else CardSquare
                GC->>SQ: cardSq.applyEffect(player, activePlayers, board)
                SQ->>SQ: deck.drawCard() → card.applyEffect(...)
            else GoToJail / GO / FreeParking
                GC->>SQ: sq.applyEffect(player)
            end
        end
        opt !player.isBankrupt() && !player.isInJail()
            GC->>GC: handleActiveActionsMenu(player)
            Note over GC,User: [1] Kết thúc | [2] Nâng cấp | [3] Thế chấp | [4] Trade
        end
        GC->>GC: checkWinCondition()
        GC->>GC: nextPlayer()
    end
    GC->>User: announceWinner()
```

---

## 9. Tổng Hợp Các Hàm trong `GameController`

| Hàm | Vai trò | Trạng thái |
|:----|:--------|:----------:|
| `setupGameFromConsole()` & `main(String[])` | Menu khởi tạo Console & entry point | ✅ Đã hoàn thành |
| `GameController(List<String>, boolean)` | Constructor, khởi tạo Board, Dice, Players, tùy chọn shuffle | ✅ Đã hoàn thành |
| `startGame()` | Vòng lặp chính `while (!gameOver && activePlayers.size() > 1)` | ✅ Đã hoàn thành |
| `playTurn(Player)` | Điều phối 1 lượt (gọi normal / jail turn & menu cuối lượt) | ✅ Đã hoàn thành |
| `handleNormalTurn(Player)` | Đổ xúc xắc, di chuyển, gọi `applySquareEffect`, đệ quy đổ đôi | ✅ Đã hoàn thành |
| `handleJailTurn(Player)` & `tryRollForJail(...)` | Menu thoát tù, kiểm tra `turnsInJail` và ra tù bắt buộc sau 3 lượt | ✅ Đã hoàn thành |
| `applySquareEffect(Player, Square)` | Phân loại ô, điều phối tương tác & xử lý nợ | ✅ Đã hoàn thành |
| `handleUnownedAsset(Player, AssetSquare)` | Hỏi mua ô vô chủ, gọi `buyAsset()` | ✅ Đã hoàn thành |
| `resolveDebtShortage(Player, int, Player)` | Kiểm tra & giải quyết thiếu nợ (`checkBankruptcy` theo spec) | ✅ Đã hoàn thành |
| `getNetWorth(Player)` | Lấy tổng tài sản có thể huy động của người chơi | ✅ Đã hoàn thành |
| `declareBankruptcy(Player, Player)` | Tuyên bố phá sản, chuyển tiền/thẻ/tài sản, loại người chơi | ✅ Đã hoàn thành |
| `forceMortgageToPayDebt(Player, int)` | Tự động thế chấp các tài sản hợp lệ để trả nợ | ✅ Đã hoàn thành |
| `returnAssetsToBank(Player)` | Thu hồi tài sản về ngân hàng (reset owner, thế chấp, `houseLevel`) | ✅ Đã hoàn thành |
| `transferAssets(Player, Player)` | Chuyển tài sản sang chủ nợ (giữ nguyên trạng thái thế chấp) | ✅ Đã hoàn thành |
| `checkWinCondition()` & `announceWinner()` | Kiểm tra còn ≤ 1 người → kết thúc & công bố thắng cuộc | ✅ Đã hoàn thành |
| `nextPlayer()` | Tăng `currentPlayerIndex` theo vòng tròn | ✅ Đã hoàn thành |
| `handleActiveActionsMenu(Player)` | Menu hành động chủ động cuối lượt | ✅ Đã hoàn thành |
| `handleActiveUpgrade(Player)` | Liệt kê & nâng cấp nhà trên bất kỳ ô đất hợp lệ | ✅ Đã hoàn thành |
| `handleActiveMortgageMenu(Player)` | Menu chủ động thế chấp / chuộc lại đất | ✅ Đã hoàn thành |
| `handleMortgageAsset(Player)` | Chọn ô đất thế chấp vay tiền Ngân hàng | ✅ Đã hoàn thành |
| `handleUnmortgageAsset(Player)` | Chuộc lại ô đất (trả tiền thế chấp + 10% lãi) | ✅ Đã hoàn thành |
| `handleTradeMenu(Player)` | Menu thương lượng & giao dịch giữa 2 người chơi (Xem [Quy ước giao dịch](Quy%20ước%20chung%20về%20giao%20dịch%20(trade).md)) | ✅ Đã hoàn thành |

---

## 10. Mapping Với Bảng Tiến Độ

| Bước / Giai đoạn | Nội dung | Thành phần chính | Trạng thái |
|:-----|:---------|:-----------------|:----------:|
| **Bước 2.1** | Thiết kế Game Loop | `startGame()`, `playTurn()`, `handleNormalTurn()`, `handleJailTurn()`, `nextPlayer()` | ✅ 100% |
| **Bước 2.2** | Tương tác người chơi (Mua ô, Xây nhà, Nộp bảo lãnh, Menu chủ động) | `applySquareEffect()`, `handleUnownedAsset()`, `handleActiveActionsMenu()`, `handleActiveUpgrade()`, `handleActiveMortgageMenu()` | ✅ 100% |
| **Bước 2.3** | Cơ chế giải quyết Phá sản (`Bankruptcy`) | `resolveDebtShortage()`, `forceMortgageToPayDebt()`, `declareBankruptcy()`, `returnAssetsToBank()`, `transferAssets()` | ✅ 100% |
| **Bước 2.4 / Giai đoạn 3** | Giao dịch giữa người chơi (`Trade`) | Package `ProjectOop.trade.*` & `handleTradeMenu()` | ✅ 100% |
| **Giai đoạn 4** | Giao diện đồ họa (Swing GUI 60 FPS) | `ProjectOop.ui.GameUI` (tái sử dụng toàn bộ Core Domain & logic Trade/Bankruptcy) | ✅ Đã tích hợp |

---

## 11. Trạng Thái Hiện Tại

| Thành phần | Trạng thái | Ghi chú |
|:-----------|:----------:|:--------|
| `Board.java` | ✅ Hoàn chỉnh | 40 ô bản đồ Việt Nam đầy đủ, 2 bộ bài đã xáo |
| `Player.java` | ✅ Hoàn chỉnh | Đầy đủ fields + nghiệp vụ, bao gồm `hasHousesInColorGroup()` & `getNetWorth()` |
| `Dice.java` | ✅ Hoàn chỉnh | `roll`, `isDouble`, `isSpeeding`, `resetConsecutiveDoubles`, `setDice` |
| `Square` / subclasses | ✅ Hoàn chỉnh | `applyEffect` đa hình, `buyAsset`, `mortgage`/`unmortgage`, `upgrade` |
| `Card` / `CardDeck` | ✅ Hoàn chỉnh | 32 thẻ đủ (`CH_01`–`16`, `CC_01`–`16`), chu kỳ bài hoạt động |
| `trade` package | ✅ Hoàn chỉnh | `TradeOffer`, `TradeValidator`, `TradeValidationResult`, `TradeExecutor` |
| `GameController.java` | ✅ Hoàn chỉnh | Đã triển khai đầy đủ §2–§9 cho vòng lặp Console |
| `ui/GameUI.java` | ✅ Đã triển khai | Giao diện Swing 60 FPS đầy đủ luồng chơi, quản lý tài sản & Trade |
| Mở rộng tương lai | 🔲 Lộ trình tiếp theo | Đấu giá ô đất (Auction), bán nhà (`sellHouse()`), chuẩn hóa test JUnit |
