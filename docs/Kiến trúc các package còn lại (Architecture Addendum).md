# Kiến Trúc Các Package Còn Lại (Architecture Addendum)

Tài liệu bổ sung cho [`Kiến trúc hệ thống (Architecture).md`](Kiến%20tr%C3%BAc%20h%E1%BB%87%20th%E1%BB%91ng%20(Architecture).md), tập trung vào các package `board`, `player`, `dice`, `trade`, `ui` và lớp điều phối gốc `GameController`. Mô tả được đối chiếu với mã nguồn dự án; các sơ đồ thể hiện quan hệ và luồng trách nhiệm chính, không liệt kê mọi getter/setter.

---

## 1. Package `board` — Khởi tạo và truy vấn bàn cờ

`Board` tạo cấu trúc bàn cờ 40 ô và hai bộ bài dùng chung cho các ô Cơ hội/Khí vận. Package này giữ dữ liệu cấu hình của bàn cờ, cung cấp truy vấn ô và các tiện ích tra cứu nhóm màu; không điều phối lượt chơi hay xử lý giao diện.

```mermaid
classDiagram
    class Board {
        -Square[] squares
        -CardDeck chanceDeck
        -CardDeck communityChestDeck
        +Board()
        -initializeBoard() void
        +getSquare(int position) Square
        +getSquares() Square[]
        +getChanceDeck() CardDeck
        +getCommunityChestDeck() CardDeck
        +getPropertiesByColorGroup(ColorGroup group) List~PropertySquare~
        +hasColorGroup(Player player, ColorGroup group) boolean
    }
    Board --> "40" Square : khởi tạo và chứa
    Board --> "1" CardDeck : Cơ hội
    Board --> "1" CardDeck : Khí vận
    CardSquare --> CardDeck : tham chiếu bộ bài tương ứng
    Board ..> Player : truy vấn chủ sở hữu
    Board ..> ColorGroup : lọc nhóm màu
```

### Điểm nhấn thiết kế
- **Composition / khởi tạo tập trung:** constructor cấp phát mảng 40 `Square`, tạo hai deck qua `CardDeck.createChanceDeck()` và `createCommunityChestDeck()`, rồi xáo bài trước khi gắn các ô vào vị trí.
- **Một deck dùng chung cho nhiều ô cùng loại:** các ô Cơ hội cùng tham chiếu `chanceDeck`; các ô Khí vận cùng tham chiếu `communityChestDeck`. Vì vậy việc rút/hoàn trả ở một ô ảnh hưởng đúng một xấp bài xuyên suốt ván.
- **Tra cứu theo domain:** `getPropertiesByColorGroup()` và `hasColorGroup()` hỗ trợ luật sở hữu trọn bộ màu, thay vì để UI tự suy luận từ chỉ số ô.
- **Ranh giới trách nhiệm:** `Board` không xử lý di chuyển, tiền thuê, tương tác người chơi hay điều kiện thắng; các nghiệp vụ đó thuộc `Player`, `Square` và `GameController`.

---

## 2. Package `player` — Trạng thái và hành vi người chơi

`Player` là thực thể domain giữ trạng thái cá nhân trong ván: tiền, vị trí, tài sản, vé ra tù, trạng thái tù và chuỗi đổ đôi. Lớp cung cấp các phép biến đổi nghiệp vụ nền; `GameController` điều phối khi nào áp dụng chúng.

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
        +removeAsset(AssetSquare asset) boolean
        +getOwnedPropertiesByColorGroup(ColorGroup group) List~PropertySquare~
        +hasFullColorGroup(ColorGroup group) boolean
        +hasHousesInColorGroup(ColorGroup group) boolean
        +getMortgagedAssets() List~AssetSquare~
        +addOutOfJailTicket() void
        +useOutOfJailTicket() boolean
        +getNetWorth() int
        +getTotalAssetValue() int
    }
    Player "1" o-- "0..*" AssetSquare : danh sách tài sản
    Player ..> Dice : đọc kết quả đổ
    Player ..> ColorGroup : truy vấn sở hữu bộ màu
    AssetSquare --> Player : chủ sở hữu (0..1)
```

### Điểm nhấn thiết kế
- **Di chuyển vòng quanh bàn:** `move()` chuẩn hóa vị trí theo 40 ô và trao thưởng GO khi tiến qua hoặc dừng đúng ô GO. `moveTo()` phục vụ các thẻ di chuyển và nhận cờ `canPassGo` để xác định có trao thưởng hay không.
- **Tù là trạng thái domain:** `sendToJail()` đưa người chơi về vị trí 10, đặt trạng thái tù và xóa bộ đếm đổ đôi; `releaseFromJail()` giải phóng và đặt lại số lượt trong tù.
- **Luật đổ đôi:** `handleDiceRoll()` ghi tổng điểm cuối cùng, theo dõi số lần đổ đôi liên tiếp và chuyển người chơi vào tù khi đạt giới hạn.
- **Tài chính cho phép phát hiện thiếu hụt:** `deductMoney()` từ chối số tiền âm nhưng có thể khiến số dư âm; controller sau đó buộc huy động vốn hoặc tuyên bố phá sản. Đây là chủ ý để không âm thầm bỏ qua khoản nợ.
- **Truy vấn tài sản theo nhóm:** các phương thức nhóm màu/thế chấp phục vụ luật xây dựng, giao dịch và xử lý nợ.
- **Lưu ý encapsulation thực tế:** trường dữ liệu là private, nhưng một số API như `getOwnedAssets()`, `setBalance()` và `setPosition()` cho phép caller thay đổi trạng thái trực tiếp. Khi mở rộng domain, nên ưu tiên phương thức nghiệp vụ hoặc trả về bản sao/collection chỉ đọc nếu cần bảo vệ invariant chặt hơn.

---

## 3. Package `dice` — Sinh kết quả xúc xắc

`Dice` quản lý hai mặt xúc xắc, tổng điểm và bộ đếm đổ đôi liên tiếp. Lớp không biết người chơi hiện tại hoặc phải kết thúc lượt; luật áp dụng kết quả thuộc `Player`/`GameController`.

```mermaid
classDiagram
    class Dice {
        -int die1
        -int die2
        -int consecutiveDoubles
        -Random random
        +Dice()
        +Dice(Random random)
        +roll() int
        +isDouble() boolean
        +isSpeeding() boolean
        +getTotal() int
        +getDie1() int
        +getDie2() int
        +getConsecutiveDoubles() int
        +resetConsecutiveDoubles() void
        +setConsecutiveDoubles(int count) void
        +setDice(int die1, int die2) void
    }
    GameController --> Dice : điều phối tung
    Player ..> Dice : xử lý kết quả
    Dice ..> Random : lấy số ngẫu nhiên
```

### Điểm nhấn thiết kế
- **Tách ngẫu nhiên khỏi luật lượt:** `roll()` sinh hai giá trị từ 1 đến 6, cập nhật bộ đếm đổ đôi và trả tổng; việc di chuyển, ra tù hay cấp lượt thêm do tầng điều phối quyết định.
- **Có thể tiêm `Random`:** constructor nhận `Random` giúp kiểm soát nguồn ngẫu nhiên trong kiểm thử; `setDice()` hỗ trợ thiết lập kịch bản cụ thể.
- **Không đồng nhất hai bộ đếm:** `Dice` có bộ đếm đổ đôi riêng, trong khi `Player` cũng theo dõi chuỗi đổ đôi. Controller cần reset/đọc chúng đúng quy trình để tránh lệch trạng thái; ở các luồng hiện tại `Player.handleDiceRoll()` là nơi áp dụng luật Speeding.

---

## 4. Package `trade` — Đề nghị, xác thực và thực thi trao đổi

Package `trade` phân tách dữ liệu đề nghị khỏi luật kiểm tra và thao tác chuyển giao. Cả Console lẫn Swing có thể dùng chung validator/executor nên luật trao đổi không phụ thuộc giao diện.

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
        +validate(TradeOffer offer)$ TradeValidationResult
        +isAssetTradable(Player owner, AssetSquare asset)$ boolean
        -checkPropertiesTradable(Player owner, List~AssetSquare~ assets)$ String
    }
    class TradeValidationResult {
        -boolean valid
        -String errorMessage
        +isValid() boolean
        +getErrorMessage() String
        +success()$ TradeValidationResult
        +fail(String message)$ TradeValidationResult
    }
    class TradeExecutor {
        +executeTrade(TradeOffer offer)$ boolean
    }
    TradeOffer --> "1" Player : sender
    TradeOffer --> "1" Player : receiver
    TradeOffer --> "0..*" AssetSquare : offered/requested
    TradeValidator ..> TradeOffer : xác thực
    TradeValidator ..> TradeValidationResult : trả kết quả
    TradeValidator ..> Player : số dư, vé, nhóm màu
    TradeExecutor ..> TradeValidator : xác thực lại
    TradeExecutor ..> Player : chuyển tiền và vé
    TradeExecutor ..> AssetSquare : đổi chủ sở hữu
```

### Trình tự xử lý giao dịch
```mermaid
sequenceDiagram
    actor A as Người gửi
    participant UI as GameController / UI
    participant V as TradeValidator
    participant B as Người nhận
    participant E as TradeExecutor

    A->>UI: Tạo TradeOffer
    UI->>V: validate(offer)
    V-->>UI: TradeValidationResult
    alt Không hợp lệ
        UI-->>A: Hiển thị lý do từ chối
    else Hợp lệ và người nhận đồng ý
        B->>UI: Chấp nhận đề nghị
        UI->>E: executeTrade(offer)
        E->>V: validate(offer) lần cuối
        V-->>E: Kết quả xác thực
        E->>E: Chuyển tiền, vé và tài sản
        E-->>UI: Thành công/thất bại
    end
```

### Điểm nhấn thiết kế
- **DTO bất biến ở mức cấu trúc:** `TradeOffer` sao chép các danh sách đầu vào và trả về view không sửa được; số tiền/số vé âm được chuẩn hóa về 0.
- **Validation tập trung:** kiểm tra người tham gia, phá sản, giao dịch rỗng, tiền mặt, vé tù, tài sản trùng lặp, quyền sở hữu và luật không giao dịch nhóm màu đang có nhà/khách sạn.
- **Kiểm tra lại trước khi ghi:** `TradeExecutor.executeTrade()` được đồng bộ hóa và gọi validator lần cuối để tránh dựa hoàn toàn vào kết quả xác thực cũ trước khi chuyển tài sản.
- **Trạng thái thế chấp được giữ nguyên** khi tài sản đổi chủ.
- **Giới hạn của tính “atomic”:** triển khai gom các cập nhật trong một phương thức synchronized và xác thực trước khi cập nhật, nhưng không có cơ chế rollback nếu một thao tác mutation bất ngờ thất bại giữa chừng. Vì vậy “nguyên tử” ở đây là mục tiêu nghiệp vụ/đường thực thi thông thường, không phải transaction có rollback như cơ sở dữ liệu.

---

## 5. Lớp gốc `GameController` — Application Service / Facade cho game

`GameController` nằm ở package gốc `ProjectOop`. Đây là điểm điều phối dùng chung cho Console và Swing: giữ `Board`, `Dice`, danh sách người chơi và trạng thái lượt; gọi các đối tượng domain để thực thi luật; cung cấp API cấp cao cho giao diện.

```mermaid
classDiagram
    class GameController {
        -Board board
        -Dice dice
        -List~Player~ players
        -List~Player~ activePlayers
        -Player currentTurnPlayer
        -int currentPlayerIndex
        -int turnNumber
        -boolean gameOver
        +startGame() void
        +rollDiceForTurn() DiceRollPreview
        +resolveRolledDice() RollOutcome
        +advanceCurrentPlayerOneStep() boolean
        +resolveCurrentSquare() SquareOutcome
        +buyAsset(AssetSquare) ActionResult
        +upgradeProperty(PropertySquare) ActionResult
        +mortgageAsset(AssetSquare) ActionResult
        +unmortgageAsset(AssetSquare) ActionResult
        +validateTrade(TradeOffer) TradeValidationResult
        +executeTrade(TradeOffer) ActionResult
        +resolveNegativeBalance(Player, Player) boolean
        +endTurn() void
    }
    GameController *-- Board
    GameController *-- Dice
    GameController o-- "*" Player
    GameController ..> Square : phân giải kết quả ô
    GameController ..> TradeOffer : điều phối trade
    GameController ..> ActionResult : phản hồi hành động
    GameController ..> RollOutcome : kết quả tung
    GameController ..> SquareOutcome : kết quả ô cờ
    UIController --> GameController : gọi API step-by-step
```

### Hai cách chạy cùng một engine
- **Console:** `startGame()` quản lý vòng lặp đồng bộ, nhập lựa chọn, xử lý lượt bình thường/lượt tù, menu tài sản và giao dịch.
- **Swing:** các API step-by-step tách việc tung xúc xắc, giải quyết kết quả và xử lý ô thành các bước riêng. UI có thể phát animation trước/sau mỗi bước nhưng vẫn nhờ `GameController` áp dụng luật.
- **Kết quả có cấu trúc:** các record như `ActionResult`, `RollOutcome`, `SquareOutcome` và các enum outcome giúp UI nhận dữ liệu domain đã phân loại thay vì phải đọc/diễn giải chuỗi console.
- **Nợ và phá sản:** controller tập trung quy trình huy động vốn, trả nợ cho chủ nợ/ngân hàng, chuyển hoặc thu hồi tài sản và cập nhật danh sách active players.
- **Ranh giới cần giữ:** `GameController` điều phối, không thay thế trách nhiệm tính tiền thuê của `AssetSquare`, quản lý tài sản của `Player`, hay xác thực luật trade của `TradeValidator`.

---

## 6. Package `ui` — Java Swing, state machine và các View

UI được tổ chức theo hướng MVC nhẹ: `UIViewState` giữ dữ liệu phục vụ hiển thị; `UIController` nhận hành động và gọi `GameController`; các View vẽ scene/modal; `MainStagePanel` kết nối input, render và timer. UI không tự thực thi luật cốt lõi.

```mermaid
classDiagram
    class GameUI {
        +main(String[] args)$ void
    }
    class MainStagePanel {
        -UIViewState state
        -UIController controller
        -List~Hotspot~ hotspots
        +startLoop() void
        +rebuildHotspots() void
        +renderScene(Graphics2D, int, int) void
    }
    class UIViewState {
        +Phase phase
        +BoardSubState subState
        +List~PlayerProfile~ profiles
        -GameController gameController
        +getCurrentPlayer() Player
        +getBoard() Board
        +addLog(String) void
        +showBoardNotice(String) void
    }
    class UIController {
        -UIViewState state
        -SetupController setupController
        -OutcomePresenter outcomePresenter
        +tickAnimations() void
        +onRollDiceClicked() void
        +resolveLandedSquare() void
        +onEndTurn() void
        +openTradeModal() void
    }
    class SetupController {
        -UIViewState state
        +resetSetupPlayers(int) void
        +tickTurnOrderPhase() void
        +initRealGameController() void
        +enterBoardWithRealGame() void
    }
    class OutcomePresenter {
        -UIViewState state
        -AssetLoader assets
        +presentRollOutcome(RollOutcome) boolean
        +presentSquareOutcome(SquareOutcome) void
    }
    class BoardView
    class SetupSceneView
    class HudOverlayView
    class DiceOverlayView
    class AssetLoader
    class UIRenderer
    class Hotspot
    class BuyPropertyModalView
    class EventModalView
    class ManageAssetsModalView
    class ViewAllAssetsModalView
    class TradeModalView

    GameUI ..> MainStagePanel : khởi tạo cửa sổ Swing
    MainStagePanel *-- UIController
    MainStagePanel *-- UIViewState
    MainStagePanel *-- BoardView
    MainStagePanel *-- SetupSceneView
    MainStagePanel *-- HudOverlayView
    MainStagePanel *-- DiceOverlayView
    MainStagePanel *-- BuyPropertyModalView
    MainStagePanel *-- EventModalView
    MainStagePanel *-- ManageAssetsModalView
    MainStagePanel *-- ViewAllAssetsModalView
    MainStagePanel *-- TradeModalView
    UIController --> SetupController
    UIController --> OutcomePresenter
    UIController --> GameController : ủy quyền luật chơi
    OutcomePresenter --> UIViewState : cập nhật nội dung hiển thị
    BoardView --> UIViewState : đọc model hiển thị/domain
    BoardView ..> UIRenderer : dùng hàm vẽ chung
    MainStagePanel --> Hotspot : hit-test và input
    AssetLoader --> BufferedImage : tải/cache ảnh
```

### Trạng thái giao diện
- `Phase` chia luồng lớn thành `SELECT_PLAYERS`, `ROLL_TURN_ORDER`, `BOARD_PLAY`.
- `BoardSubState` mô tả trạng thái nhỏ hơn trong màn chơi, gồm chờ tung, animation xúc xắc, splash điểm, quân cờ di chuyển, các modal tài sản/giao dịch/sự kiện và kết thúc ván.
- `UIViewState` lưu dữ liệu tạm cho animation, modal, nhật ký, thông báo và draft trade. Trạng thái luật thật được truy vấn từ `GameController`; `PlayerProfile` ánh xạ thông tin trình bày (token/màu/tên) tới đối tượng `Player` tương ứng.

### Luồng input → luật → trình bày
```mermaid
sequenceDiagram
    actor User as Người chơi
    participant Stage as MainStagePanel
    participant C as UIController
    participant GC as GameController
    participant P as OutcomePresenter
    participant S as UIViewState

    User->>Stage: Click hotspot
    Stage->>C: Gọi callback hành động
    C->>GC: Gọi API nghiệp vụ (roll/resolve/buy/trade...)
    GC-->>C: Outcome / ActionResult
    C->>P: Trình bày kết quả (nếu là outcome)
    P->>S: Cập nhật modal, log, notice, substate
    C->>Stage: Báo hotspot cần dựng lại
    Stage-->>User: Render frame kế tiếp
```

### Điểm nhấn thiết kế
- **`MainStagePanel` là composition root cho scene:** dùng `javax.swing.Timer` khoảng 16 ms để tick animation, cập nhật hover của hotspot và gọi repaint; các View con đảm nhận từng vùng nội dung.
- **Hotspot thay cho logic hit-test rải rác:** mỗi hotspot gom vùng click, callback và renderer tùy chọn. Panel chuẩn hóa tọa độ chuột về hệ tọa độ logic trước khi kiểm tra.
- **`UIController` không tự đặt luật:** xử lý state/animation và chuyển hành động sang API `GameController`; `OutcomePresenter` dịch outcome thành nội dung hiển thị.
- **View theo nhiệm vụ:** `BoardView` vẽ bàn cờ/quân cờ; `SetupSceneView` trình bày chọn người chơi và phân lượt; HUD và dice overlay tách riêng; `ui.modals` chứa modal mua/nâng cấp, sự kiện, quản lý tài sản, xem tài sản và trade.
- **Tài nguyên và render dùng chung:** `AssetLoader` tìm đường dẫn, tải/cache ảnh và cache ảnh scale; `UIRenderer` cung cấp helper vẽ, font, text-wrap và format thông tin tài sản.
- **Swing Event Dispatch Thread:** khởi tạo cửa sổ trong `SwingUtilities.invokeLater`; loop timer của Swing tiếp tục cập nhật/render giao diện trên EDT.

---

## 7. Tổng hợp trách nhiệm giữa các package

| Thành phần | Trách nhiệm chính | Không nên đặt tại đây |
|---|---|---|
| `board` | Khởi tạo/truy vấn 40 ô và hai deck | Điều khiển lượt hoặc render |
| `player` | Trạng thái, di chuyển, tiền, tài sản, tù | I/O hoặc điều khiển UI |
| `dice` | Sinh hai mặt xúc xắc và thống kê đổ đôi | Chọn hành động tiếp theo của game |
| `trade` | Đóng gói, kiểm tra và thực thi đề nghị trao đổi | Tạo dialog/console menu |
| `GameController` | Điều phối lượt, luật game và API cho hai presentation | Vẽ giao diện hoặc tự thay các domain behaviors |
| `ui` | Nhận input, state hiển thị, animation và render | Tính lại luật nghiệp vụ độc lập với core |

Mục tiêu kiến trúc là để Console và Swing có thể dùng chung domain/game engine, đồng thời cho phép thay đổi cách trình bày mà không phải sao chép luật bàn cờ, xúc xắc hay giao dịch.
