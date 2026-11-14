# Kiến Trúc Hệ Thống (System Architecture) - Cờ Tỷ Phú (Monopoly Core Engine)

Tài liệu này đặc tả chi tiết kiến trúc hướng đối tượng (OOP Architecture), mối quan hệ giữa các thực thể và các Design Pattern được áp dụng trong dự án **Monopoly Core Engine**.

---

## 1. Tổng Quan Kiến Trúc (High-Level Architecture)

Hệ thống được thiết kế theo nguyên tắc phân tách trách nhiệm cao: **Logic nghiệp vụ lõi (Core Engine) độc lập hoàn toàn với I/O và giao diện (UI)**. Bàn cờ hoạt động như một cỗ máy trạng thái (State Machine) được điều phối thông qua các thực thể hướng đối tượng.

```mermaid
graph TD
    subgraph Controller ["Điều Phối Trung Tâm"]
        GC["GameController<br/>(Main Loop & Input Handling)"]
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

    GC -->|Điều khiển lượt đi| PL
    GC -->|Yêu cầu tung xúc xắc| DC
    GC -->|Truy vấn ô & cập nhật vị trí| BD
    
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
        +mortgage() boolean
        +unmortgage() boolean
        +getMortgageValue() int
        +getUnmortgageCost() int
    }

    class PropertySquare {
        -int baseRent
        -int houseLevel
        -int houseCost
        -ColorGroup colorGroup
        +calculateRent(Player visitor) int
        +canUpgrade(Player p) boolean
        +upgrade() boolean
        +sellHouse() boolean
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
- **Template Method Pattern**: Trong `AssetSquare.applyEffect(Player p)`, khung kiểm tra logic thế chấp và chủ sở hữu được định nghĩa sẵn, việc tính tiền cụ thể được ủy quyền cho phương thức trừu tượng `calculateRent(Player visitor)` của từng lớp con:
  - `PropertySquare`: Nhân giá theo cấp nhà (0 đến 5) và nhân đôi nếu sở hữu trọn bộ màu `ColorGroup`.
  - `RailroadSquare`: Tính lũy tiến theo số ga sở hữu (1 ga $25, 2 ga $50, 3 ga $100, 4 ga $200).
  - `UtilitySquare`: Nhân hệ số 4x hoặc 10x với điểm đổ xúc xắc `p.getLastDiceRoll()`.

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
1. **Khởi tạo bằng Factory Method**: `CardDeck.createChanceDeck()` và `CardDeck.createCommunityChestDeck()` đóng gói sẵn toàn bộ 32 thẻ bài chuẩn Monopoly với các biểu thức Lambda tương ứng.
2. **Chu kỳ tuần hoàn (Deck Cycle)**:
   - Bài được rút ở đỉnh (`pollFirst()`).
   - Sau khi thực thi xong, nếu thẻ không phải là thẻ giữ lại (`isKeptByPlayer() == false`), thẻ sẽ được tự động hoàn trả vào đáy xấp bài (`addLast()`).
   - Thẻ *Ra tù miễn phí* được chuyển quyền giữ vào túi của người chơi (`outOfJailFreeTickets++`).

---

## 4. Quản Lý Người Chơi & Bàn Cờ - Packages `player`, `board`, `dice`

```mermaid
classDiagram
    class Player {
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
        +hasFullColorGroup(ColorGroup group) boolean
        +getOwnedPropertiesByColorGroup(ColorGroup group) List~PropertySquare~
    }

    class Board {
        -Square[] squares
        -CardDeck chanceDeck
        -CardDeck communityChestDeck
        -initializeBoard() void
        +getSquare(int position) Square
        +getChanceDeck() CardDeck
        +getCommunityChestDeck() CardDeck
        +movePlayer(Player player, int steps) Square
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
    }

    Board --> "40" Square : Chứa các ô
    Player --> "*" AssetSquare : Nắm giữ tài sản
    Player ..> Dice : Nhận kết quả xúc xắc
```

---

## 5. Luồng Thực Thi Một Lượt Chơi (Turn Sequence Diagram)

Sơ đồ trình bày tương tác giữa các đối tượng khi một người chơi thực hiện lượt đi:

```mermaid
sequenceDiagram
    autonumber
    actor PlayerActor as "Player (Người chơi)"
    participant GC as GameController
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
        GC->>BD: movePlayer(player, totalRoll)
        BD->>PL: move(totalRoll)
        opt Đi qua hoặc dừng tại ô GO (pos >= 40)
            PL->>PL: passGo() (+200$)
        end
        BD-->>GC: currentSquare (Vị trí mới)

        GC->>SQ: applyEffect(player)
        alt Rơi vào AssetSquare (Đất của người khác)
            SQ->>SQ: calculateRent(visitor)
            SQ->>PL: deductMoney(rent)
            SQ->>PL: owner.addMoney(rent)
        else Rơi vào CardSquare (Cơ hội / Khí vận)
            SQ->>SQ: deck.drawCard()
            SQ->>SQ: card.applyEffect(player, allPlayers, board)
        else Rơi vào TaxSquare
            SQ->>PL: deductMoney(taxAmount)
        else Rơi vào GoToJail (ô 30)
            SQ->>PL: sendToJail()
        end
    end
    GC-->>PlayerActor: Cập nhật giao diện & Kết quả lượt
```

---

## 6. Tổng Kết Các Nguyên Lý Hướng Đối Tượng (OOP Principles) Đã Áp Dụng

1. **Encapsulation (Tính Đóng Gói):**
   - Trạng thái nội tại của người chơi (`balance`, `inJail`, `consecutiveDoubles`) và ô đất (`price`, `isMortgaged`, `houseLevel`) được bảo vệ bằng access modifier `private/protected`.
   - Các hành vi biến đổi tài sản bắt buộc phải qua các phương thức nghiệp vụ hợp lệ (`deductMoney`, `addMoney`, `mortgage`, `upgrade`).

2. **Inheritance (Tính Kế Thừa):**
   - Phân cấp cây kế thừa chặt chẽ từ `Square` -> `AssetSquare` -> `PropertySquare` / `RailroadSquare` / `UtilitySquare`.
   - `Card` -> `ActionCard`.

3. **Polymorphism (Tính Đa Hình):**
   - Bàn cờ chỉ cần lưu một mảng `Square[] squares`. Khi người chơi dừng chân ở bất kỳ ô nào, `Board` chỉ cần gọi `square.applyEffect(player)`. Java Runtime tự động kích hoạt hành vi chính xác của loại ô đó mà không cần dùng `if-else` hay `switch-case` theo loại ô.

4. **Abstraction (Tính Trừu Tượng):**
   - Tách rời giao diện trừu tượng (`Square`, `AssetSquare`, `Card`, `CardEffect`) khỏi các triển khai chi tiết, giúp code dễ mở rộng thêm các ô sự kiện mới hoặc thẻ bài mới mà không làm ảnh hưởng hệ thống cũ.

5. **Single Responsibility Principle (SRP):**
   - Mỗi package chỉ giải quyết đúng một phạm vi domain (`dice` chỉ lo ngẫu nhiên và luật đổ đôi, `square` chỉ chứa luật ô đất, `card` quản lý xấp bài, `player` lưu trữ trạng thái người chơi). Tuyệt đối không để lẫn mã giao diện (UI / Console Scanner) vào logic nghiệp vụ.
