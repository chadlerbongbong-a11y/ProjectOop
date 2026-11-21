# Quy ước tính trạng thái Bankrupt — Loại người chơi

> Tài liệu này định nghĩa **toàn bộ logic phá sản** sẽ được dùng trong `GameLoop` của `GameController`.
> Mọi thay đổi về luật phá sản cần cập nhật tại đây trước khi sửa code.

---

## 1. Định nghĩa phá sản

Một người chơi bị coi là **phá sản (bankrupt)** khi **không thể thanh toán một khoản nợ** (tiền thuê nhà, thuế, phạt từ thẻ bài) **sau khi đã dùng hết mọi biện pháp huy động tài sản**.

> [!IMPORTANT]
> Phá sản **không** đơn giản là `balance < 0`. Người chơi phải trải qua **bước huy động tài sản** trước khi bị loại.

---

## 2. Nguồn kích hoạt phá sản

| Nguồn nợ | Chủ nợ | Ghi chú |
|---|---|---|
| Dừng trên `AssetSquare` của người khác | Người chơi chủ sở hữu | Tiền thuê nhà/ga/tiện ích |
| Dừng trên `TaxSquare` | Ngân hàng (Bank) | Thuế thu nhập hoặc thuế xa xỉ |
| Thẻ bài `CardSquare` phạt tiền | Ngân hàng (Bank) hoặc người chơi | Tùy nội dung thẻ |

---

## 3. Trình tự xử lý khi không đủ tiền trả nợ

```
Người chơi phải trả nợ X
        │
        ▼
   balance >= X ?
   ┌──── YES ────┐
   │             │
Trả tiền       DONE
   │
  NO
   │
   ▼
Có thể thế chấp tài sản chưa thế chấp? (canMortgage)
   ┌──── YES ────┐
   │             │
Thế chấp để    Loop lại
lấy tiền       kiểm tra
   │
  NO (không còn tài sản thế chấp được)
   │
   ▼
balance + tổng_mortgage_value_còn_lại >= X ?
   ┌──── YES ────┐
   │             │
Bắt buộc thế  Trả nợ xong
chấp đủ        DONE
   │
  NO
   │
   ▼
        BANKRUPT
```

### 3.1 Bước huy động tài sản (chi tiết)

Trước khi tuyên bố phá sản, người chơi **được phép / bị yêu cầu** thực hiện theo thứ tự:

1. **Thế chấp (Mortgage)** các `AssetSquare` chưa thế chấp (`canMortgage() == true`)  
   - `PropertySquare`: chỉ thế chấp được nếu ô **không có nhà** và **không ô nào trong cùng ColorGroup có nhà**.  
   - `RailroadSquare` / `UtilitySquare`: thế chấp tự do nếu chưa thế chấp.  
   - Nhận về `getMortgageValue()` = `price / 2`.

2. *(Tương lai)* **Bán nhà / khách sạn** trước khi thế chấp đất (theo luật Monopoly gốc).

> [!NOTE]
> Ở giai đoạn hiện tại chưa có cơ chế bán nhà — bước 2 để placeholder, chỉ thực hiện bước 1.

---

## 4. Hai loại chủ nợ — xử lý khác nhau

### 4.1 Chủ nợ là **Ngân hàng (Bank)**
- Nguồn: `TaxSquare`, bảo lãnh ra tù bắt buộc ở lượt 3, hoặc thẻ phạt ngân hàng.
- Khi phá sản: toàn bộ tài sản còn lại của người chơi **trả về ngân hàng** (`owner = null`, `isMortgaged = false`, `houseLevel = 0`). *(Lộ trình mở rộng: đưa vào đấu giá công khai theo luật Hasbro).*
- `balance` đặt về `0`.
- `isBankrupt = true`.

### 4.2 Chủ nợ là **người chơi khác**
- Nguồn: `AssetSquare.applyEffect()` — tiền thuê nhà/ga/tiện ích (hoặc thẻ phạt trả cho người chơi khác).
- Khi phá sản: toàn bộ tiền còn lại **chuyển cho chủ nợ**, toàn bộ tài sản còn lại **chuyển quyền sở hữu cho chủ nợ** (giữ nguyên trạng thái thế chấp), đồng thời chuyển giao **thẻ ra tù miễn phí** (nếu có).
- `balance` đặt về `0`.
- `isBankrupt = true`.

> [!NOTE]
> `AssetSquare.applyEffect()` chỉ trừ và chuyển **tiền mặt khả dụng** sang chủ nợ khi người chơi không đủ tiền, **không tự chuyển tài sản hay set phá sản**. Phần thế chấp cưỡng chế, chuyển tài sản và `setBankrupt(true)` được xử lý tập trung tại tầng điều phối (`GameController.resolveDebtShortage()` → `declareBankruptcy()` và `GameUI.resolveDebtShortageUI()`).

---

## 5. Tính `netWorth` — tài sản ròng để kiểm tra phá sản

```
netWorth = balance
         + Σ getMortgageValue() của mọi AssetSquare thỏa canMortgage(this)
```

> `netWorth < khoản_nợ` → **không thể thoát phá sản** bằng cách thế chấp.

### Hàm đã triển khai trong `Player.java`:

```java
/**
 * Tổng tài sản có thể huy động (tiền mặt + giá trị thế chấp tối đa các tài sản hợp lệ).
 * Dùng để kiểm tra khả năng trả nợ trước khi tuyên bố phá sản.
 */
public int getNetWorth() {
    int total = this.balance;
    for (AssetSquare asset : ownedAssets) {
        if (asset.canMortgage(this)) {
            total += asset.getMortgageValue();
        }
    }
    return total;
}
```

---

## 6. Quy trình xử lý thiếu nợ (`resolveDebtShortage` — triển khai spec `checkBankruptcy`)

Sau khi `AssetSquare.applyEffect()` hoặc `TaxSquare.applyEffect()` đã trừ hết số tiền mặt hiện có của người chơi, phần còn thiếu `shortage` được truyền vào `GameController.resolveDebtShortage(debtor, shortage, creditor)`:

```java
/**
 * Giải quyết khoản nợ còn thiếu (shortage) sau khi người chơi đã dùng hết tiền mặt.
 * Triển khai đặc tả checkBankruptcy trong GameController.
 *
 * @param debtor   người chơi mắc nợ
 * @param shortage số tiền còn thiếu
 * @param creditor chủ nợ (người chơi khác hoặc null nếu là Ngân hàng)
 * @return true nếu người chơi bị loại do phá sản, false nếu thoát nợ thành công
 */
public boolean resolveDebtShortage(Player debtor, int shortage, Player creditor) {
    if (shortage <= 0) {
        return false;
    }

    // 1. Tự động thế chấp các tài sản hợp lệ (canMortgage) để gom tiền
    forceMortgageToPayDebt(debtor, shortage);

    // 2. Kiểm tra lại khả năng thanh toán sau thế chấp
    if (debtor.getBalance() >= shortage) {
        debtor.deductMoney(shortage);
        if (creditor != null) {
            creditor.addMoney(shortage);
        }
        return false; // Thoát hiểm thành công
    }

    // 3. Vẫn không đủ → tuyên bố phá sản
    declareBankruptcy(debtor, creditor);
    return true;
}
```

---

## 7. Quy trình `declareBankruptcy` trong `GameController`

```java
private void declareBankruptcy(Player debtor, Player creditor) {
    if (creditor == null) {
        // Nợ Ngân hàng: thu hồi tài sản về Bank (owner = null, isMortgaged = false, houseLevel = 0)
        returnAssetsToBank(debtor);
    } else {
        // Nợ người chơi khác: chuyển tiền còn lại + tài sản + thẻ ra tù cho chủ nợ
        creditor.addMoney(debtor.getBalance());
        transferAssets(debtor, creditor);
        while (debtor.useOutOfJailTicket()) {
            creditor.addOutOfJailTicket();
        }
    }

    debtor.deductMoney(debtor.getBalance()); // balance = 0
    debtor.setBankrupt(true);

    // Loại khỏi vòng lặp game
    activePlayers.remove(debtor);
}
```

---

## 8. Điều kiện kết thúc game (`GameLoop`)

```
Vòng lặp chính kết thúc khi:
  activePlayers.size() <= 1
    → người còn lại là WINNER (nếu empty thì hòa)

Hoặc (mở rộng tương lai):
  đạt giới hạn số vòng (nếu có thời gian giới hạn)
    → so sánh netWorth để xác định người thắng
```

---

## 9. Trạng thái `isBankrupt` trong code hiện tại

| File | Trạng thái | Ghi chú |
|---|---|---|
| `Player.java` | ✅ Đã hoàn chỉnh | Đầy đủ `isBankrupt`, getter/setter và `getNetWorth()` |
| `AssetSquare.applyEffect()` | ✅ Đã dọn sạch `setBankrupt` | Chỉ chuyển tạm số dư khả dụng cho chủ, phần thiếu do tầng điều phối xử lý |
| `TaxSquare.applyEffect()` | ✅ Đã dọn sạch `setBankrupt` | Trừ tối đa tiền mặt hiện có, phần thiếu do tầng điều phối xử lý |
| `CardDeck` (thẻ tương tác nhiều người) | ✅ Dùng `!other.isBankrupt()` | Chỉ đọc cờ để lọc người chơi còn sống, không tự set |
| `TradeValidator` | ✅ Dùng `isBankrupt()` | Chặn người chơi đã phá sản tham gia giao dịch |
| `GameController.java` | ✅ Đã implement đầy đủ | Triển khai `resolveDebtShortage()`, `forceMortgageToPayDebt()`, `declareBankruptcy()`, `returnAssetsToBank()`, `transferAssets()` |
| `ui/GameUI.java` | ✅ Đã đồng bộ | Xử lý qua `resolveDebtShortageUI()` theo đúng quy trình `GameController` (và kiểm tra `activeNonBankruptCount() <= 1`) |

> [!NOTE]
> `setBankrupt(true)` **tuyệt đối không** được gọi trong Core Domain (`Player`, `Board`, `Square`, `Card`, `trade`). Chỉ tầng điều phối (`GameController.declareBankruptcy()` ở Console và `GameUI.resolveDebtShortageUI()` ở Swing UI) được phép kích hoạt trạng thái này; mọi lớp khác chỉ đọc `isBankrupt()`.

---

## 10. Checklist implement `GameController` & Mở rộng

- [x] Thêm hàm `getNetWorth()` vào `Player`
- [x] Thêm hàm `forceMortgageToPayDebt(Player, int)` vào `GameController`
- [x] Thêm hàm `returnAssetsToBank(Player)` vào `GameController`
- [x] Thêm hàm `transferAssets(Player debtor, Player creditor)` vào `GameController`
- [x] Thêm hàm `resolveDebtShortage(Player, int, Player)` (spec `checkBankruptcy`) vào `GameController`
- [x] Thêm hàm `declareBankruptcy(Player, Player)` vào `GameController`
- [x] Duy trì `List<Player> activePlayers` trong `GameController`
- [x] Vòng `while (!gameOver && activePlayers.size() > 1)` là vòng lặp chính
- [x] ~~Xóa logic bankrupt tạm trong `AssetSquare.applyEffect()`~~ ✅ done
- [x] ~~Xóa logic bankrupt tạm trong `TaxSquare.applyEffect()`~~ ✅ done
- [ ] (Mở rộng tương lai) Tự động bán nhà/khách sạn trước khi thế chấp tài sản theo luật Monopoly gốc (khi có `sellHouse()`)
