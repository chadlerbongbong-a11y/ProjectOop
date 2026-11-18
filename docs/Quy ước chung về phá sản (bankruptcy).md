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
- Nguồn: `TaxSquare`, thẻ phạt ngân hàng.
- Khi phá sản: toàn bộ tài sản còn lại của người chơi **trả về ngân hàng** (hủy owner, reset về unowned).
- `balance` đặt về `0`.
- `isBankrupt = true`.

### 4.2 Chủ nợ là **người chơi khác**
- Nguồn: `AssetSquare.applyEffect()` — tiền thuê nhà.
- Khi phá sản: toàn bộ tiền còn lại **chuyển cho chủ nợ**, toàn bộ tài sản còn lại **chuyển quyền sở hữu cho chủ nợ** (không qua đấu giá).
- `balance` đặt về `0`.
- `isBankrupt = true`.

> [!WARNING]
> `AssetSquare.applyEffect()` hiện chỉ chuyển **tiền** (số dư còn lại) sang chủ nợ khi người chơi không đủ tiền, **chưa chuyển tài sản**. Việc chuyển tài sản đầy đủ sẽ do `GameController.declareBankruptcy()` → `transferAssets()` xử lý.

---

## 5. Tính `netWorth` — tài sản ròng để kiểm tra phá sản

```
netWorth = balance
         + Σ getMortgageValue() của mọi AssetSquare chưa thế chấp
```

> `netWorth < khoản_nợ` → **không thể thoát phá sản**.

### Hàm đề xuất thêm vào `Player`

```java
/**
 * Tổng tài sản có thể huy động (tiền mặt + giá trị thế chấp tối đa).
 * Dùng để kiểm tra khả năng trả nợ trước khi tuyên bố phá sản.
 */
public int getNetWorth() {
    int total = this.balance;
    for (AssetSquare asset : ownedAssets) {
        if (!asset.isMortgaged()) {
            total += asset.getMortgageValue();
        }
    }
    return total;
}
```

---

## 6. Quy trình `checkBankruptcy` trong `GameLoop`

```java
/**
 * Gọi ngay sau khi người chơi nhận khoản nợ (thuê nhà, thuế, v.v.).
 * Trả về true nếu người chơi bị loại (phá sản).
 *
 * @param debtor   người chơi mắc nợ
 * @param amount   khoản nợ cần trả
 * @param creditor null = Ngân hàng, non-null = người chơi chủ nợ
 */
boolean checkBankruptcy(Player debtor, int amount, Player creditor) {
    // 1. Còn đủ tiền mặt → trả luôn, không phá sản
    if (debtor.deductMoney(amount)) return false;

    // 2. Thế chấp tài sản để huy động thêm tiền
    forceMortgageToPayDebt(debtor, amount - debtor.getBalance());

    // 3. Kiểm tra lại sau thế chấp
    if (debtor.deductMoney(amount)) return false;

    // 4. Vẫn không đủ → tuyên bố phá sản
    declareBankruptcy(debtor, creditor);
    return true;
}
```

---

## 7. Quy trình `declareBankruptcy` trong `GameLoop`

```java
void declareBankruptcy(Player debtor, Player creditor) {
    if (creditor == null) {
        // Nợ Ngân hàng: trả tiền còn lại cho Bank, hủy tài sản
        returnAssetsToBank(debtor);
    } else {
        // Nợ người chơi khác: chuyển tiền + tài sản cho chủ nợ
        creditor.addMoney(debtor.getBalance());
        transferAssets(debtor, creditor);
    }

    debtor.addMoney(-debtor.getBalance()); // balance = 0
    debtor.setBankrupt(true);

    // Loại khỏi vòng lặp game
    activePlayers.remove(debtor);
}
```

---

## 8. Điều kiện kết thúc game (`GameLoop`)

```
Vòng lặp chính kết thúc khi:
  activePlayers.size() == 1
    → người còn lại là WINNER

Hoặc:
  đạt giới hạn số vòng (nếu có thời gian giới hạn)
    → so sánh netWorth để xác định người thắng
```

---

## 9. Trạng thái `isBankrupt` trong code hiện tại

| File | Trạng thái | Ghi chú |
|---|---|---|
| `Player.java` | ✅ field `isBankrupt`, getter/setter đầy đủ | Sẵn sàng dùng |
| `AssetSquare.applyEffect()` | ✅ **đã dọn** — không còn `setBankrupt` | Chuyển tạm số dư cho chủ, `GameController` xử lý phần còn lại |
| `TaxSquare.applyEffect()` | ✅ **đã dọn** — không còn `setBankrupt` | Deduct tối đa có thể, `GameController` xử lý phần còn lại |
| `CardDeck` (thẻ tương tác nhiều người) | ✅ dùng `!other.isBankrupt()` để lọc người chơi còn sống | Đúng — chỉ đọc flag, không set |
| `GameController` / `GameLoop` | ❌ chưa implement | 🔲 cần implement theo spec §6–7 |

> [!NOTE]
> `setBankrupt(true)` **chỉ được gọi duy nhất** từ `GameController.declareBankruptcy()`.
> Tất cả file khác chỉ được **đọc** `isBankrupt()` để lọc người chơi, không được set.

---

## 10. Checklist implement `GameLoop`

- [ ] Thêm hàm `getNetWorth()` vào `Player`
- [ ] Thêm hàm `forceMortgageToPayDebt(Player, int)` vào `GameController`
- [ ] Thêm hàm `returnAssetsToBank(Player)` vào `GameController`
- [ ] Thêm hàm `transferAssets(Player debtor, Player creditor)` vào `GameController`
- [ ] Thêm hàm `checkBankruptcy(Player, int, Player)` vào `GameController`
- [ ] Thêm hàm `declareBankruptcy(Player, Player)` vào `GameController`
- [ ] Duy trì `List<Player> activePlayers` trong `GameController`
- [ ] Vòng `while (activePlayers.size() > 1)` là vòng lặp chính
- [x] ~~Xóa logic bankrupt tạm trong `AssetSquare.applyEffect()`~~ ✅ done
- [x] ~~Xóa logic bankrupt tạm trong `TaxSquare.applyEffect()`~~ ✅ done
