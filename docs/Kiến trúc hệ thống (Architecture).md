# Kiến Trúc Hệ Thống (System Architecture) - Cờ Tỷ Phú (Monopoly Core Engine)

Tài liệu này đặc tả chi tiết kiến trúc hướng đối tượng (OOP Architecture), mối quan hệ giữa các thực thể và các Design Pattern được áp dụng trong dự án **Monopoly Core Engine**.

---

## 1. Tổng Quan Kiến Trúc (High-Level Architecture)

Hệ thống được thiết kế theo nguyên tắc phân tách trách nhiệm cao: **Logic nghiệp vụ lõi (Core Engine / Domain) độc lập hoàn toàn với I/O và giao diện (UI)**. Bàn cờ hoạt động như một cỗ máy trạng thái được điều phối thông qua các thực thể hướng đối tượng, hỗ trợ đồng thời **hai tầng điều phối/giao diện** cùng dùng chung một Core Engine:
- **Console (`ProjectOop.GameController`)**: Vòng lặp trò chơi tương tác qua dòng lệnh.
- **Java Swing 60 FPS (`ProjectOop.ui.GameUI`)**: Giao diện đồ họa đầy đủ (chọn người chơi, tung xúc xắc phân lượt, bàn cờ hoạt họa, modal mua đất/sự kiện/quản lý tài sản/giao dịch).

```mermaid
graph TD
    subgraph Presentation ["Tầng Điều Phối & Giao Diện"]
        GC["GameController<br/>(Console Game Loop & Menu)"]
        UI["ui.GameUI<br/>(Java Swing 60 FPS GUI)"]
    end

    subgraph CoreDomain ["Thực Thể Nghiệp Vụ Cốt Lõi"]
        PL["Player<br/>(Tiền, Vị trí, Tài sản, Trạng thái tù)"]
        DC["Dice<br/>(Bộ gieo xúc xắc & Speeding Rule)"]
        BD["Board<br/>(Bàn cờ 40 ô & Quản lý bộ bài)"]
    end

    subgraph Squares ["Hệ Thống Ô Cờ (Polymorphic Squares)"]
        SQ["Square<br/>(Abstract Class)"]
        AS["AssetSquare<br/>(Đất, Ga, Tiện ích)"]
        CS["CardSquare<br/>(Cơ hội & Khí vận)"]
        SS["Special Squares<br/>(GO, Tù, Thuế, Bãi đỗ xe)"]
    end

    subgraph Cards ["Hệ Thống Thẻ Bài (Command / Strategy)"]
        CD["CardDeck<br/>(Xếp bài, Xáo bài, Rút thẻ)"]
        CR["Card / ActionCard<br/>(Thẻ bài hành động)"]
        CE["CardEffect<br/>(Functional Interface)"]
    end

    subgraph Trading ["Hệ Thống Giao Dịch (Package trade)"]
        TO["TradeOffer<br/>(Gói đề nghị trao đổi)"]
        TV["TradeValidator<br/>(Kiểm tra luật Monopoly)"]
        TE["TradeExecutor<br/>(Hoán đổi nguyên tử)"]
    end

    GC -->|Điều khiển lượt đi| PL
    GC -->|Yêu cầu tung xúc xắc| DC
    GC -->|Truy vấn ô & bộ bài| BD
    GC -->|Điều phối giao dịch| TV
    GC -->|Thực thi giao dịch| TE

    UI -->|Vận hành trực tiếp| PL
    UI -->|Yêu cầu tung xúc xắc| DC
    UI -->|Truy vấn ô & bộ bài| BD
    UI -->|Xác thực & hoán đổi| TV
    UI -->|Thực thi giao dịch| TE

    PL -->|Sở hữu danh sách| AS
    BD -->|Chứa 40 ô| SQ
    BD -->|Quản lý 2 bộ bài| CD

    AS -.->|Kế thừa| SQ
    CS -.->|Kế thừa| SQ
    SS -.->|Kế thừa| SQ

    CS -->|Tham chiếu bộ bài| CD
    CD -->|Chứa danh sách| CR
    CR -->|Thực thi hiệu ứng| CE
    CE -->|Tác động lên| PL
    CE -->|Tác động lên| BD

    TO -->|Chứa thông tin| PL
    TO -->|Chứa tài sản| AS
    TV ..>|Kiểm tra| TO
    TE ..>|Hoán đổi trên| TO
```

---

## 2. Hệ Thống Ô Cờ - Package `square` (Polymorphism & Template Method)

Mỗi ô trên bàn cờ là một đối tượng kế thừa từ `Square`. Cơ chế tính tiền thuê và kích hoạt hiệu ứng áp dụng triệt để **Tính Đa Hình (Polymorphism)** và **Template Method Pattern**.

### Sơ đồ Class Diagram

```mermaid
classDiagram
    class Square {
        <<abstract>>
        #int position
        #String name
        +applyEffect(Player p)* void
        +getPosition() int
        +getName() String
    }

    class AssetSquare {
        <<abstract>>
        -int price
        -Player owner
        -boolean isMortgaged
        +calculateRent(Player visitor)* int
        +applyEffect(Player p) void
        +canBuy(Player p) boolean
        +buyAsset(Player p) boolean
        +getMortgageValue() int
        +getUnmortgageCost() int
        +canMortgage() boolean
        +canMortgage(Player p) boolean
        +mortgage() boolean
        +mortgage(Player p) boolean
        +canUnmortgage() boolean
        +canUnmortgage(Player p) boolean
        +unmortgage() boolean
        +unmortgage(Player p) boolean
        +getOwner() Player
        +setOwner(Player owner) void
        +getPrice() int
        +isMortgaged() boolean
        +setMortgaged(boolean mortgaged) void
    }

    class ColorGroup {
        <<enumeration>>
        BROWN
        LIGHT_BLUE
        PINK
        ORANGE
        RED
        YELLOW
        GREEN
        DARK_BLUE
        -String displayName
        -int totalProperties
        +getDisplayName() String
        +getTotalProperties() int
        +getPropertyCount() int
    }

    class PropertySquare {
        -int baseRent
        -int houseLevel
        -int houseCost
        -ColorGroup colorGroup
        +calculateRent(Player visitor) int
        +canMortgage() boolean
        +canUpgrade(Player p) boolean
        +upgrade(Player p) boolean
        +getBaseRent() int
        +getHouseLevel() int
        +setHouseLevel(int houseLevel) void
        +getHouseCost() int
        +getColorGroup() ColorGroup
        +setColorGroup(ColorGroup colorGroup) void
    }

    class RailroadSquare {
        +int RAILROAD_PRICE
        -int[] RENT_BY_COUNT
        +calculateRent(Player visitor) int
        -countOwnedRailroads() int
    }

    class UtilitySquare {
        +int UTILITY_PRICE
        -int[] RENT_MULTIPLIERS_BY_COUNT
        +calculateRent(Player visitor) int
        -countOwnedUtilities() int
    }

    class TaxSquare {
        -int taxAmount
        +applyEffect(Player p) void
        +getTaxAmount() int
    }

    class JailSquare {
        -boolean isGoToJail
        +BAIL_AMOUNT int
        +JAIL_POSITION int
        +applyEffect(Player p) void
        +payBail(Player p) boolean
        +useTicketToFree(Player p) boolean
    }

    class CardSquare {
        -CardDeck deck
        -CardType cardType
        -Card lastDrawnCard
        +applyEffect(Player p) void
        +applyEffect(Player p, List~Player~ allPlayers, Board board) Card
    }

    class ChanceSquare {
    }

    class GoSquare {
        +applyEffect(Player p) void
    }

    class FreeParkingSquare {
        +applyEffect(Player p) void
    }

    Square <|-- AssetSquare : Kế thừa
    Square <|-- TaxSquare : Kế thừa
    Square <|-- JailSquare : Kế thừa
    Square <|-- GoSquare : Kế thừa
    Square <|-- FreeParkingSquare : Kế thừa
    Square <|-- CardSquare : Kế thừa
    CardSquare <|-- ChanceSquare : Kế thừa tương thích

    AssetSquare <|-- PropertySquare : Kế thừa
    AssetSquare <|-- RailroadSquare : Kế thừa
    AssetSquare <|-- UtilitySquare : Kế thừa

    AssetSquare --> "0..1" Player : Owner
    PropertySquare --> "1" ColorGroup : Thuộc nhóm màu
```

### Điểm nhấn thiết kế (Design Highlights)
- **Template Method Pattern**: Trong `AssetSquare.applyEffect(Player p)`, khung xử lý kiểm tra chủ sở hữu và thực hiện thu/chuyển tiền thuê được định nghĩa sẵn (khi thiếu tiền mặt sẽ chuyển tạm toàn bộ số dư còn lại để tầng điều phối xử lý nợ/thế chấp/phá sản), còn việc tính tiền thuê cụ thể được ủy quyền cho phương thức trừu tượng `calculateRent(Player visitor)` của từng lớp con (đều trả về `0` nếu `isMortgaged()`):
  - `PropertySquare`: Nhân giá theo cấp nhà (`RENT_MULTIPLIERS = {1, 5, 15, 36, 44, 52}`, cấp `0` đến `5`) và nhân đôi `baseRent * 2` nếu sở hữu trọn bộ màu `ColorGroup` khi chưa xây nhà. *(Ghi chú lộ trình: hàm bán nhà `sellHouse()` dự kiến bổ sung ở giai đoạn mở rộng).*
  - `RailroadSquare`: Tính lũy tiến theo số ga sở hữu (1 ga $25, 2 ga $50, 3 ga $100, 4 ga $200).
  - `UtilitySquare`: Nhân hệ số `4x` (1 tiện ích) hoặc `10x` (2 tiện ích) với điểm đổ xúc xắc `visitor.getLastDiceRoll()`.

---

## 3. Hệ Thống Thẻ Bài - Package `card` (Command & Strategy Pattern)

Để tránh việc phải tạo 32 class riêng biệt cho 16 thẻ Cơ Hội và 16 thẻ Khí Vận, hệ thống sử dụng kết hợp **Strategy Pattern** và **Command Pattern** thông qua Functional Interface `CardEffect`.

### Sơ đồ Class Diagram

```mermaid
classDiagram
    class CardType {
        <<enumeration>>
        CHANCE
        COMMUNITY_CHEST
        -String displayName
        +getDisplayName() String
    }

    class CardEffect {
        <<interface>>
        +execute(Player player, List~Player~ allPlayers, Board board)* void
    }

    class Card {
        <<abstract>>
        #String id
        #CardType cardType
        #String title
        #String description
        +applyEffect(Player player, List~Player~ allPlayers, Board board)* void
        +applyEffect(Player player) void
        +isKeptByPlayer() boolean
    }

    class ActionCard {
        -CardEffect effect
        -boolean keepByPlayer
        +applyEffect(Player player, List~Player~ allPlayers, Board board) void
        +isKeptByPlayer() boolean
    }

    class CardDeck {
        -CardType type
        -List~Card~ initialCards
        -LinkedList~Card~ activeCards
        +addCard(Card card) void
        +drawCard() Card
        +returnCard(Card card) void
        +shuffle() void
        +reset() void
        +getType() CardType
        +getRemainingCount() int
        +getTotalInitialCount() int
        +getInitialCards() List~Card~
        +findNearestSquare(int currentPos, int[] candidatePositions)$ int
        +calculateRepairCost(Player player, int houseCost, int hotelCost)$ int
        +createChanceDeck()$ CardDeck
        +createCommunityChestDeck()$ CardDeck
    }

    Card <|-- ActionCard : Kế thừa
    ActionCard --> "1" CardEffect : Encapsulates Strategy
    Card --> "1" CardType : Phân loại
    CardDeck --> "*" Card : Quản lý xấp bài
    CardSquare --> "1" CardDeck : Rút bài từ bộ
```

### Cơ chế hoạt động của Thẻ Bài
1. **Khởi tạo bằng Factory Method**: `CardDeck.createChanceDeck()` và `CardDeck.createCommunityChestDeck()` đóng gói sẵn toàn bộ 32 thẻ bài chuẩn Monopoly (ánh xạ trên bản đồ Việt Nam) với các biểu thức Lambda `CardEffect` tương ứng.
2. **Chu kỳ tuần hoàn (Deck Cycle)**:
   - Bài được rút ở đỉnh (`pollFirst()`).
   - Sau khi thực thi xong, nếu thẻ không phải là thẻ giữ lại (`isKeptByPlayer() == false`), thẻ sẽ được tự động hoàn trả vào đáy xấp bài (`addLast()`).
   - Thẻ *Ra tù miễn phí* (`CH_11`, `CC_05`) được chuyển quyền giữ vào túi của người chơi qua `player.addOutOfJailTicket()` (`outOfJailFreeTickets++`).

---

## 4. Quản Lý Người Chơi & Bàn Cờ - Packages `player`, `board`, `dice`

```mermaid
classDiagram
    class Player {
        +int PASS_GO_REWARD$
        +int JAIL_POSITION$
        +int MAX_CONSECUTIVE_DOUBLES$
        +int DEFAULT_STARTING_BALANCE$
        -String name
        -int balance
        -int position
        -boolean isBankrupt
        -int lastDiceRoll
        -List~AssetSquare~ ownedAssets
        -int outOfJailFreeTickets
        -boolean inJail
        -int turnsInJail
        -int consecutiveDoubles
        +move(int step) void
        +moveTo(int targetPosition, boolean canPassGo) void
        +passGo() void
        +sendToJail() void
        +releaseFromJail() void
        +handleDiceRoll(Dice dice) boolean
        +addMoney(int amount) void
        +deductMoney(int amount) boolean
        +addAsset(AssetSquare asset) void
        +removeAsset(AssetSquare asset) boolean
        +hasFullColorGroup(ColorGroup group) boolean
        +hasHousesInColorGroup(ColorGroup group) boolean
        +getOwnedPropertiesByColorGroup(ColorGroup group) List~PropertySquare~
        +getMortgagedAssets() List~AssetSquare~
        +getOutOfJailTicket() int
        +addOutOfJailTicket() void
        +useOutOfJailTicket() boolean
        +getNetWorth() int
    }

    class Board {
        -Square[] squares
        -CardDeck chanceDeck
        -CardDeck communityChestDeck
        -initializeBoard() void
        +getSquare(int position) Square
        +getSquares() Square[]
        +getChanceDeck() CardDeck
        +getCommunityChestDeck() CardDeck
        +getPropertiesByColorGroup(ColorGroup colorGroup) List~PropertySquare~
        +hasColorGroup(Player player, ColorGroup colorGroup) boolean
    }

    class Dice {
        -int die1
        -int die2
        -int consecutiveDoubles
        -Random random
        +roll() int
        +isDouble() boolean
        +isSpeeding() boolean
        +getTotal() int
        +getDie1() int
        +getDie2() int
        +getConsecutiveDoubles() int
        +resetConsecutiveDoubles() void
        +setConsecutiveDoubles(int consecutiveDoubles) void
        +setDice(int die1, int die2) void
    }

    Board --> "40" Square : Chứa các ô
    Board --> "2" CardDeck : Quản lý Cơ hội & Khí vận
    Player --> "*" AssetSquare : Nắm giữ tài sản
    Player ..> Dice : Nhận kết quả xúc xắc
```

---

## 5. Hệ Thống Giao Dịch - Package `trade`

Toàn bộ nghiệp vụ thương lượng & trao đổi tài sản giữa hai người chơi được tách riêng thành package `ProjectOop.trade`, giúp cả Console (`GameController`) lẫn Swing UI (`GameUI`) tái sử dụng chung một cơ chế kiểm tra luật và hoán đổi dữ liệu nguyên tử (Atomic Transaction).

```mermaid
classDiagram
    class TradeOffer {
        -Player sender
        -Player receiver
        -int offeredCash
        -List~AssetSquare~ offeredProperties
        -int offeredJailCards
        -int requestedCash
        -List~AssetSquare~ requestedProperties
        -int requestedJailCards
        +getSender() Player
        +getReceiver() Player
        +getOfferedCash() int
        +getOfferedProperties() List~AssetSquare~
        +getOfferedJailCards() int
        +getRequestedCash() int
        +getRequestedProperties() List~AssetSquare~
        +getRequestedJailCards() int
        +isEmpty() boolean
    }

    class TradeValidator {
        <<utility>>
        +validate(TradeOffer offer)$ TradeValidationResult
        +isAssetTradable(Player owner, AssetSquare asset)$ boolean
        -checkPropertiesTradable(Player owner, List~AssetSquare~ properties)$ String
    }

    class TradeValidationResult {
        -boolean valid
        -String errorMessage
        +isValid() boolean
        +getErrorMessage() String
        +success()$ TradeValidationResult
        +fail(String errorMessage)$ TradeValidationResult
    }

    class TradeExecutor {
        <<utility>>
        +executeTrade(TradeOffer offer)$ boolean
    }

    TradeValidator ..> TradeOffer : Kiểm tra hợp lệ
    TradeValidator ..> TradeValidationResult : Trả về kết quả
    TradeValidator ..> Player : Kiểm tra hasHousesInColorGroup()
    TradeExecutor ..> TradeOffer : Thực thi hoán đổi
    TradeExecutor ..> Player : Chuyển tiền & Thẻ ra tù
    TradeExecutor ..> AssetSquare : Chuyển chủ sở hữu (giữ nguyên thế chấp)
```

---

## 6. Tầng Điều Phối & Giao Diện - `GameController` và Package `ui`

1. **`ProjectOop.GameController` (Console Engine):**
   - Điều phối vòng lặp game `startGame()`, rẽ nhánh lượt đi bình thường (`handleNormalTurn`) và lượt trong tù (`handleJailTurn`), xử lý tương tác ô cờ (`applySquareEffect`), giải quyết thiếu nợ/phá sản (`resolveDebtShortage`, `declareBankruptcy`), cùng menu hành động chủ động cuối lượt (`handleActiveActionsMenu`: nâng cấp nhà, thế chấp/chuộc đất, thương lượng giao dịch).
2. **`ProjectOop.ui.GameUI` (Java Swing 60 FPS):**
   - Kết nối trực tiếp với Core Domain (`Board`, `Dice`, `Player`, `Square`, `CardDeck`, `trade.*`) qua mô hình máy trạng thái:
     - `Phase`: `SELECT_PLAYERS`, `ROLL_TURN_ORDER`, `BOARD_PLAY`.
     - `BoardSubState`: `WAIT_ROLL`, `ROLLING_DICE`, `SCORE_SPLASH`, `HOPPING`, `MODAL_BUY_PROPERTY`, `MODAL_EVENT`, `WAIT_END_TURN`, `MODAL_MANAGE_MY_ASSETS`, `MODAL_VIEW_ALL_ASSETS`, `MODAL_TRADE`, `MODAL_GAME_OVER`.
   - Tích hợp `AssetCache` để tải và cache tài nguyên đồ họa từ các thư mục `assets/`, `CardArtGenerator` để sinh ảnh 32 lá bài, cùng luồng `resolveDebtShortageUI` đồng bộ với quy chuẩn phá sản của `GameController`.

---

## 7. Luồng Thực Thi Một Lượt Chơi (Turn Sequence Diagram)

Sơ đồ trình bày tương tác giữa các đối tượng khi một người chơi thực hiện lượt đi:

```mermaid
sequenceDiagram
    autonumber
    actor PlayerActor as "Player (Người chơi)"
    participant GC as "GameController / GameUI"
    participant DC as Dice
    participant PL as Player Instance
    participant BD as Board
    participant SQ as "Square (Đa hình)"

    PlayerActor->>GC: Thực hiện lượt đi
    GC->>DC: roll()
    DC-->>GC: die1, die2, total, isDouble()

    GC->>PL: handleDiceRoll(dice)
    alt Đổ đôi 3 lần liên tiếp (Speeding)
        PL->>PL: sendToJail()
        Note over PL: Dịch chuyển tới ô 10, kết thúc lượt!
    else Lượt đi hợp lệ
        GC->>PL: move(totalRoll)
        opt Đi qua hoặc dừng tại ô GO (newPos >= 40)
            PL->>PL: passGo() (+200$)
        end
        GC->>BD: getSquare(player.getPosition())
        BD-->>GC: currentSquare (Vị trí mới)

        alt Rơi vào AssetSquare (Đất của người khác)
            GC->>SQ: applyEffect(player)
            SQ->>SQ: calculateRent(visitor)
            SQ->>PL: deductMoney(rent) & owner.addMoney(rent)
            opt Thiếu tiền mặt
                GC->>GC: resolveDebtShortage(player, shortage, owner)
            end
        else Rơi vào CardSquare (Cơ hội / Khí vận)
            GC->>SQ: applyEffect(player, activePlayers, board)
            SQ->>SQ: deck.drawCard() → card.applyEffect(...)
        else Rơi vào TaxSquare
            GC->>SQ: applyEffect(player)
            SQ->>PL: deductMoney(taxAmount)
            opt Thiếu tiền mặt
                GC->>GC: resolveDebtShortage(player, shortage, null)
            end
        else Rơi vào GoToJail (ô 30) / GO / FreeParking
            GC->>SQ: applyEffect(player)
        end

        opt Chưa phá sản & không ở tù (Cuối lượt)
            GC->>PlayerActor: Hành động chủ động (Nâng cấp nhà / Thế chấp-Chuộc / Trade)
        end
    end
    GC-->>PlayerActor: Cập nhật giao diện & Kết quả lượt
```

---

## 8. Tổng Kết Các Nguyên Lý Hướng Đối Tượng (OOP Principles) Đã Áp Dụng

1. **Encapsulation (Tính Đóng Gói):**
   - Trạng thái nội tại của người chơi (`balance`, `inJail`, `consecutiveDoubles`) và ô đất (`price`, `isMortgaged`, `houseLevel`) được bảo vệ bằng access modifier `private/protected`.
   - Các hành vi biến đổi tài sản bắt buộc phải qua các phương thức nghiệp vụ hợp lệ (`deductMoney`, `addMoney`, `mortgage`, `upgrade`, `TradeExecutor.executeTrade`).

2. **Inheritance (Tính Kế Thừa):**
   - Phân cấp cây kế thừa chặt chẽ từ `Square` -> `AssetSquare` -> `PropertySquare` / `RailroadSquare` / `UtilitySquare`.
   - `Card` -> `ActionCard` và `CardSquare` -> `ChanceSquare`.

3. **Polymorphism (Tính Đa Hình):**
   - Bàn cờ chỉ cần lưu một mảng `Square[] squares`. Khi người chơi dừng chân ở bất kỳ ô nào, hệ thống có thể xử lý đồng nhất qua `Square` và `square.applyEffect(player)` (cũng như `calculateRent(visitor)` trên các lớp con `AssetSquare`). Java Runtime tự động kích hoạt hành vi chính xác của loại ô tương ứng mà không cần `switch-case` thủ công để tính tiền thuê.

4. **Abstraction (Tính Trừu Tượng):**
   - Tách rời giao diện trừu tượng (`Square`, `AssetSquare`, `Card`, `CardEffect`) khỏi các triển khai chi tiết, giúp code dễ mở rộng thêm các ô sự kiện mới hoặc thẻ bài mới mà không làm ảnh hưởng hệ thống cũ.

5. **Single Responsibility Principle (SRP):**
   - Mỗi package giải quyết đúng một phạm vi domain: `dice` chỉ lo ngẫu nhiên và luật đổ đôi, `square` chứa luật ô cờ, `card` quản lý bộ bài và hiệu ứng, `player` lưu trữ trạng thái người chơi, `board` quản lý bố cục 40 ô, `trade` phụ trách xác thực và thực thi giao dịch, còn `GameController` và `ui` đảm nhiệm điều phối/hiển thị. Tuyệt đối không để lẫn mã giao diện (Console `Scanner` hay Swing UI) vào các lớp Domain.
