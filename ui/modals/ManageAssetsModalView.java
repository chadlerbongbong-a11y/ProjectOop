package ProjectOop.ui.modals;

import ProjectOop.player.Player;
import ProjectOop.square.AssetSquare;
import ProjectOop.square.ColorGroup;
import ProjectOop.square.PropertySquare;
import ProjectOop.square.RailroadSquare;
import ProjectOop.ui.AssetLoader;
import ProjectOop.ui.Hotspot;
import ProjectOop.ui.UIController;
import ProjectOop.ui.UIViewState;

import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.FontMetrics;
import java.awt.GradientPaint;
import java.awt.Graphics2D;
import java.awt.image.BufferedImage;
import java.util.List;

import static ProjectOop.ui.UIRenderer.*;

/**
 * Modal Quản lý tài sản cá nhân: nâng cấp nhà, bán nhà, thế chấp và chuộc lại tài sản.
 */
public class ManageAssetsModalView {

    private final AssetLoader assets;
    private final UIViewState state;
    private final UIController controller;

    public ManageAssetsModalView(AssetLoader assets, UIViewState state, UIController controller) {
        this.assets = assets;
        this.state = state;
        this.controller = controller;
    }

    public void buildHotspots(List<Hotspot> hotspots, Runnable rebuildCallback) {
        int mx = 150, my = 86, mw = 980, mh = 524;
        Player activeP = state.getCurrentPlayer();
        if (activeP != null) {
            List<AssetSquare> owned = activeP.getOwnedAssets();
            int pageSize = 7;
            int totalPages = Math.max(1, (owned.size() + pageSize - 1) / pageSize);
            if (state.managePage >= totalPages) state.managePage = totalPages - 1;
            if (state.managePage < 0) state.managePage = 0;

            if (!owned.isEmpty()) {
                if (state.manageSelectedIdx >= owned.size()) state.manageSelectedIdx = 0;
                int start = state.managePage * pageSize;
                int end = Math.min(owned.size(), start + pageSize);
                for (int i = start; i < end; i++) {
                    final int idx = i;
                    int row = i - start;
                    int iy = my + 78 + row * 52;
                    hotspots.add(new Hotspot("manage_item_" + i, mx + 24, iy, 444, 46, () -> {
                        state.manageSelectedIdx = idx;
                        state.manageFeedback = "";
                        rebuildCallback.run();
                    }, null));
                }

                if (totalPages > 1) {
                    hotspots.add(new Hotspot("manage_prev", mx + 24, my + 452, 110, 38, () -> {
                        if (state.managePage > 0) {
                            state.managePage--;
                            state.manageSelectedIdx = state.managePage * pageSize;
                            rebuildCallback.run();
                        }
                    }, (g, h) -> drawButton3D(g, h, "◀ Trước", new Color(55, 75, 105), state.managePage > 0)));

                    hotspots.add(new Hotspot("manage_next", mx + 358, my + 452, 110, 38, () -> {
                        if (state.managePage < totalPages - 1) {
                            state.managePage++;
                            state.manageSelectedIdx = state.managePage * pageSize;
                            rebuildCallback.run();
                        }
                    }, (g, h) -> drawButton3D(g, h, "Sau ▶", new Color(55, 75, 105), state.managePage < totalPages - 1)));
                }

                AssetSquare sel = owned.get(state.manageSelectedIdx);
                if (sel instanceof PropertySquare prop) {
                    boolean canUp = prop.canUpgrade(activeP);
                    hotspots.add(new Hotspot("manage_upgrade", mx + 498, my + 340, 212, 46,
                            () -> controller.onManageUpgrade(prop),
                            (g, h) -> drawButton3D(g, h, "▲ Nâng cấp (-$" + prop.getHouseCost() + ")",
                                    canUp ? new Color(45, 165, 85) : new Color(90, 98, 112), canUp)));

                    boolean canDown = prop.canSellHouse(activeP);
                    int refund = prop.getSellHouseRefund();
                    hotspots.add(new Hotspot("manage_downgrade", mx + 724, my + 340, 212, 46,
                            () -> controller.onManageSellHouse(prop),
                            (g, h) -> drawButton3D(g, h, "▼ Bán nhà (+$" + refund + ")",
                                    canDown ? new Color(210, 130, 35) : new Color(90, 98, 112), canDown)));
                }

                boolean isMortgaged = sel.isMortgaged();
                boolean canMortAction = isMortgaged ? sel.canUnmortgage(activeP) : sel.canMortgage(activeP);
                String mortLabel = isMortgaged
                        ? ("✓ Chuộc lại (-$" + sel.getUnmortgageCost() + ")")
                        : ("◆ Thế chấp (+$" + sel.getMortgageValue() + ")");

                hotspots.add(new Hotspot("manage_mortgage", mx + 498, my + 398, 438, 46,
                        () -> controller.onManageToggleMortgage(sel),
                        (g, h) -> drawButton3D(g, h, mortLabel,
                                canMortAction ? new Color(55, 115, 175) : new Color(95, 100, 112), canMortAction)));
            }
        }

        hotspots.add(new Hotspot("manage_close", mx + mw - 184, my + mh - 56, 160, 42,
                controller::closeCurrentDockModal,
                (g, h) -> drawButton3D(g, h, "✕ ĐÓNG", new Color(165, 65, 65), true)));
    }

    public void paint(Graphics2D g) {
        g.setColor(new Color(4, 8, 16, 178));
        g.fillRect(0, 0, LOGICAL_W, LOGICAL_H);

        int mx = 150, my = 86, mw = 980, mh = 524;
        drawRoundedGlassPanel(g, mx, my, mw, mh, 20, new Color(18, 28, 44, 248), new Color(65, 195, 205));

        Player activeP = state.getCurrentPlayer();
        if (activeP == null) return;
        g.setPaint(new GradientPaint(mx + 14, my + 12, new Color(36, 115, 130), mx + mw - 14, my + 60, new Color(22, 68, 86)));
        g.fillRoundRect(mx + 14, my + 12, mw - 28, 48, 12, 12);
        drawOutlinedText(g, "QUẢN LÝ TÀI SẢN CÁ NHÂN — " + activeP.getName().toUpperCase(),
                mx + 30, my + 43, F_TITLE, Color.WHITE, Color.BLACK);
        String balStr = "Tiền mặt: $" + activeP.getBalance() + "  •  Tổng TS: $" + activeP.getTotalAssetValue();
        g.setFont(F_MED);
        FontMetrics bfm = g.getFontMetrics();
        drawOutlinedText(g, balStr, mx + mw - 30 - bfm.stringWidth(balStr), my + 42, F_MED, new Color(255, 228, 105), Color.BLACK);

        List<AssetSquare> owned = activeP.getOwnedAssets();
        if (owned.isEmpty()) {
            drawRoundedGlassPanel(g, mx + 24, my + 78, mw - 48, mh - 150, 14, new Color(24, 36, 54), new Color(70, 100, 135));
            drawCenteredOutlinedText(g, activeP.getName() + " hiện chưa sở hữu bất động sản nào!",
                    mx + 24, my + 180, mw - 48, 42, F_TITLE, new Color(255, 220, 105), Color.BLACK);
            drawCenteredOutlinedText(g, "Hãy đổ xúc xắc và dừng chân ở ô đất trống để mua & xây nhà, khách sạn.",
                    mx + 24, my + 230, mw - 48, 34, F_MED, new Color(185, 220, 250), Color.BLACK);
            return;
        }

        int pageSize = 7;
        int totalPages = Math.max(1, (owned.size() + pageSize - 1) / pageSize);
        int start = state.managePage * pageSize;
        int end = Math.min(owned.size(), start + pageSize);

        for (int i = start; i < end; i++) {
            AssetSquare asset = owned.get(i);
            int row = i - start;
            int iy = my + 78 + row * 52;
            boolean selected = (i == state.manageSelectedIdx);
            Color cgCol = (asset instanceof PropertySquare prop)
                    ? AssetLoader.awtColorFor(prop.getColorGroup())
                    : new Color(95, 135, 185);

            drawRoundedGlassPanel(g, mx + 24, iy, 444, 46, 10,
                    selected ? new Color(46, 62, 86) : new Color(24, 34, 50),
                    selected ? new Color(255, 215, 65) : new Color(65, 90, 120));
            g.setColor(cgCol);
            g.fillRoundRect(mx + 32, iy + 8, 10, 30, 4, 4);

            drawOutlinedText(g, "#" + asset.getPosition() + " " + asset.getName(), mx + 52, iy + 28,
                    F_MED, Color.WHITE, Color.BLACK);

            String rightTag = asset.isMortgaged() ? "[THẾ CHẤP]"
                    : (asset instanceof PropertySquare prop ? formatPropertyLevelShort(prop) : "Đặc biệt");
            Color tagCol = asset.isMortgaged() ? new Color(255, 115, 115) : new Color(145, 235, 175);
            g.setFont(F_SMALL);
            FontMetrics fm = g.getFontMetrics();
            drawOutlinedText(g, rightTag, mx + 454 - fm.stringWidth(rightTag), iy + 28, F_SMALL, tagCol, Color.BLACK);
        }

        if (totalPages > 1) {
            drawCenteredOutlinedText(g, "Trang " + (state.managePage + 1) + "/" + totalPages,
                    mx + 140, my + 452, 210, 38, F_SMALL, Color.LIGHT_GRAY, Color.BLACK);
        }

        AssetSquare sel = owned.get(Math.min(state.manageSelectedIdx, owned.size() - 1));
        drawRoundedGlassPanel(g, mx + 486, my + 78, 466, 376, 14, new Color(24, 34, 52), new Color(80, 125, 175));

        BufferedImage cardImg = assets.get(AssetLoader.UPRIGHT_CARD_FILES[sel.getPosition()]);
        if (cardImg != null) {
            drawSharpImage(g, assets, cardImg, mx + 502, my + 94, 142, 224);
            g.setColor(new Color(220, 195, 110));
            g.setStroke(new BasicStroke(2f));
            g.drawRoundRect(mx + 502, my + 94, 142, 224, 10, 10);
        }

        int infoX = mx + 662;
        drawOutlinedText(g, sel.getName().toUpperCase(), infoX, my + 120, F_TITLE, new Color(255, 225, 95), Color.BLACK);
        g.setFont(F_SMALL);
        g.setColor(new Color(195, 228, 255));
        g.drawString("Vị trí: Ô #" + sel.getPosition() + "   •   Giá gốc: $" + sel.getPrice(), infoX, my + 148);
        g.drawString("Tiền thuê thu được: " + formatAssetRentLabel(sel, activeP), infoX, my + 174);
        g.drawString("Thế chấp nhận: +$" + sel.getMortgageValue() + "   •   Chuộc: -$" + sel.getUnmortgageCost(), infoX, my + 200);

        if (sel instanceof PropertySquare prop) {
            ColorGroup cg = prop.getColorGroup();
            int ownedInGroup = (cg != null) ? activeP.getOwnedPropertiesByColorGroup(cg).size() : 0;
            int totalInGroup = (cg != null) ? cg.getTotalProperties() : 0;
            String cgLabel = (cg != null) ? cg.getDisplayName() : "Không rõ";

            g.setColor(new Color(255, 215, 110));
            g.drawString("Hiện tại: " + formatPropertyLevelFull(prop), infoX, my + 228);
            g.drawString("Chi phí nâng nhà: $" + prop.getHouseCost() + " / cấp", infoX, my + 252);
            g.setColor(activeP.hasFullColorGroup(cg) ? new Color(115, 235, 145) : new Color(255, 175, 120));
            drawSmartString(g, "Bộ màu " + cgLabel + ": " + ownedInGroup + "/" + totalInGroup
                    + (activeP.hasFullColorGroup(cg) ? " (Đủ bộ ✓)" : " (Chưa đủ bộ)"), infoX, my + 276, F_SMALL);

            if (prop.getHouseLevel() < 5 && !prop.canUpgrade(activeP)) {
                String reason = prop.getUpgradeBlockReason(activeP);
                if (reason != null) {
                    g.setFont(F_TINY);
                    g.setColor(new Color(255, 155, 110));
                    List<String> warnLines = wrapText("⚠ " + reason, g.getFontMetrics(), 278);
                    for (int wi = 0; wi < Math.min(2, warnLines.size()); wi++) {
                        drawSmartString(g, warnLines.get(wi), infoX, my + 302 + wi * 16, F_TINY);
                    }
                }
            }
        } else {
            g.setColor(new Color(165, 225, 200));
            g.drawString("Loại: " + ((sel instanceof RailroadSquare) ? "Ga Tàu Hỏa" : "Công Ty Tiện Ích"), infoX, my + 230);
        }

        if (state.manageFeedback != null && !state.manageFeedback.isEmpty()) {
            drawCenteredOutlinedText(g, state.manageFeedback, mx + 24, my + mh - 52, mw - 230, 34,
                    F_SMALL, new Color(255, 230, 115), Color.BLACK);
        }
    }
}
