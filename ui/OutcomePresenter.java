package ProjectOop.ui;

import ProjectOop.GameController.RollOutcome;
import ProjectOop.GameController.SquareOutcome;
import ProjectOop.card.Card;
import ProjectOop.card.CardType;
import ProjectOop.player.Player;
import ProjectOop.square.CardSquare;
import ProjectOop.square.JailSquare;
import ProjectOop.square.PropertySquare;
import ProjectOop.square.Square;
import ProjectOop.ui.UIViewState.BoardSubState;

import java.awt.Color;

/**
 * Chuyển đổi kết quả nghiệp vụ từ {@link ProjectOop.GameController}
 * thành thông điệp, hình ảnh và trạng thái hộp thoại hiển thị trên {@link UIViewState}.
 */
public final class OutcomePresenter {

    private final UIViewState state;
    private final AssetLoader assets;

    public OutcomePresenter(UIViewState state, AssetLoader assets) {
        this.state = state;
        this.assets = assets;
    }

    /**
     * @return {@code true} nếu cần kích hoạt hiệu ứng nhảy quân cờ; {@code false} nếu mở modal sự kiện ngay.
     */
    public boolean presentRollOutcome(RollOutcome out) {
        Player activeP = out.player();
        switch (out.type()) {
            case JAIL_ESCAPED_DOUBLE -> {
                state.showExtraTurnSplash = false;
                state.autoEndTurnAfterModal = false;
                state.addLog("🔓 " + activeP.getName() + " đổ ĐÔI (" + out.die1() + "+" + out.die2() + ") thoát tù!");
                state.showBoardNotice("🔓 " + activeP.getName() + " đổ ĐÔI ra tù! Di chuyển " + out.steps() + " bước (không được tung thêm).");
                return true;
            }
            case JAIL_MANDATORY_BAIL_MOVED -> {
                state.showExtraTurnSplash = false;
                state.autoEndTurnAfterModal = false;
                String noteSuffix = (out.autoMortgaged() && out.detailNote() != null && !out.detailNote().isEmpty())
                        ? (" (" + out.detailNote() + ")")
                        : "";
                state.addLog("⌛ Lượt tù thứ 3: " + activeP.getName() + " bắt buộc nộp $" + JailSquare.BAIL_AMOUNT
                        + " ra tù và đi " + out.steps() + " bước." + noteSuffix);
                state.showBoardNotice("⌛ Lượt tù 3: Bắt buộc nộp $" + JailSquare.BAIL_AMOUNT
                        + ", ra tù & đi " + out.steps() + " bước!" + noteSuffix);
                return true;
            }
            case JAIL_BAIL_BANKRUPT -> {
                state.showExtraTurnSplash = false;
                state.autoEndTurnAfterModal = true;
                state.eventTitle = "PHÁ SẢN KHI NỘP PHẠT TÙ!";
                state.eventSubtitle = activeP.getName() + " không đủ $" + JailSquare.BAIL_AMOUNT + " nộp phạt ở lượt tù thứ 3!";
                state.eventDetail = "Toàn bộ tài sản đã được thu hồi về Ngân hàng.";
                state.eventImage = AssetLoader.UPRIGHT_CARD_FILES[10];
                state.eventAccent = new Color(220, 55, 55);
                state.subState = BoardSubState.MODAL_EVENT;
                return false;
            }
            case JAIL_STAYED -> {
                state.showExtraTurnSplash = false;
                state.autoEndTurnAfterModal = true;
                state.eventTitle = "KHÔNG RA ĐÔI — Ở LẠI TÙ (" + activeP.getTurnsInJail() + "/3)";
                state.eventSubtitle = activeP.getName() + " tung được " + out.die1() + " + " + out.die2() + " (Không phải số đôi).";
                state.eventDetail = "Bạn vẫn ở nguyên trong tù và lượt chơi kết thúc. Lượt sau có thể nộp $50, dùng thẻ Ra tù hoặc tung tiếp.";
                state.eventImage = AssetLoader.UPRIGHT_CARD_FILES[10];
                state.eventAccent = new Color(235, 115, 45);
                state.subState = BoardSubState.MODAL_EVENT;
                state.addLog("🔒 " + activeP.getName() + " không ra đôi -> ở lại tù (" + activeP.getTurnsInJail() + "/3).");
                return false;
            }
            case SPEEDING_TO_JAIL -> {
                state.showExtraTurnSplash = false;
                state.pendingPostModalRedirect = false;
                state.autoEndTurnAfterModal = true;
                state.eventTitle = "VI PHẠM TỐC ĐỘ (3 LẦN ĐÔI)!";
                state.eventSubtitle = activeP.getName() + " đổ đôi 3 lần liên tiếp và bị áp giải vào Nhà Tù!";
                state.eventDetail = "Vị trí: Ô #10 (Nhà Tù) • Không nhận $200 qua GO • Lượt kết thúc ngay.";
                state.eventImage = AssetLoader.UPRIGHT_CARD_FILES[30];
                state.eventAccent = new Color(230, 65, 55);
                state.subState = BoardSubState.MODAL_EVENT;
                state.addLog("🚔 " + activeP.getName() + " đổ đôi 3 lần -> Vào Tù & kết thúc lượt!");
                return false;
            }
            case NORMAL_MOVE -> {
                state.autoEndTurnAfterModal = false;
                state.addLog(activeP.getName() + " đổ " + out.die1() + " + " + out.die2() + " = " + out.steps()
                        + (out.isDouble() ? " (Đổ Đôi!)" : ""));
                return true;
            }
        }
        return false;
    }

    public void presentSquareOutcome(SquareOutcome out) {
        Player activeP = out.player();
        Square sq = out.square();

        state.addLog(activeP.getName() + " đáp xuống Ô #" + sq.getPosition() + ": " + sq.getName());
        state.pendingPostModalRedirect = false;

        switch (out.type()) {
            case OFFER_BUY_ASSET -> {
                state.selectedBuildLevel = 0;
                state.subState = BoardSubState.MODAL_BUY_PROPERTY;
            }
            case OFFER_UPGRADE_PROPERTY -> {
                PropertySquare prop = (PropertySquare) sq;
                state.selectedBuildLevel = prop.getHouseLevel() + 1;
                state.subState = BoardSubState.MODAL_BUY_PROPERTY;
            }
            case OWN_MAX_PROPERTY -> {
                PropertySquare prop = (PropertySquare) sq;
                state.eventTitle = "TÀI SẢN CỦA BẠN (CẤP TỐI ĐA)";
                state.eventSubtitle = prop.getName() + " đã đạt cấp Khách Sạn (Cấp 5)!";
                state.eventDetail = "Chủ sở hữu: " + activeP.getName() + " • Tiền thuê hiện tại: $" + out.amount();
                state.eventImage = AssetLoader.UPRIGHT_CARD_FILES[sq.getPosition()];
                state.eventAccent = AssetLoader.awtColorFor(prop.getColorGroup());
                state.subState = BoardSubState.MODAL_EVENT;
            }
            case OWN_SPECIAL_ASSET -> {
                state.eventTitle = "TÀI SẢN CỦA BẠN";
                state.eventSubtitle = activeP.getName() + " ghé thăm " + sq.getName() + " của mình (An toàn).";
                state.eventDetail = "Số dư hiện tại: $" + activeP.getBalance();
                state.eventImage = AssetLoader.UPRIGHT_CARD_FILES[sq.getPosition()];
                state.eventAccent = new Color(75, 185, 135);
                state.subState = BoardSubState.MODAL_EVENT;
            }
            case RENT_FREE_MORTGAGED -> {
                state.eventTitle = "ĐẤT ĐANG THẾ CHẤP";
                state.eventSubtitle = sq.getName() + " của " + out.owner().getName() + " đang thế chấp — Miễn tiền thuê!";
                state.eventDetail = "Số dư của " + activeP.getName() + ": $" + activeP.getBalance();
                state.eventImage = AssetLoader.UPRIGHT_CARD_FILES[sq.getPosition()];
                state.eventAccent = new Color(95, 175, 155);
                state.subState = BoardSubState.MODAL_EVENT;
            }
            case BANKRUPT_ON_RENT -> {
                state.autoEndTurnAfterModal = true;
                state.eventTitle = "PHÁ SẢN KHI TRẢ TIỀN THUÊ";
                state.eventSubtitle = activeP.getName() + " không đủ $" + out.amount() + " trả cho " + out.owner().getName() + " và bị loại!";
                state.eventDetail = "Toàn bộ tiền & tài sản của " + activeP.getName() + " đã chuyển cho " + out.owner().getName() + ".";
                state.eventImage = AssetLoader.UPRIGHT_CARD_FILES[sq.getPosition()];
                state.eventAccent = new Color(235, 85, 75);
                state.addLog("💀 " + activeP.getName() + " đã PHÁ SẢN!");
                state.subState = BoardSubState.MODAL_EVENT;
            }
            case PAID_RENT -> {
                String jailOwnerNote = out.owner().isInJail() ? " (Chủ đất đang ở tù vẫn nhận tiền thuê!)" : "";
                state.eventTitle = "TRẢ TIỀN THUÊ TÀI SẢN";
                state.eventSubtitle = activeP.getName() + " trả $" + out.amount() + " cho chủ sở hữu " + out.owner().getName() + jailOwnerNote;
                state.eventDetail = "Tại " + sq.getName()
                        + (out.autoMortgaged() ? " (Đã thế chấp tự động để thanh toán đủ)" : " (Số dư còn: $" + activeP.getBalance() + ")");
                state.eventImage = AssetLoader.UPRIGHT_CARD_FILES[sq.getPosition()];
                state.eventAccent = new Color(235, 85, 75);
                state.addLog("💸 " + activeP.getName() + " trả $" + out.amount() + " cho " + out.owner().getName());
                state.subState = BoardSubState.MODAL_EVENT;
            }
            case CARD_EMPTY, CARD_DRAWN -> presentCardOutcome(out, activeP, (CardSquare) sq);
            case BANKRUPT_ON_TAX -> {
                state.autoEndTurnAfterModal = true;
                state.eventTitle = sq.getName().toUpperCase();
                state.eventSubtitle = activeP.getName() + " PHÁ SẢN vì không đủ $" + out.amount() + " nộp thuế!";
                state.eventDetail = "Toàn bộ tài sản đã được thu hồi về Ngân hàng.";
                state.eventImage = AssetLoader.UPRIGHT_CARD_FILES[sq.getPosition()];
                state.eventAccent = new Color(220, 75, 70);
                state.addLog("💀 " + activeP.getName() + " đã PHÁ SẢN!");
                state.subState = BoardSubState.MODAL_EVENT;
            }
            case PAID_TAX -> {
                state.eventTitle = sq.getName().toUpperCase();
                state.eventSubtitle = activeP.getName() + " nộp thuế $" + out.amount() + " cho Ngân hàng"
                        + (out.autoMortgaged() ? " (đã thế chấp tự động để trả nợ)." : ".");
                state.eventDetail = "Số dư còn lại: $" + activeP.getBalance();
                state.eventImage = AssetLoader.UPRIGHT_CARD_FILES[sq.getPosition()];
                state.eventAccent = new Color(220, 75, 70);
                state.addLog("🏛 " + activeP.getName() + " nộp thuế $" + out.amount());
                state.subState = BoardSubState.MODAL_EVENT;
            }
            case SENT_TO_JAIL -> {
                state.showExtraTurnSplash = false;
                state.pendingPostModalRedirect = false;
                state.autoEndTurnAfterModal = true;
                state.eventTitle = "VÀO NHÀ TÙ!";
                state.eventSubtitle = activeP.getName() + " bị đưa thẳng tới Nhà Tù (Ô #10)!";
                state.eventDetail = "Không nhận $200 qua GO • Lượt hiện tại kết thúc ngay.";
                state.eventImage = AssetLoader.UPRIGHT_CARD_FILES[30];
                state.eventAccent = new Color(235, 95, 45);
                state.addLog("🚔 " + activeP.getName() + " vào Nhà Tù (#10) & kết thúc lượt!");
                state.subState = BoardSubState.MODAL_EVENT;
            }
            case VISITING_JAIL -> {
                state.eventTitle = "THĂM NHÀ TÙ";
                state.eventSubtitle = activeP.getName() + " chỉ ghé thăm Nhà Tù — hoàn toàn tự do.";
                state.eventDetail = "Số dư: $" + activeP.getBalance();
                state.eventImage = AssetLoader.UPRIGHT_CARD_FILES[10];
                state.eventAccent = new Color(85, 165, 225);
                state.subState = BoardSubState.MODAL_EVENT;
            }
            case LANDED_GO -> {
                state.eventTitle = "Ô BẮT ĐẦU (GO) — NHẬN LƯƠNG +$" + Player.PASS_GO_REWARD;
                state.eventSubtitle = activeP.getName() + " đến ô Bắt Đầu (GO) và nhận +$" + Player.PASS_GO_REWARD + " tiền lương!";
                state.eventDetail = "Số dư hiện tại: $" + activeP.getBalance()
                        + "  •  Tổng tài sản: $" + activeP.getTotalAssetValue();
                state.eventImage = AssetLoader.UPRIGHT_CARD_FILES[0];
                state.eventAccent = new Color(75, 185, 135);
                state.subState = BoardSubState.MODAL_EVENT;
            }
            case FREE_PARKING -> {
                state.eventTitle = sq.getName().toUpperCase();
                state.eventSubtitle = activeP.getName() + " nghỉ ngơi miễn phí tại Bãi Đỗ Xe.";
                state.eventDetail = "An toàn không mất phí.";
                state.eventImage = AssetLoader.UPRIGHT_CARD_FILES[sq.getPosition()];
                state.eventAccent = new Color(75, 185, 135);
                state.subState = BoardSubState.MODAL_EVENT;
            }
        }
    }

    private void presentCardOutcome(SquareOutcome out, Player activeP, CardSquare cardSq) {
        boolean isChance = (cardSq.getCardType() == CardType.CHANCE);
        Card drawn = out.drawnCard();

        state.eventTitle = isChance ? "THẺ CƠ HỘI" : "THẺ KHÍ VẬN";
        if (drawn != null) {
            state.eventSubtitle = drawn.getTitle();
            StringBuilder detail = new StringBuilder(drawn.getDescription());
            if (drawn.isKeptByPlayer()) {
                detail.append(" (Đã cất vào túi đồ!)");
            }
            if (out.balanceDiff() != 0) {
                detail.append(" | Số dư: ").append(out.balanceDiff() > 0 ? "+$" + out.balanceDiff() : "-$" + (-out.balanceDiff()));
            }
            if (out.detailNote() != null && !out.detailNote().isEmpty()) {
                detail.append(" | ").append(out.detailNote());
            }
            state.eventDetail = detail.toString();
            state.addLog(activeP.getName() + " rút: " + drawn.getTitle());
        } else {
            state.eventSubtitle = "Không có thẻ trong xấp bài";
            state.eventDetail = "";
        }

        state.eventImage = assets.getCardImagePath(drawn, isChance);
        state.eventAccent = isChance ? new Color(245, 130, 35) : new Color(240, 195, 35);

        if (out.passedGo()) {
            state.passedGoThisTurn = true;
            state.passGoRewardThisTurn += Player.PASS_GO_REWARD;
            state.passGoFlashTicks = 210;
            state.showBoardNotice("★ " + activeP.getName() + " ĐI QUA Ô BẮT ĐẦU (GO): +$" + Player.PASS_GO_REWARD + "!");
        }
        if (out.bankrupt()) {
            state.showExtraTurnSplash = false;
            state.addLog("💀 " + activeP.getName() + " đã PHÁ SẢN do thẻ bài!");
        } else if (activeP.isInJail()) {
            state.showExtraTurnSplash = false;
        }
        state.pendingPostModalRedirect = out.needsFollowUpSquare();
        state.autoEndTurnAfterModal = out.autoEndTurn();
        state.subState = BoardSubState.MODAL_EVENT;
    }
}
