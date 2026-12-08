package ProjectOop.ui.modals;

import ProjectOop.player.Player;
import ProjectOop.square.AssetSquare;
import ProjectOop.square.PropertySquare;
import ProjectOop.trade.TradeOffer;
import ProjectOop.trade.TradeValidationResult;
import ProjectOop.ui.AssetLoader;
import ProjectOop.ui.Hotspot;
import ProjectOop.ui.UIController;
import ProjectOop.ui.UIViewState;

import javax.swing.JOptionPane;
import java.awt.Color;
import java.awt.Component;
import java.awt.GradientPaint;
import java.awt.Graphics2D;
import java.util.List;
import java.util.Set;

import static ProjectOop.ui.UIRenderer.*;

/**
 * Modal Thương lượng & Giao dịch (Trade) 2 chiều giữa hai người chơi.
 */
public class TradeModalView {

    private final UIViewState state;
    private final UIController controller;
    private final Component dialogParent;

    public TradeModalView(UIViewState state, UIController controller, Component dialogParent) {
        this.state = state;
        this.controller = controller;
        this.dialogParent = dialogParent;
    }

    public void buildHotspots(List<Hotspot> hotspots, Runnable rebuildCallback) {
        int mx = 90, my = 76, mw = 1100, mh = 544;
        Player sender = state.getCurrentPlayer();
        if (sender == null) {
            hotspots.add(new Hotspot("trade_close", mx + mw - 182, my + mh - 56, 160, 42,
                    controller::closeCurrentDockModal,
                    (g, h) -> drawButton3D(g, h, "✕ ĐÓNG", new Color(165, 65, 65), true)));
            return;
        }
        Player receiver = controller.getSelectedTradePartner();

        state.tradeOfferedAssets.removeIf(a -> !controller.isAssetTradable(sender, a));
        if (receiver != null) {
            state.tradeRequestedAssets.removeIf(a -> !controller.isAssetTradable(receiver, a));
        } else {
            state.tradeRequestedAssets.clear();
            state.tradeAwaitingConfirm = false;
        }

        TradeValidationResult valRes = controller.validateCurrentTrade();

        if (state.tradeAwaitingConfirm) {
            if (!valRes.isValid() || receiver == null) {
                state.tradeAwaitingConfirm = false;
                state.tradeFeedback = "❌ " + valRes.getErrorMessage();
            } else {
                hotspots.add(new Hotspot("trade_back_edit", mx + 22, my + mh - 56, 220, 42, () -> {
                    state.tradeAwaitingConfirm = false;
                    state.tradeFeedback = "";
                    rebuildCallback.run();
                }, (g, h) -> drawButton3D(g, h, "◀ SỬA LẠI ĐỀ NGHỊ", new Color(65, 90, 130), true)));

                hotspots.add(new Hotspot("trade_partner_accept", mx + 260, my + mh - 56, 330, 42,
                        controller::onAcceptTradeOffer,
                        (g, h) -> drawButton3D(g, h, "✓ ĐỒNG Ý GIAO DỊCH (ACCEPT)", new Color(42, 175, 85), true)));

                hotspots.add(new Hotspot("trade_partner_decline", mx + 608, my + mh - 56, 280, 42,
                        controller::onDeclineTradeOffer,
                        (g, h) -> drawButton3D(g, h, "✕ TỪ CHỐI (DECLINE)", new Color(210, 75, 55), true)));

                hotspots.add(new Hotspot("trade_close", mx + mw - 182, my + mh - 56, 160, 42,
                        controller::closeCurrentDockModal,
                        (g, h) -> drawButton3D(g, h, "✕ ĐÓNG", new Color(145, 60, 60), true)));
                return;
            }
        }

        int activeIdx = state.getActiveProfileIndex();
        int px = mx + 440;
        for (int i = 0; i < state.playerCount; i++) {
            if (i == activeIdx) continue;
            Player p = state.profiles.get(i).player;
            if (p == null || p.isBankrupt()) continue;
            final int slotIdx = i;
            boolean selected = (state.tradePartnerSlotIdx == i);
            hotspots.add(new Hotspot("trade_partner_" + i, px, my + 16, 122, 36, () -> {
                state.tradePartnerSlotIdx = slotIdx;
                state.tradeRequestedCash = 0;
                state.tradeRequestedTickets = 0;
                state.tradeRequestedAssets.clear();
                state.tradePageRight = 0;
                state.tradeAwaitingConfirm = false;
                state.tradeFeedback = "";
                rebuildCallback.run();
            }, (g, h) -> drawButton3D(g, h, p.getName(),
                    selected ? AssetLoader.TOKEN_COLORS[state.profiles.get(slotIdx).tokenIdx] : new Color(48, 60, 82), selected)));
            px += 130;
        }

        buildSideHotspots(hotspots, rebuildCallback, mx + 22, my + 74, true, sender);
        if (receiver != null) {
            buildSideHotspots(hotspots, rebuildCallback, mx + 562, my + 74, false, receiver);
        }

        hotspots.add(new Hotspot("trade_reset", mx + 22, my + mh - 56, 150, 42, () -> {
            controller.resetTradeDraft();
            rebuildCallback.run();
        }, (g, h) -> drawButton3D(g, h, "↺ Làm mới", new Color(75, 90, 115), true)));

        String partnerUpper = (receiver != null) ? receiver.getName().toUpperCase() : "ĐỐI TÁC";
        hotspots.add(new Hotspot("trade_send_offer", mx + 310, my + mh - 56, 480, 42,
                controller::onSendTradeOffer,
                (g, h) -> drawButton3D(g, h, "📩 GỬI ĐỀ NGHỊ CHO " + partnerUpper,
                        valRes.isValid() ? new Color(45, 165, 225) : new Color(95, 102, 115), valRes.isValid())));

        hotspots.add(new Hotspot("trade_close", mx + mw - 182, my + mh - 56, 160, 42,
                controller::closeCurrentDockModal,
                (g, h) -> drawButton3D(g, h, "✕ ĐÓNG", new Color(165, 65, 65), true)));
    }

    private void buildSideHotspots(List<Hotspot> hotspots, Runnable rebuildCallback,
                                   int sx, int sy, boolean isSender, Player sidePlayer) {
        String tag = isSender ? "s_" : "r_";
        int maxCash = sidePlayer.getBalance();
        int maxTickets = sidePlayer.getOutOfJailTicket();

        int[] cashDeltas = {-50, 50, 200};
        String[] cashLabels = {"-$50", "+$50", "+$200"};
        int[] cashXs = {sx + 212, sx + 274, sx + 336};
        int[] cashWs = {56, 56, 64};
        for (int i = 0; i < cashDeltas.length; i++) {
            final int d = cashDeltas[i];
            final String lbl = cashLabels[i];
            hotspots.add(new Hotspot("trade_" + tag + "c_" + i, cashXs[i], sy + 48, cashWs[i], 30, () -> {
                if (isSender) {
                    state.tradeOfferedCash = Math.max(0, Math.min(maxCash, state.tradeOfferedCash + d));
                } else {
                    state.tradeRequestedCash = Math.max(0, Math.min(maxCash, state.tradeRequestedCash + d));
                }
                state.tradeFeedback = "";
                rebuildCallback.run();
            }, (g, h) -> drawButton3D(g, h, lbl, new Color(55, 105, 145), true)));
        }

        hotspots.add(new Hotspot("trade_" + tag + "c_input", sx + 406, sy + 48, 94, 30, () -> {
            int curCash = isSender ? state.tradeOfferedCash : state.tradeRequestedCash;
            String input = JOptionPane.showInputDialog(dialogParent,
                    "Nhập số tiền mặt của " + sidePlayer.getName() + " (Tối đa $" + maxCash + "):",
                    String.valueOf(curCash));
            if (input != null) {
                try {
                    int val = Integer.parseInt(input.trim());
                    if (val < 0 || val > maxCash) {
                        state.tradeFeedback = "❌ Số tiền phải nằm trong khoảng $0 – $" + maxCash + "!";
                    } else {
                        if (isSender) state.tradeOfferedCash = val;
                        else state.tradeRequestedCash = val;
                        state.tradeFeedback = "";
                    }
                } catch (NumberFormatException ex) {
                    state.tradeFeedback = "❌ Vui lòng nhập số nguyên hợp lệ!";
                }
                rebuildCallback.run();
            }
        }, (g, h) -> drawButton3D(g, h, "✎ Nhập $", new Color(75, 118, 165), true)));

        hotspots.add(new Hotspot("trade_" + tag + "t_minus", sx + 212, sy + 86, 48, 28, () -> {
            if (isSender) state.tradeOfferedTickets = Math.max(0, state.tradeOfferedTickets - 1);
            else state.tradeRequestedTickets = Math.max(0, state.tradeRequestedTickets - 1);
            state.tradeFeedback = "";
            rebuildCallback.run();
        }, (g, h) -> drawButton3D(g, h, "-1", new Color(75, 85, 105), true)));

        hotspots.add(new Hotspot("trade_" + tag + "t_plus", sx + 266, sy + 86, 48, 28, () -> {
            if (isSender) state.tradeOfferedTickets = Math.min(maxTickets, state.tradeOfferedTickets + 1);
            else state.tradeRequestedTickets = Math.min(maxTickets, state.tradeRequestedTickets + 1);
            state.tradeFeedback = "";
            rebuildCallback.run();
        }, (g, h) -> drawButton3D(g, h, "+1", new Color(55, 135, 95), maxTickets > 0)));

        List<AssetSquare> assetsList = sidePlayer.getOwnedAssets();
        int pageSize = 6;
        int totalPages = Math.max(1, (assetsList.size() + pageSize - 1) / pageSize);
        int curPage = isSender ? state.tradePageLeft : state.tradePageRight;
        if (curPage >= totalPages) curPage = totalPages - 1;
        if (curPage < 0) curPage = 0;
        if (isSender) state.tradePageLeft = curPage;
        else state.tradePageRight = curPage;

        int start = curPage * pageSize;
        int end = Math.min(assetsList.size(), start + pageSize);
        for (int i = start; i < end; i++) {
            final AssetSquare asset = assetsList.get(i);
            int idxOnPage = i - start;
            int col = idxOnPage % 2;
            int row = idxOnPage / 2;
            int ax = sx + 14 + col * 246;
            int ay = sy + 146 + row * 54;
            hotspots.add(new Hotspot("trade_" + tag + "a_" + i, ax, ay, 238, 46, () -> {
                if (!controller.isAssetTradable(sidePlayer, asset)) {
                    state.tradeFeedback = "❌ \"" + asset.getName() + "\" thuộc nhóm màu đang có nhà nên chưa thể giao dịch.";
                    rebuildCallback.run();
                    return;
                }
                Set<AssetSquare> set = isSender ? state.tradeOfferedAssets : state.tradeRequestedAssets;
                if (set.contains(asset)) set.remove(asset);
                else set.add(asset);
                state.tradeFeedback = "";
                rebuildCallback.run();
            }, null));
        }

        if (totalPages > 1) {
            hotspots.add(new Hotspot("trade_" + tag + "prev", sx + 14, sy + 312, 96, 26, () -> {
                if (isSender && state.tradePageLeft > 0) state.tradePageLeft--;
                else if (!isSender && state.tradePageRight > 0) state.tradePageRight--;
                rebuildCallback.run();
            }, (g, h) -> drawButton3D(g, h, "◀ Trước", new Color(60, 76, 100), true)));

            hotspots.add(new Hotspot("trade_" + tag + "next", sx + 402, sy + 312, 96, 26, () -> {
                if (isSender && state.tradePageLeft < totalPages - 1) state.tradePageLeft++;
                else if (!isSender && state.tradePageRight < totalPages - 1) state.tradePageRight++;
                rebuildCallback.run();
            }, (g, h) -> drawButton3D(g, h, "Sau ▶", new Color(60, 76, 100), true)));
        }
    }

    public void paint(Graphics2D g) {
        g.setColor(new Color(4, 8, 16, 178));
        g.fillRect(0, 0, LOGICAL_W, LOGICAL_H);

        int mx = 90, my = 76, mw = 1100, mh = 544;
        drawRoundedGlassPanel(g, mx, my, mw, mh, 20, new Color(18, 28, 44, 248), new Color(235, 145, 45));

        Player sender = state.getCurrentPlayer();
        if (sender == null) return;
        Player receiver = controller.getSelectedTradePartner();

        if (state.tradeAwaitingConfirm && receiver != null) {
            TradeOffer offer = controller.buildCurrentTradeOffer();
            g.setPaint(new GradientPaint(mx + 14, my + 12, new Color(45, 145, 195), mx + mw - 14, my + 56, new Color(25, 88, 138)));
            g.fillRoundRect(mx + 14, my + 12, mw - 28, 44, 12, 12);
            drawCenteredOutlinedText(g,
                    "🔔 LƯỢT PHẢN HỒI CỦA " + receiver.getName().toUpperCase() + " — XÁC NHẬN GIAO DỊCH",
                    mx + 14, my + 12, mw - 28, 44, F_MED, Color.WHITE, Color.BLACK);

            int senderAfter = sender.getBalance() - offer.getOfferedCash() + offer.getRequestedCash();
            int receiverAfter = receiver.getBalance() - offer.getRequestedCash() + offer.getOfferedCash();

            paintSummarySideCard(g, mx + 22, my + 74, 516, 344,
                    "👉 " + sender.getName().toUpperCase() + " ĐƯA RA:",
                    new Color(65, 185, 225),
                    offer.getOfferedCash(), offer.getOfferedJailCards(), offer.getOfferedProperties(),
                    sender.getBalance(), senderAfter,
                    "(Không đưa ra tài sản — Yêu cầu một chiều)");

            paintSummarySideCard(g, mx + 562, my + 74, 516, 344,
                    "👈 " + receiver.getName().toUpperCase() + " CẦN ĐÁP ỨNG:",
                    new Color(245, 175, 55),
                    offer.getRequestedCash(), offer.getRequestedJailCards(), offer.getRequestedProperties(),
                    receiver.getBalance(), receiverAfter,
                    "(Không cần trả gì — Tặng quà một chiều)");

            drawRoundedGlassPanel(g, mx + 22, my + 428, mw - 44, 42, 10, new Color(12, 20, 32), new Color(85, 185, 225));
            drawCenteredOutlinedText(g,
                    receiver.getName() + ", bạn có đồng ý chấp thuận lời đề nghị giao dịch này từ " + sender.getName() + " không?",
                    mx + 28, my + 428, mw - 56, 42, F_MED, new Color(255, 228, 120), Color.BLACK);
            return;
        }

        g.setPaint(new GradientPaint(mx + 14, my + 12, new Color(195, 108, 28), mx + 410, my + 56, new Color(135, 70, 18)));
        g.fillRoundRect(mx + 14, my + 12, 410, 44, 12, 12);
        drawOutlinedText(g, "GIAO DỊCH & THƯƠNG LƯỢNG (TRADE)", mx + 28, my + 41, F_MED, Color.WHITE, Color.BLACK);

        paintSidePanel(g, mx + 22, my + 74, true, sender,
                state.tradeOfferedCash, state.tradeOfferedTickets, state.tradeOfferedAssets, state.tradePageLeft);

        if (receiver != null) {
            paintSidePanel(g, mx + 562, my + 74, false, receiver,
                    state.tradeRequestedCash, state.tradeRequestedTickets, state.tradeRequestedAssets, state.tradePageRight);
        } else {
            drawRoundedGlassPanel(g, mx + 562, my + 74, 516, 344, 14, new Color(24, 34, 52), Color.GRAY);
            drawCenteredOutlinedText(g, "Không có đối tác hợp lệ để giao dịch.", mx + 562, my + 220, 516, 40, F_MED, Color.LIGHT_GRAY, Color.BLACK);
        }

        TradeValidationResult valRes = controller.validateCurrentTrade();
        String statusMsg = (state.tradeFeedback != null && !state.tradeFeedback.isEmpty())
                ? state.tradeFeedback
                : (valRes.isValid() && receiver != null
                        ? "✅ Đề nghị hợp lệ! Bấm GỬI ĐỀ NGHỊ để " + receiver.getName() + " xác nhận."
                        : "ℹ " + valRes.getErrorMessage());
        Color statusCol = (state.tradeFeedback != null && state.tradeFeedback.startsWith("❌"))
                ? new Color(255, 120, 120)
                : (valRes.isValid() ? new Color(120, 240, 165) : new Color(255, 215, 125));

        drawRoundedGlassPanel(g, mx + 22, my + 428, mw - 44, 42, 10, new Color(12, 20, 32), new Color(60, 88, 122));
        drawCenteredOutlinedText(g, statusMsg, mx + 28, my + 428, mw - 56, 42, F_SMALL, statusCol, Color.BLACK);
    }

    private void paintSummarySideCard(Graphics2D g, int sx, int sy, int sw, int sh,
                                      String heading, Color accent,
                                      int cash, int jailCards, List<AssetSquare> props,
                                      int balanceBefore, int balanceAfter, String emptyNote) {
        drawRoundedGlassPanel(g, sx, sy, sw, sh, 14, new Color(22, 32, 48), accent);
        drawOutlinedText(g, heading, sx + 16, sy + 32, F_TITLE, accent, Color.BLACK);

        int y = sy + 64;
        g.setColor(new Color(195, 220, 245));
        drawSmartString(g, "Số dư hiện tại: $" + balanceBefore + "  ➔  Sau giao dịch: $" + balanceAfter, sx + 16, y, F_SMALL);
        y += 28;

        if (cash == 0 && jailCards == 0 && props.isEmpty()) {
            drawCenteredOutlinedText(g, emptyNote, sx + 16, sy + 140, sw - 32, 40, F_MED, Color.LIGHT_GRAY, Color.BLACK);
            return;
        }

        if (cash > 0) {
            drawOutlinedText(g, "• Tiền mặt: $" + cash, sx + 16, y, F_MED, new Color(135, 245, 165), Color.BLACK);
            y += 28;
        }
        if (jailCards > 0) {
            drawOutlinedText(g, "• Thẻ ra tù miễn phí: " + jailCards + " vé", sx + 16, y, F_MED, new Color(255, 225, 110), Color.BLACK);
            y += 28;
        }
        if (!props.isEmpty()) {
            drawOutlinedText(g, "• Bất động sản (" + props.size() + " ô):", sx + 16, y, F_MED, Color.WHITE, Color.BLACK);
            y += 24;
            int maxShow = Math.min(props.size(), 6);
            for (int i = 0; i < maxShow; i++) {
                AssetSquare a = props.get(i);
                Color cgCol = (a instanceof PropertySquare p)
                        ? AssetLoader.awtColorFor(p.getColorGroup())
                        : new Color(85, 130, 175);
                g.setColor(cgCol);
                g.fillRoundRect(sx + 24, y - 12, 10, 16, 3, 3);
                String line = "#" + a.getPosition() + " " + a.getName()
                        + (a instanceof PropertySquare p && p.getColorGroup() != null ? " (" + p.getColorGroup().getDisplayName() + ")" : "")
                        + (a.isMortgaged() ? " [Đang thế chấp]" : "");
                g.setFont(F_SMALL);
                g.setColor(new Color(220, 238, 255));
                g.drawString(line, sx + 40, y);
                y += 24;
            }
            if (props.size() > maxShow) {
                g.setFont(F_TINY);
                g.setColor(Color.LIGHT_GRAY);
                g.drawString("... và " + (props.size() - maxShow) + " bất động sản khác", sx + 40, y);
            }
        }
    }

    private void paintSidePanel(Graphics2D g, int sx, int sy, boolean isSender, Player sidePlayer,
                                int cashAmt, int ticketAmt, Set<AssetSquare> selectedAssets, int curPage) {
        Color accent = isSender ? new Color(65, 185, 225) : new Color(245, 175, 55);
        drawRoundedGlassPanel(g, sx, sy, 516, 344, 14, new Color(22, 32, 48), accent);

        String title = (isSender ? "BÊN ĐỀ NGHỊ: " : "ĐỐI TÁC: ") + sidePlayer.getName().toUpperCase()
                + " (Có $" + sidePlayer.getBalance() + ")";
        drawOutlinedText(g, title, sx + 14, sy + 28, F_MED, accent, Color.BLACK);

        g.setFont(F_SMALL);
        g.setColor(Color.WHITE);
        g.drawString("Tiền trao đổi: $" + cashAmt, sx + 14, sy + 68);
        g.drawString("Vé ra tù: " + ticketAmt + " / " + sidePlayer.getOutOfJailTicket(), sx + 14, sy + 105);
        g.setColor(new Color(185, 220, 250));
        g.drawString("Chọn bất động sản (" + selectedAssets.size() + " đã chọn):", sx + 14, sy + 136);

        List<AssetSquare> assetsList = sidePlayer.getOwnedAssets();
        if (assetsList.isEmpty()) {
            drawCenteredOutlinedText(g, "(Chưa sở hữu tài sản nào)", sx + 14, sy + 195, 488, 36, F_SMALL, Color.GRAY, Color.BLACK);
            return;
        }

        int pageSize = 6;
        int totalPages = Math.max(1, (assetsList.size() + pageSize - 1) / pageSize);
        int start = curPage * pageSize;
        int end = Math.min(assetsList.size(), start + pageSize);

        for (int i = start; i < end; i++) {
            AssetSquare asset = assetsList.get(i);
            int idxOnPage = i - start;
            int col = idxOnPage % 2;
            int row = idxOnPage / 2;
            int ax = sx + 14 + col * 246;
            int ay = sy + 146 + row * 54;

            boolean tradable = controller.isAssetTradable(sidePlayer, asset);
            boolean chosen = selectedAssets.contains(asset);
            Color bg = chosen ? new Color(46, 86, 62) : (tradable ? new Color(30, 42, 62) : new Color(32, 34, 42));
            Color border = chosen ? new Color(85, 235, 130) : (tradable ? new Color(75, 105, 145) : new Color(115, 70, 70));

            drawRoundedGlassPanel(g, ax, ay, 238, 46, 8, bg, border);
            Color cgCol = (asset instanceof PropertySquare prop)
                    ? AssetLoader.awtColorFor(prop.getColorGroup())
                    : new Color(85, 130, 175);
            g.setColor(cgCol);
            g.fillRoundRect(ax + 6, ay + 8, 8, 30, 3, 3);

            drawOutlinedText(g, asset.getName(), ax + 20, ay + 21, F_SMALL, tradable ? Color.WHITE : Color.GRAY, Color.BLACK);
            String sub = !tradable ? "[Khóa] Nhóm màu đang có nhà"
                    : (chosen ? "✓ ĐÃ CHỌN ($" + asset.getPrice() + ")"
                            : (asset.isMortgaged() ? "[Thế chấp] $" + asset.getPrice() : "Giá $" + asset.getPrice()));
            g.setColor(chosen ? new Color(135, 245, 165) : (tradable ? Color.LIGHT_GRAY : new Color(235, 125, 125)));
            drawSmartString(g, sub, ax + 20, ay + 39, F_TINY);
        }

        if (totalPages > 1) {
            drawCenteredOutlinedText(g, "Trang " + (curPage + 1) + "/" + totalPages,
                    sx + 180, sy + 312, 156, 26, F_TINY, Color.LIGHT_GRAY, Color.BLACK);
        }
    }
}
