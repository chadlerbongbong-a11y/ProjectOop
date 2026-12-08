package ProjectOop.ui.modals;

import ProjectOop.player.Player;
import ProjectOop.square.AssetSquare;
import ProjectOop.square.PropertySquare;
import ProjectOop.ui.AssetLoader;
import ProjectOop.ui.Hotspot;
import ProjectOop.ui.UIController;
import ProjectOop.ui.UIViewState;
import ProjectOop.ui.UIViewState.PlayerProfile;

import java.awt.Color;
import java.awt.FontMetrics;
import java.awt.GradientPaint;
import java.awt.Graphics2D;
import java.util.List;

import static ProjectOop.ui.UIRenderer.*;

/**
 * Modal xem tổng quan tài sản của toàn bộ bàn cờ hoặc lọc theo từng người chơi.
 */
public class ViewAllAssetsModalView {

    private final UIViewState state;
    private final UIController controller;

    public ViewAllAssetsModalView(UIViewState state, UIController controller) {
        this.state = state;
        this.controller = controller;
    }

    public void buildHotspots(List<Hotspot> hotspots, Runnable rebuildCallback) {
        int mx = 110, my = 78, mw = 1060, mh = 536;

        hotspots.add(new Hotspot("view_tab_all", mx + 22, my + 68, 112, 34, () -> {
            state.viewFilterPlayerIdx = -1;
            state.viewPage = 0;
            rebuildCallback.run();
        }, (g, h) -> drawButton3D(g, h, "Tất cả",
                state.viewFilterPlayerIdx == -1 ? new Color(240, 165, 25) : new Color(48, 62, 84),
                state.viewFilterPlayerIdx == -1)));

        int tabW = Math.min(150, (mw - 160) / state.playerCount - 8);
        for (int i = 0; i < state.playerCount; i++) {
            final int idx = i;
            PlayerProfile s = state.profiles.get(i);
            int tx = mx + 144 + i * (tabW + 8);
            boolean active = (state.viewFilterPlayerIdx == i);
            hotspots.add(new Hotspot("view_tab_p" + i, tx, my + 68, tabW, 34, () -> {
                state.viewFilterPlayerIdx = idx;
                state.viewPage = 0;
                rebuildCallback.run();
            }, (g, h) -> drawButton3D(g, h, s.name + " (" + (s.player != null ? s.player.getOwnedAssets().size() : 0) + ")",
                    active ? AssetLoader.TOKEN_COLORS[s.tokenIdx] : new Color(45, 58, 78), active)));
        }

        List<AssetSquare> deeds = controller.getFilteredDeedsForView();
        int pageSize = 8;
        int totalPages = Math.max(1, (deeds.size() + pageSize - 1) / pageSize);
        if (state.viewPage >= totalPages) state.viewPage = totalPages - 1;
        if (state.viewPage < 0) state.viewPage = 0;

        if (totalPages > 1) {
            hotspots.add(new Hotspot("view_prev", mx + 22, my + mh - 54, 130, 40, () -> {
                if (state.viewPage > 0) {
                    state.viewPage--;
                    rebuildCallback.run();
                }
            }, (g, h) -> drawButton3D(g, h, "◀ Trước", new Color(55, 75, 105), state.viewPage > 0)));

            hotspots.add(new Hotspot("view_next", mx + 280, my + mh - 54, 130, 40, () -> {
                if (state.viewPage < totalPages - 1) {
                    state.viewPage++;
                    rebuildCallback.run();
                }
            }, (g, h) -> drawButton3D(g, h, "Sau ▶", new Color(55, 75, 105), state.viewPage < totalPages - 1)));
        }

        hotspots.add(new Hotspot("view_close", mx + mw - 184, my + mh - 54, 160, 40,
                controller::closeCurrentDockModal,
                (g, h) -> drawButton3D(g, h, "✕ ĐÓNG", new Color(165, 65, 65), true)));
    }

    public void paint(Graphics2D g) {
        g.setColor(new Color(4, 8, 16, 178));
        g.fillRect(0, 0, LOGICAL_W, LOGICAL_H);

        int mx = 110, my = 78, mw = 1060, mh = 536;
        drawRoundedGlassPanel(g, mx, my, mw, mh, 20, new Color(18, 28, 44, 248), new Color(245, 185, 55));

        g.setPaint(new GradientPaint(mx + 14, my + 12, new Color(210, 145, 30), mx + mw - 14, my + 58, new Color(145, 95, 18)));
        g.fillRoundRect(mx + 14, my + 12, mw - 28, 46, 12, 12);
        drawCenteredOutlinedText(g, "XEM TÀI SẢN TOÀN BÀN CỜ & NGƯỜI CHƠI", mx + 14, my + 12, mw - 28, 46,
                F_TITLE, Color.WHITE, Color.BLACK);

        int sumY = my + 110;
        drawRoundedGlassPanel(g, mx + 22, sumY, mw - 44, 44, 10, new Color(14, 22, 36), new Color(65, 95, 130));
        if (state.viewFilterPlayerIdx >= 0 && state.viewFilterPlayerIdx < state.playerCount) {
            PlayerProfile s = state.profiles.get(state.viewFilterPlayerIdx);
            Player p = s.player;
            if (p != null) {
                String detail = p.isBankrupt()
                        ? String.format("%s  •  ĐÃ PHÁ SẢN  •  Không còn tiền mặt và tài sản", s.name.toUpperCase())
                        : String.format("%s  •  Tiền mặt: $%d  •  Tổng giá trị tài sản: $%d  •  Tài sản thế chấp ròng (NetWorth): $%d  •  Sở hữu: %d ô  •  Vé ra tù: %d",
                                s.name.toUpperCase(), p.getBalance(), p.getTotalAssetValue(),
                                p.getNetWorth(), p.getOwnedAssets().size(), p.getOutOfJailTicket());
                drawCenteredOutlinedText(g, detail, mx + 26, sumY, mw - 52, 44, F_SMALL,
                        p.isBankrupt() ? new Color(255, 130, 130) : new Color(255, 228, 120), Color.BLACK);
            }
        } else {
            int slotW = (mw - 60) / state.playerCount;
            for (int i = 0; i < state.playerCount; i++) {
                PlayerProfile s = state.profiles.get(i);
                Player p = s.player;
                if (p == null) continue;
                String txt = p.isBankrupt()
                        ? (s.name + ": PHÁ SẢN")
                        : (state.playerCount >= 5
                                ? (s.name + ": $" + p.getBalance() + " (" + p.getOwnedAssets().size() + " ô)")
                                : (s.name + ": $" + p.getBalance() + " | Tổng $" + p.getTotalAssetValue() + " (" + p.getOwnedAssets().size() + " ô)"));
                java.awt.Font f = F_TINY;
                while (f.getSize() > 9 && measureSmartWidth(g, f, txt) > slotW - 8) {
                    f = uiFont(f.getStyle(), f.getSize() - 1);
                }
                Color c = p.isBankrupt() ? new Color(255, 130, 130) : AssetLoader.TOKEN_COLORS[s.tokenIdx].brighter();
                drawCenteredOutlinedText(g, txt, mx + 30 + i * slotW, sumY, slotW, 44, f, c, Color.BLACK);
            }
        }

        List<AssetSquare> deeds = controller.getFilteredDeedsForView();
        if (deeds.isEmpty()) {
            drawCenteredOutlinedText(g, "Người chơi này chưa sở hữu bất động sản nào.",
                    mx + 22, my + 240, mw - 44, 42, F_TITLE, new Color(200, 220, 245), Color.BLACK);
            return;
        }

        int pageSize = 8;
        int totalPages = Math.max(1, (deeds.size() + pageSize - 1) / pageSize);
        int start = state.viewPage * pageSize;
        int end = Math.min(deeds.size(), start + pageSize);

        for (int i = start; i < end; i++) {
            AssetSquare asset = deeds.get(i);
            int idxOnPage = i - start;
            int col = idxOnPage % 2;
            int row = idxOnPage / 2;
            int dx = mx + 22 + col * 514;
            int dy = my + 164 + row * 74;

            Player owner = asset.getOwner();
            PlayerProfile oSlot = state.findProfile(owner);
            Color border = (oSlot != null) ? AssetLoader.TOKEN_COLORS[oSlot.tokenIdx] : new Color(65, 82, 108);
            Color cgCol = (asset instanceof PropertySquare prop)
                    ? AssetLoader.awtColorFor(prop.getColorGroup())
                    : new Color(85, 130, 175);

            drawRoundedGlassPanel(g, dx, dy, 502, 66, 12, new Color(24, 35, 52), border);
            g.setColor(cgCol);
            g.fillRoundRect(dx + 10, dy + 10, 12, 46, 4, 4);

            drawOutlinedText(g, "#" + asset.getPosition() + " " + asset.getName(), dx + 32, dy + 28, F_MED, Color.WHITE, Color.BLACK);
            String ownerStr = (owner == null)
                    ? ((asset instanceof PropertySquare) ? "Cấp 0 (Chưa sở hữu)" : "Chưa có chủ")
                    : ("Chủ: " + owner.getName());
            String extra = asset.isMortgaged() ? " • [ĐANG THẾ CHẤP]"
                    : ((owner != null && asset instanceof PropertySquare prop) ? (" • " + formatPropertyLevelShort(prop)) : "");
            g.setFont(F_SMALL);
            g.setColor(owner == null ? Color.LIGHT_GRAY : new Color(185, 232, 255));
            g.drawString(ownerStr + extra, dx + 32, dy + 50);

            String priceTxt = "Giá $" + asset.getPrice() + " • Thuê " + formatAssetRentLabel(asset, state.getCurrentPlayer());
            FontMetrics fm = g.getFontMetrics();
            drawOutlinedText(g, priceTxt, dx + 488 - fm.stringWidth(priceTxt), dy + 40, F_SMALL,
                    new Color(255, 222, 95), Color.BLACK);
        }

        if (totalPages > 1) {
            drawCenteredOutlinedText(g, "Trang " + (state.viewPage + 1) + "/" + totalPages,
                    mx + 158, my + mh - 54, 118, 40, F_SMALL, Color.WHITE, Color.BLACK);
        }
    }
}
