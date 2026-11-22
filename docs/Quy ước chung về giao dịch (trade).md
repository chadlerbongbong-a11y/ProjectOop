# Quy Ước Chung Về Tính Năng Giao Dịch (Trade / Deal) - Cờ Tỷ Phú

> **Tài liệu đặc tả kỹ thuật & luật chơi** cho tính năng Giao Dịch (Trading System) trong dự án **Monopoly Core Engine**.  
> Được thiết kế chuẩn hóa theo **Luật Cờ Tỷ Phú gốc (Hasbro / Parker Brothers)** và tích hợp liền mạch vào kiến trúc Hướng đối tượng (OOP) hiện tại của dự án.

---

## 1. Đánh Giá Tính Phù Hợp Của Tính Năng Giao Dịch (Trade)

### 1.1. Về Mặt Trải Nghiệm & Bản Chất Trò Chơi (Game Design)
- **Linh hồn của Cờ Tỷ Phú:** Monopoly bản chất là một trò chơi thương lượng và đàm phán bất động sản. Nếu không có giao dịch, trò chơi 100% phụ thuộc vào xúc xắc ngẫu nhiên để một người chơi thu thập đủ bộ màu (`ColorGroup`).
- **Thực tế ván chơi:** Khi có từ 3 đến 6 người chơi, xác suất một người tự đi vào và mua trọn vẹn cả 3 ô của một nhóm màu là cực kỳ thấp. Các ô đất sẽ bị phân tán rải rác giữa các người chơi. Giao dịch chính là cơ chế cốt lõi phá vỡ thế bế tắc (stalemate), tạo động lực cạnh tranh, hình thành liên minh và thúc đẩy trò chơi đi đến hồi kết.

### 1.2. Về Mặt Kiến Trúc Kỹ Thuật (Architecture Compatibility)
Dự án hiện tại đã xây dựng nền tảng hướng đối tượng rất chặt chẽ, tạo điều kiện thuận lợi 100% để bổ sung tính năng giao dịch mà không phá vỡ logic cũ:
- **`Player`:** Đã đóng gói sẵn danh sách tài sản `ownedAssets`, số dư `balance`, vé ra tù `outOfJailFreeTickets`, cùng các phương thức thao tác an toàn `addAsset()`, `removeAsset()`, `addMoney()`, `deductMoney()`, `useOutOfJailTicket()`, `addOutOfJailTicket()`.
- **`AssetSquare` & `PropertySquare`:** Đã có thuộc tính `owner`, cơ chế thế chấp `isMortgaged`, thuộc tính nhóm màu `ColorGroup`, và theo dõi cấp công trình `houseLevel` (0-5).
- **`GameController`:** Đã có sẵn điểm mở rộng lý tưởng: Menu hành động chủ động (`handleActiveActionsMenu()`) ở cuối mỗi lượt chơi. Đây chính là nơi tự nhiên nhất để bổ sung tùy chọn `[4] Thương lượng / Giao dịch (Trade)`.
- **`RULES.md`:** Tại Mục 4 đã có định hướng nguyên lý: *"Các người chơi có thể tự do thương lượng đổi đất, tiền mặt hoặc thẻ ra tù với nhau bất kỳ lúc nào giữa các lượt đi. Không được giao dịch ô đất nếu trên bộ màu đó vẫn còn nhà"*.

> [!IMPORTANT]
> **Kết luận đánh giá:** Tính năng Giao Dịch (Trade) là **HOÀN TOÀN PHÙ HỢP, CẦN THIẾT VÀ KHẢ THI CAO** cho dự án Cờ Tỷ Phú hiện tại.

---

## 2. Quy Tắc Giao Dịch Phỏng Theo Luật Game Gốc (Official Monopoly Rules)

Hệ thống giao dịch tuân thủ nghiêm ngặt các quy định quốc tế của Monopoly:

### 2.1. Đối Tượng Tham Gia & Thời Điểm Giao Dịch
- **Người tham gia:** Bất kỳ 2 người chơi nào chưa bị loại (`!isBankrupt()`).
- **Người chơi đang ở tù (`inJail == true`):** **VẪN ĐƯỢC PHÉP GIAO DỊCH**. Theo luật Monopoly chính thống, người ở trong tù bị tước quyền di chuyển nhưng vẫn giữ đầy đủ quyền thương mại, thu tiền thuê và mua bán tài sản.
- **Thời điểm diễn ra:**
  - *Luật gốc:* Có thể diễn ra bất kỳ lúc nào giữa các lượt đi hoặc trong lượt của một người chơi.
  - *Quy ước trên Console/Engine:* Người chơi đang trong lượt đi kích hoạt giao dịch thông qua **Menu Hành Động Chủ Động** trước khi kết thúc lượt. Người khởi xướng (Sender) gửi đề nghị cho Người nhận (Receiver), Receiver phản hồi (Đồng ý / Từ chối).

---

### 2.2. Các Loại Tài Sản Được Phép Trao Đổi (Tradable Items)

| Loại tài sản | Được giao dịch? | Điều kiện & Quy tắc kèm theo |
|:---|:---:|:---|
| **💵 Tiền mặt (Cash)** | ✅ Có | Số tiền nguyên dương, không vượt quá số dư hiện có của người đưa ra. |
| **🏠 Bất động sản chưa xây nhà (`PropertySquare`)** | ✅ Có | **TẤT CẢ** các ô đất trong cùng nhóm màu (`ColorGroup`) phải **không có nhà** (`houseLevel == 0`). |
| **🚂 Ô Nhà Ga (`RailroadSquare`)** | ✅ Có | Chuyển nhượng tự do nếu thuộc quyền sở hữu hợp pháp. |
| **⚡ Ô Tiện Ích (`UtilitySquare`)** | ✅ Có | Chuyển nhượng tự do nếu thuộc quyền sở hữu hợp pháp. |
| **🏷️ Bất động sản đang thế chấp (`isMortgaged`)** | ✅ Có | Được phép chuyển nhượng! (Xem chi tiết xử lý ở §2.4). |
| **🎫 Thẻ Ra Tù Miễn Phí (`Get Out of Jail Free`)** | ✅ Có | Có thể mua bán với giá thỏa thuận tùy ý (gồm thẻ Chance và Community Chest). |

---

### 2.3. Các Điều Cấm Tuyệt Đối (Illegal / Forbidden Trades)

Theo luật chính thức của giải đấu Monopoly:
1. ❌ **Cấm giao dịch đất khi nhóm màu còn công trình:** Nếu bất kỳ ô nào trong cùng `ColorGroup` có nhà hoặc khách sạn, **không một ô nào trong bộ màu đó được phép mua bán hoặc chuyển nhượng**. Người chơi muốn bán đất bắt buộc phải bán toàn bộ nhà trên cả bộ màu về cho Ngân hàng trước với giá 50% `houseCost`.
2. ❌ **Cấm giao dịch nhà hoặc khách sạn riêng lẻ:** Công trình chỉ có thể mua từ Ngân hàng và bán lại cho Ngân hàng, không bao giờ được chuyển nhượng giữa người chơi với nhau.
3. ❌ **Cấm cho vay nợ cá nhân (No Player Loans):** Người chơi không được vay mượn tiền của nhau. Chỉ có Ngân hàng mới có quyền cấp vốn thông qua thế chấp đất.
4. ❌ **Cấm cam kết tương lai & miễn tiền thuê (No Rent Immunity / Futures):** Không được đưa ra các thỏa thuận như *"Tôi đổi ô này lấy ô kia, đổi lại sau này bạn dừng vào đất tôi sẽ không thu tiền thuê"* hoặc *"Chia 50% tiền thuê trong tương lai"*. Mọi giao dịch phải hoàn tất dứt điểm bằng tài sản hữu hình ngay tại thời điểm thực hiện.
5. ❌ **Cấm giao dịch khống / giao dịch 0 giá trị:** Gói giao dịch phải có ít nhất một tài sản (tiền, đất, thẻ) được trao đổi từ một trong hai phía.

---

### 2.4. Xử Lý Bất Động Sản Đang Thế Chấp Khi Giao Dịch

Trong luật Monopoly gốc, việc chuyển nhượng đất đang thế chấp có 2 quy chuẩn. Đối với dự án của chúng ta:

```
Tài sản đang thế chấp được chuyển giao:
  Chủ cũ ──(Chuyển nhượng)──► Chủ mới (nhận đất đang thế chấp)
                                 │
                 ┌───────────────┴───────────────┐
                 ▼                               ▼
       [Lựa chọn 1: Chuộc ngay]         [Lựa chọn 2: Giữ thế chấp]
       Trả: Tiền thế chấp + 10% phí     Chỉ trả ngay: 10% phí chuyển nhượng
       Đất trở về bình thường           Đất tiếp tục bị thế chấp, sau này chuộc
                                        sẽ trả lại: Tiền thế chấp + 10% phí nữa
```

> [!TIP]
> **Quy ước triển khai chuẩn hóa cho Engine:**
> - **Phương án cơ bản (Khuyến nghị cho Phase 1):** Người nhận đất kế thừa nguyên trạng trạng thái `isMortgaged = true`. Người nhận có thể chủ động chuộc lại bất kỳ lúc nào trong lượt của mình qua hàm `unmortgage()` đã có sẵn với chi phí `getUnmortgageCost() = mortgageValue * 1.1`.
> - **Phương án mở rộng (Chuẩn Hasbro):** Yêu cầu người nhận trả ngay 10% phí thế chấp cho Ngân hàng tại thời điểm chuyển giao giao dịch.

---

## 3. Thiết Kế Hướng Đối Tượng (OOP Design)

Để tuân thủ các nguyên lý SOLID, toàn bộ logic giao dịch được đóng gói thành các đối tượng độc lập, tuyệt đối không viết chung lẫn lộn vào Console I/O.

### 3.1. Sơ Đồ Lớp (Class Diagram)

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

    TradeValidator ..> TradeOffer : Kiểm tra
    TradeValidator ..> TradeValidationResult : Trả về kết quả
    TradeValidator ..> Player : Kiểm tra hasHousesInColorGroup()
    TradeExecutor ..> TradeOffer : Thực thi giao dịch (Atomic)
    TradeExecutor ..> Player : Chuyển tiền & Thẻ
    TradeExecutor ..> AssetSquare : Chuyển quyền sở hữu
```

---

### 3.2. Cấu Trúc Chi Tiết Các Lớp

#### A. Lớp `TradeOffer.java`
Đóng gói trọn vẹn thông điệp của một lời đề nghị giao dịch:
```java
package ProjectOop.trade;

import ProjectOop.player.Player;
import ProjectOop.square.AssetSquare;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

public class TradeOffer {
    private final Player sender;
    private final Player receiver;

    // Phía Sender đưa ra
    private final int offeredCash;
    private final List<AssetSquare> offeredProperties;
    private final int offeredJailCards;

    // Phía Sender yêu cầu Receiver trao lại
    private final int requestedCash;
    private final List<AssetSquare> requestedProperties;
    private final int requestedJailCards;

    public TradeOffer(Player sender, Player receiver,
                      int offeredCash, List<AssetSquare> offeredProperties, int offeredJailCards,
                      int requestedCash, List<AssetSquare> requestedProperties, int requestedJailCards) {
        this.sender = sender;
        this.receiver = receiver;
        this.offeredCash = Math.max(0, offeredCash);
        this.offeredProperties = offeredProperties != null ? new ArrayList<>(offeredProperties) : new ArrayList<>();
        this.offeredJailCards = Math.max(0, offeredJailCards);

        this.requestedCash = Math.max(0, requestedCash);
        this.requestedProperties = requestedProperties != null ? new ArrayList<>(requestedProperties) : new ArrayList<>();
        this.requestedJailCards = Math.max(0, requestedJailCards);
    }

    public boolean isEmpty() {
        return offeredCash == 0 && offeredProperties.isEmpty() && offeredJailCards == 0
            && requestedCash == 0 && requestedProperties.isEmpty() && requestedJailCards == 0;
    }

    // Getters...
}
```

#### B. Lớp `TradeValidator.java`
Chịu trách nhiệm kiểm tra tính hợp lệ nghiệp vụ (bao gồm chống trùng lặp tài sản bằng `HashSet` và kiểm tra điều kiện nhóm màu qua `owner.hasHousesInColorGroup(...)`) trước khi đề nghị được gửi đến đối phương:
```java
public class TradeValidator {

    public static TradeValidationResult validate(TradeOffer offer) {
        if (offer == null) return TradeValidationResult.fail("Giao dịch không tồn tại.");

        Player sender = offer.getSender();
        Player receiver = offer.getReceiver();

        if (sender == null || receiver == null) {
            return TradeValidationResult.fail("Người tham gia giao dịch không hợp lệ.");
        }
        if (sender == receiver) {
            return TradeValidationResult.fail("Không thể tự giao dịch với chính mình.");
        }
        if (sender.isBankrupt() || receiver.isBankrupt()) {
            return TradeValidationResult.fail("Người chơi đã phá sản không thể tham gia giao dịch.");
        }
        if (offer.isEmpty()) {
            return TradeValidationResult.fail("Giao dịch rỗng: Phải có ít nhất một tài sản (tiền, đất, thẻ tù) được trao đổi.");
        }

        // 1. Kiểm tra tiền mặt
        if (sender.getBalance() < offer.getOfferedCash()) {
            return TradeValidationResult.fail(sender.getName() + " không đủ tiền mặt...");
        }
        if (receiver.getBalance() < offer.getRequestedCash()) {
            return TradeValidationResult.fail(receiver.getName() + " không đủ tiền mặt...");
        }

        // 2. Kiểm tra thẻ ra tù
        if (sender.getOutOfJailTicket() < offer.getOfferedJailCards()) {
            return TradeValidationResult.fail(sender.getName() + " không đủ vé ra tù...");
        }
        if (receiver.getOutOfJailTicket() < offer.getRequestedJailCards()) {
            return TradeValidationResult.fail(receiver.getName() + " không đủ vé ra tù...");
        }

        // 3. Kiểm tra trùng lặp tài sản (trong cùng 1 bên hoặc ở cả 2 bên)
        Set<AssetSquare> offeredSet = new HashSet<>(offer.getOfferedProperties());
        if (offeredSet.size() != offer.getOfferedProperties().size()) {
            return TradeValidationResult.fail("Danh sách tài sản đưa ra bị trùng lặp.");
        }
        Set<AssetSquare> requestedSet = new HashSet<>(offer.getRequestedProperties());
        if (requestedSet.size() != offer.getRequestedProperties().size()) {
            return TradeValidationResult.fail("Danh sách tài sản yêu cầu bị trùng lặp.");
        }
        for (AssetSquare asset : offeredSet) {
            if (requestedSet.contains(asset)) {
                return TradeValidationResult.fail("Tài sản \"" + asset.getName() + "\" xuất hiện ở cả hai bên trao đổi.");
            }
        }

        // 4. Kiểm tra quyền sở hữu & luật nhà của bên Sender và Receiver
        String senderPropErr = checkPropertiesTradable(sender, offer.getOfferedProperties());
        if (senderPropErr != null) return TradeValidationResult.fail(senderPropErr);

        String receiverPropErr = checkPropertiesTradable(receiver, offer.getRequestedProperties());
        if (receiverPropErr != null) return TradeValidationResult.fail(receiverPropErr);

        return TradeValidationResult.success();
    }

    public static boolean isAssetTradable(Player owner, AssetSquare asset) {
        if (owner == null || asset == null || asset.getOwner() != owner) {
            return false;
        }
        if (asset instanceof PropertySquare prop) {
            if (prop.getColorGroup() != null && owner.hasHousesInColorGroup(prop.getColorGroup())) {
                return false;
            }
        }
        return true;
    }

    private static String checkPropertiesTradable(Player owner, List<AssetSquare> properties) {
        for (AssetSquare asset : properties) {
            if (asset.getOwner() != owner) {
                return owner.getName() + " không sở hữu ô \"" + asset.getName() + "\"!";
            }
            if (asset instanceof PropertySquare prop) {
                if (prop.getColorGroup() != null && owner.hasHousesInColorGroup(prop.getColorGroup())) {
                    return "Không thể giao dịch ô \"" + prop.getName()
                            + "\" vì nhóm màu " + prop.getColorGroup().getDisplayName()
                            + " đang có nhà/khách sạn! (Bắt buộc phải bán hết nhà về Ngân hàng trước).";
                }
            }
        }
        return null;
    }
}
```

#### C. Lớp `TradeExecutor.java` (Thực Thi Giao Dịch Nguyên Tử - Atomic Transaction)
Đảm bảo chuyển giao tài sản toàn vẹn (hoặc hoàn tất 100%, hoặc không thay đổi gì nếu có lỗi):
```java
public class TradeExecutor {

    public static synchronized boolean executeTrade(TradeOffer offer) {
        // Kiểm tra lại lần cuối trước khi ghi đè trạng thái
        TradeValidationResult check = TradeValidator.validate(offer);
        if (!check.isValid()) {
            return false;
        }

        Player sender = offer.getSender();
        Player receiver = offer.getReceiver();

        // 1. Chuyển tiền mặt
        if (offer.getOfferedCash() > 0) {
            sender.deductMoney(offer.getOfferedCash());
            receiver.addMoney(offer.getOfferedCash());
        }
        if (offer.getRequestedCash() > 0) {
            receiver.deductMoney(offer.getRequestedCash());
            sender.addMoney(offer.getRequestedCash());
        }

        // 2. Chuyển thẻ ra tù
        for (int i = 0; i < offer.getOfferedJailCards(); i++) {
            if (sender.useOutOfJailTicket()) {
                receiver.addOutOfJailTicket();
            }
        }
        for (int i = 0; i < offer.getRequestedJailCards(); i++) {
            if (receiver.useOutOfJailTicket()) {
                sender.addOutOfJailTicket();
            }
        }

        // 3. Chuyển giao bất động sản từ Sender -> Receiver
        for (AssetSquare asset : offer.getOfferedProperties()) {
            sender.removeAsset(asset);
            asset.setOwner(receiver);
            receiver.addAsset(asset);
        }

        // 4. Chuyển giao bất động sản từ Receiver -> Sender
        for (AssetSquare asset : offer.getRequestedProperties()) {
            receiver.removeAsset(asset);
            asset.setOwner(sender);
            sender.addAsset(asset);
        }

        return true;
    }
}
```

---

## 4. Luồng Thực Thi Giao Dịch (Sequence Diagram & Console Flow)

### 4.1. Sơ Đồ Tuần Tự (Sequence Diagram)

```mermaid
sequenceDiagram
    autonumber
    actor PlayerA as "Player A (Đang lượt)"
    participant GC as GameController
    participant TV as TradeValidator
    actor PlayerB as "Player B (Đối tác)"
    participant TE as TradeExecutor

    PlayerA->>GC: Chọn [4] Thương lượng / Giao dịch (Trade)
    GC->>PlayerA: Hiển thị danh sách người chơi còn lại
    PlayerA->>GC: Chọn Player B
    
    GC->>PlayerA: Nhập tài sản đưa ra (Tiền, Ô đất, Thẻ tù)
    GC->>PlayerA: Nhập tài sản yêu cầu từ B (Tiền, Ô đất, Thẻ tù)
    
    GC->>TV: validate(tradeOffer)
    alt Đề nghị không hợp lệ
        TV-->>GC: Lỗi (Ví dụ: nhóm màu đang có nhà, không đủ tiền)
        GC-->>PlayerA: Thông báo lỗi & Hủy giao dịch
    else Đề nghị hợp lệ
        TV-->>GC: Hợp lệ (Valid)
        GC->>PlayerB: 🔔 Hiển thị toàn bộ chi tiết đề nghị giao dịch từ Player A
        GC->>PlayerB: Hỏi: [1] Chấp thuận (Accept) / [2] Từ chối (Decline)
        alt Player B từ chối
            PlayerB->>GC: Chọn [2] Từ chối
            GC-->>PlayerA: "Player B đã từ chối đề nghị giao dịch."
        else Player B chấp thuận
            PlayerB->>GC: Chọn [1] Đồng ý
            GC->>TE: executeTrade(tradeOffer)
            TE-->>GC: Giao dịch thành công (Atomic swap done)
            GC-->>PlayerA: 🎉 Thông báo giao dịch thành công & cập nhật tài sản
            GC-->>PlayerB: 🎉 Thông báo giao dịch thành công & cập nhật tài sản
        end
    end
```

---

### 4.2. Kịch Bản Giao Diện Console (Đã tích hợp trong `GameController`)

> [!NOTE]
> Ngoài luồng Console bên dưới, tính năng giao dịch cũng đã có giao diện trực quan **`MODAL_TRADE`** trong [`ui/GameUI.java`](../ui/GameUI.java), cho phép hai người chơi chọn đối tác, kéo thả/chọn tài sản, tiền mặt, thẻ ra tù và xác nhận hoán đổi thông qua `TradeValidator` & `TradeExecutor`.

```text
🛠️  --- MENU HÀNH ĐỘNG (Nam | 💰 $650) ---
  [1] Kết thúc lượt
  [2] Nâng cấp nhà (Xây nhà / Khách sạn)
  [3] Quản lý Thế chấp / Chuộc lại đất
  [4] Thương lượng & Giao dịch (Trade)
Nhập lựa chọn (1-4): 4

🤝 --- BẮT ĐẦU GIAO DỊCH (TRADE) ---
Chọn người bạn muốn giao dịch cùng:
  [1] Bình (💰 $800 | 🏠 3 tài sản | 🎫 1 vé tù)
  [2] Cường (💰 $350 | 🏠 2 tài sản | 🎫 0 vé tù)
  [0] Quay lại menu
Nhập lựa chọn: 1

--- [BƯỚC 1: TÀI SẢN BẠN ĐƯA RA (NAM)] ---
1. Tiền mặt muốn đưa ra (Tối đa $650, nhập 0 nếu không đưa tiền): 200
2. Chọn ô đất bạn muốn đổi (Nhập các số thứ tự cách nhau bởi dấu phẩy, hoặc 0 nếu không đổi đất):
   [1] Ga Lào Cai (Giá trị $200)
   [2] Hà Nội (Đang thế chấp)
   Lựa chọn: 1
3. Số vé ra tù muốn kèm theo (Hiện có 0): 0

--- [BƯỚC 2: TÀI SẢN BẠN YÊU CẦU TỪ BÌNH] ---
1. Tiền mặt yêu cầu (Tối đa $800, nhập 0 nếu không yêu cầu): 0
2. Chọn ô đất muốn nhận từ Bình:
   [1] Huế (Nhóm Nâu)
   [2] Công ty Điện Lực (Tiện ích)
   Lựa chọn: 1
3. Số vé ra tù yêu cầu (Hiện có 1): 0

📋 --- TÓM TẮT ĐỀ NGHỊ GIAO DỊCH ---
Nam đưa ra:    💰 $200 + 🏠 [Ga Lào Cai]
Yêu cầu Bình:  🏠 [Huế]

Đang chuyển quyền điều khiển cho Bình xem xét...
--------------------------------------------------
🔔 [LƯỢT PHẢN HỒI CỦA BÌNH]
Nam gửi cho bạn lời đề nghị giao dịch trên!
Bạn có chấp thuận lời đề nghị này không?
  [1] Đồng ý (Accept)
  [2] Từ chối (Decline)
Lựa chọn (1-2): 1

✅ GIAO DỊCH THÀNH CÔNG RỰC RỠ!
  • Nam đã nhận: [Huế]
  • Bình đã nhận: $200 và [Ga Lào Cai]
```

---

## 5. Các Ca Biên Cần Kiểm Thử (Edge Cases & Corner Cases)

Khi cài đặt mã nguồn cho tính năng Trade, các test case sau bắt buộc phải được kiểm thử đầy đủ:

1. **Test kiểm tra bộ màu có nhà:**
   - Người chơi A sở hữu trọn bộ màu Xanh Lá (3 ô). Một trong 3 ô đã xây 1 nhà.
   - Thử nghiệm: A muốn đem 1 ô trống bất kỳ trong bộ Xanh Lá đi đổi lấy tiền của B.
   - *Kết quả mong đợi:* `TradeValidator` trả về `false`, báo lỗi bắt buộc phải bán hết nhà trước.

2. **Test chuyển nhượng đất đang thế chấp:**
   - Người chơi A có ô đất `isMortgaged = true`. A đổi ô này cho B.
   - *Kết quả mong đợi:* Giao dịch thành công, quyền sở hữu chuyển sang B, ô đất vẫn ở trạng thái `isMortgaged = true`. B có thể trả tiền chuộc sau đó.

3. **Test chuyển giao vé ra tù (`outOfJailFreeTickets`):**
   - A đổi 1 vé ra tù lấy $100 của B.
   - *Kết quả mong đợi:* Vé của A giảm 1, vé của B tăng 1, tiền của A tăng $100, tiền của B giảm $100.

4. **Test số dư không đủ khi thực thi:**
   - A thỏa thuận đưa $300 cho B, nhưng số dư hiện tại của A chỉ có $250.
   - *Kết quả mong đợi:* Bị từ chối ngay ở bước `validate()`.

5. **Test người chơi trong tù tham gia trade:**
   - A đang ở tù (`inJail == true`). A thực hiện đổi đất với B.
   - *Kết quả mong đợi:* Hoàn toàn hợp lệ, không bị chặn bởi trạng thái tù.

6. **Test giao dịch một chiều (Gifting / Trợ cấp):**
   - A đưa cho B $100 và không đòi hỏi gì (hoặc A tặng B 1 ô đất).
   - *Kết quả mong đợi:* Hợp lệ (miễn là không rỗng cả 2 đầu).

---

## 6. Lộ Trình Triển Khai (Implementation Roadmap)

| Giai đoạn | Nhiệm vụ kỹ thuật | Các file tác động | Trạng thái |
|:---|:---|:---|:---:|
| **P1. Tài liệu & Đặc tả** | Soạn thảo quy ước & luật chuẩn Monopoly | `docs/Quy ước chung về giao dịch (trade).md` | ✅ Đã hoàn thành |
| **P2. Thiết kế Domain Model** | Tạo `TradeOffer`, `TradeValidator`, `TradeValidationResult`, `TradeExecutor` | Package `ProjectOop.trade` (`trade/*.java`) | ✅ Đã hoàn thành |
| **P3. Helper Methods trong Domain** | Kiểm tra bộ màu có nhà (`hasHousesInColorGroup`), lọc tài sản giao dịch (`isAssetTradable`) | `Player.java`, `TradeValidator.java` | ✅ Đã hoàn thành |
| **P4. Tích hợp GameController** | Bổ sung mục `[4]` trong `handleActiveActionsMenu()` và luồng nhập liệu Console (`handleTradeMenu`) | `GameController.java` | ✅ Đã hoàn thành |
| **P5. Tích hợp Giao diện Swing** | Màn hình thương lượng trực quan `MODAL_TRADE` gọi trực tiếp `TradeValidator` & `TradeExecutor` | `ui/GameUI.java` | ✅ Đã hoàn thành |
| **P6. Bộ Test Tự Động** | Kiểm thử các kịch bản biên (`.gitignore` hiện đang bỏ qua file `Test*.java` cục bộ; dự kiến chuẩn hóa JUnit) | `TestTradeSystem.java` (local) | 🔄 Kiểm thử cục bộ / Dự kiến chuẩn hóa JUnit |
