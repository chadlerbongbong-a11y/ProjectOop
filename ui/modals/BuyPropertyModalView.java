package ProjectOop.ui.modals;

import ProjectOop.player.Player;
import ProjectOop.square.AssetSquare;
import ProjectOop.square.PropertySquare;
import ProjectOop.square.RailroadSquare;
import ProjectOop.square.Square;
import ProjectOop.ui.AssetLoader;
import ProjectOop.ui.Hotspot;
import ProjectOop.ui.UIController;
import ProjectOop.ui.UIViewState;
import ProjectOop.ui.UIViewState.PlayerProfile;

import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Font;
import java.awt.GradientPaint;
import java.awt.Graphics2D;
import java.awt.image.BufferedImage;
import java.util.List;

import static ProjectOop.ui.UIRenderer.*;

/**
 * Modal mua đất nền / nhà ga / tiện ích hoặc nâng cấp nhà khi đáp chân vào ô tài sản.
 */
public class BuyPropertyModalView {

    private final AssetLoader assets;
    private final UIViewState state;
    private final UIController controller;

    public BuyPropertyModalView(AssetLoader assets, UIViewState state, UIController controller) {
        this.assets = assets;
        this.state = state;
        this.controller = controller;
    }

    public void buildHotspots(List<Hotspot> hotspots, Runnable rebuildCallback) {
        Player activeP = state.getCurrentPlayer();
        Square sq = (activeP != null && state.getBoard() != null)
                ? state.getBoard().getSquare(activeP.getPosition())
                : null;
        if (activeP == null || !(sq instanceof AssetSquare assetSq)) {
            hotspots.add(new Hotspot("modal_skip_buy", 854, 536, 166, 56,
                    controller::onFinishModal,
                    (g, h) -> drawButton3D(g, h, "⏭ BỎ QUA", new Color(95, 108, 128), true)));
            return;
        }

        if (sq instanceof PropertySquare prop) {
            int allowedLevel = (prop.getOwner() == null) ? 0 : Math.min(5, prop.getHouseLevel() + 1);
            state.selectedBuildLevel = allowedLevel;

            for (int lvl = 0; lvl <= 5; lvl++) {
                final int level = lvl;
                int col = lvl % 3;
                int row = lvl / 3;
                double lx = 472 + col * 186;
                double ly = 194 + row * 144;
                hotspots.add(new Hotspot("build_lvl_" + lvl, lx, ly, 176, 136, () -> {
                    if (level == allowedLevel) {
                        state.selectedBuildLevel = allowedLevel;
                    } else if (prop.getOwner() == null) {
                        state.showBoardNotice("⚠️ Lần đầu chỉ được mua Cấp 0 (Đất trống). Nâng nhà sau khi đủ bộ màu!");
                    } else if (level <= prop.getHouseLevel()) {
                        state.showBoardNotice("ℹ️ Ô đất đã đạt Cấp " + prop.getHouseLevel() + ".");
                    } else {
                        state.showBoardNotice("⚠️ Chỉ được nâng từng cấp kế tiếp (cần lên Cấp " + allowedLevel + " trước)!");
                    }
                    rebuildCallback.run();
                }, (g, h) -> drawBuildingLevelCard(g, h, prop, level, allowedLevel)));
            }
        }

        boolean isOwnedUpgrade = (sq instanceof PropertySquare prop && prop.getOwner() == activeP);
        int cost = (sq instanceof PropertySquare prop)
                ? (isOwnedUpgrade ? prop.getHouseCost() : prop.getPrice())
                : assetSq.getPrice();
        boolean canConfirm = (sq instanceof PropertySquare prop)
                ? (isOwnedUpgrade ? prop.canUpgrade(activeP) : prop.canBuy(activeP))
                : assetSq.canBuy(activeP);

        String buyLabel;
        if (sq instanceof PropertySquare) {
            if (isOwnedUpgrade) {
                String targetName = (state.selectedBuildLevel == 5) ? "KHÁCH SẠN" : ("NHÀ CẤP " + state.selectedBuildLevel);
                buyLabel = "✓ NÂNG LÊN " + targetName + " ($" + cost + ")";
            } else {
                buyLabel = "✓ MUA ĐẤT NỀN (0 NHÀ) ($" + cost + ")";
            }
        } else {
            buyLabel = "✓ MUA " + sq.getName().toUpperCase() + " ($" + cost + ")";
        }

        hotspots.add(new Hotspot("modal_confirm_buy", 472, 536, 366, 56,
                controller::onConfirmBuyOrUpgrade,
                (g, h) -> drawButton3D(g, h, buyLabel,
                        canConfirm ? new Color(45, 185, 75) : new Color(105, 110, 120), canConfirm)));

        hotspots.add(new Hotspot("modal_skip_buy", 854, 536, 166, 56,
                controller::onFinishModal,
                (g, h) -> drawButton3D(g, h, "⏭ BỎ QUA", new Color(95, 108, 128), true)));
    }

    public void paint(Graphics2D g) {
        g.setColor(new Color(4, 8, 16, 175));
        g.fillRect(0, 0, LOGICAL_W, LOGICAL_H);

        int mx = 220, my = 92, mw = 840, mh = 528;
        drawRoundedGlassPanel(g, mx, my, mw, mh, 20, new Color(20, 28, 42, 248), new Color(245, 195, 65));

        PlayerProfile activeSlot = state.getActiveProfile();
        if (activeSlot == null || activeSlot.player == null || state.getBoard() == null) return;
        Player activeP = activeSlot.player;
        Square sq = state.getBoard().getSquare(activeP.getPosition());
        if (!(sq instanceof AssetSquare asset)) return;

        Color headerCol = (sq instanceof PropertySquare prop)
                ? AssetLoader.awtColorFor(prop.getColorGroup())
                : new Color(75, 125, 175);

        g.setPaint(new GradientPaint(mx + 14, my + 12, headerCol, mx + mw - 14, my + 66, headerCol.darker()));
        g.fillRoundRect(mx + 14, my + 12, mw - 28, 56, 12, 12);
        String title = (asset.getOwner() == null ? "MUA BẤT ĐỘNG SẢN: " : "NÂNG CẤP NHÀ: ") + sq.getName().toUpperCase();
        drawCenteredOutlinedText(g, title, mx + 14, my + 12, mw - 28, 56, F_TITLE, Color.WHITE, Color.BLACK);

        BufferedImage sqCard = assets.get(AssetLoader.UPRIGHT_CARD_FILES[sq.getPosition()]);
        if (sqCard != null) {
            g.setColor(new Color(0, 0, 0, 120));
            g.fillRoundRect(mx + 42, my + 92, 202, 318, 12, 12);
            drawSharpImage(g, assets, sqCard, mx + 36, my + 86, 202, 318);
            g.setColor(new Color(220, 195, 110));
            g.setStroke(new BasicStroke(2.5f));
            g.drawRoundRect(mx + 36, my + 86, 202, 318, 12, 12);
        }

        drawRoundedGlassPanel(g, mx + 36, my + 420, 202, 80, 12,
                new Color(14, 22, 34), AssetLoader.TOKEN_COLORS[activeSlot.tokenIdx]);
        drawCenteredOutlinedText(g, activeP.getName(), mx + 36, my + 424, 202, 32, F_MED, Color.WHITE, Color.BLACK);
        drawCenteredOutlinedText(g, "Số dư: $" + activeP.getBalance(), mx + 36, my + 458, 202, 34, F_TITLE,
                new Color(255, 220, 75), Color.BLACK);

        if (sq instanceof PropertySquare prop) {
            String headHint = (prop.getOwner() == null)
                    ? "BƯỚC ĐẦU: CHỈ MUA ĐẤT NỀN CẤP 0 (Nâng nhà từ lượt quay lại sau khi đủ bộ màu):"
                    : "NÂNG CẤP TỪNG BƯỚC (Hiện tại: Cấp " + prop.getHouseLevel()
                            + " ➔ Kế tiếp: " + (prop.getHouseLevel() + 1 == 5 ? "Khách Sạn" : "Cấp " + (prop.getHouseLevel() + 1)) + "):";
            drawOutlinedText(g, headHint,
                    mx + 252, my + 94, uiFont(Font.BOLD, 12), new Color(255, 225, 110), Color.BLACK);

            if (prop.getOwner() == activeP && !prop.canUpgrade(activeP)) {
                String reason = prop.getUpgradeBlockReason(activeP);
                if (reason != null) {
                    g.setColor(new Color(145, 52, 26, 235));
                    g.fillRoundRect(mx + 252, 479, 548, 24, 8, 8);
                    g.setColor(new Color(255, 175, 110));
                    g.setStroke(new BasicStroke(1.4f));
                    g.drawRoundRect(mx + 252, 479, 548, 24, 8, 8);
                    drawCenteredOutlinedText(g, "⚠ " + reason, mx + 254, 479, 544, 24,
                            uiFont(Font.BOLD, 11), Color.WHITE, Color.BLACK);
                }
            }
        } else {
            drawOutlinedText(g, "THÔNG TIN Ô ĐẶC BIỆT:", mx + 252, my + 104, F_MED,
                    new Color(255, 225, 110), Color.BLACK);
            drawRoundedGlassPanel(g, mx + 252, my + 130, 548, 280, 14, new Color(28, 38, 56), new Color(95, 155, 215));
            drawCenteredOutlinedText(g, sq.getName(), mx + 252, my + 180, 548, 44, F_BIG, Color.WHITE, Color.BLACK);
            drawCenteredOutlinedText(g, "Giá mua: $" + asset.getPrice() + "  •  Loại: "
                    + ((sq instanceof RailroadSquare) ? "Ga Tàu Hỏa" : "Công Ty Tiện Ích"),
                    mx + 252, my + 245, 548, 36, F_MED, new Color(175, 230, 255), Color.BLACK);
            String rentRule = (sq instanceof RailroadSquare)
                    ? "Tiền thuê theo số ga: $25 / $50 / $100 / $200"
                    : "Tiền thuê: 4× xúc xắc (1 công ty) • 10× xúc xắc (2 công ty)";
            drawCenteredOutlinedText(g, rentRule,
                    mx + 252, my + 292, 548, 32, F_SMALL, new Color(255, 220, 120), Color.BLACK);
        }

        if (state.passedGoThisTurn && state.passGoRewardThisTurn > 0) {
            g.setColor(new Color(22, 132, 62, 235));
            g.fillRoundRect(mx + 252, 507, 548, 24, 10, 10);
            g.setColor(new Color(125, 245, 165));
            g.setStroke(new BasicStroke(1.5f));
            g.drawRoundRect(mx + 252, 507, 548, 24, 10, 10);
            drawCenteredOutlinedText(g,
                    "★ ĐÃ CỘNG +$" + state.passGoRewardThisTurn + " LƯƠNG KHI ĐI QUA Ô BẮT ĐẦU (GO)!",
                    mx + 252, 507, 548, 24, F_TINY, Color.WHITE, Color.BLACK);
        }
    }

    private void drawBuildingLevelCard(Graphics2D g, Hotspot h, PropertySquare prop, int level, int allowedLevel) {
        applyTransform(g, h, () -> {
            int x = (int) h.bounds.getX(), y = (int) h.bounds.getY();
            int w = (int) h.bounds.getWidth(), height = (int) h.bounds.getHeight();
            Player activeP = state.getCurrentPlayer();
            boolean unowned = (prop.getOwner() == null);
            boolean alreadyBuilt = (!unowned && prop.getOwner() == activeP && level <= prop.getHouseLevel());
            boolean isTarget = (level == allowedLevel);
            boolean isLocked = (level > allowedLevel);
            boolean canAct = isTarget && (unowned ? prop.canBuy(activeP) : prop.canUpgrade(activeP));
            int stepCost = (unowned && level == 0) ? prop.getPrice() : prop.getHouseCost();

            Color bg = isTarget
                    ? (canAct ? new Color(46, 68, 44, 245) : new Color(56, 48, 38, 240))
                    : (alreadyBuilt ? new Color(26, 48, 38, 230) : new Color(24, 30, 42, 215));
            Color border = isTarget
                    ? (canAct ? new Color(255, 215, 55) : new Color(235, 145, 55))
                    : (alreadyBuilt ? new Color(75, 175, 105) : new Color(65, 80, 105));
            drawRoundedGlassPanel(g, x, y, w, height, 14, bg, border);

            String[] capNames = {
                "Đất Trống (0 Nhà)",
                "Nhà Cấp 1 (1 Nhà)",
                "Nhà Cấp 2 (2 Nhà)",
                "Nhà Cấp 3 (3 Nhà)",
                "Nhà Cấp 4 (4 Nhà)",
                "Khách Sạn (Cấp 5)"
            };

            Color titleCol = isTarget ? new Color(255, 225, 85)
                    : (isLocked ? new Color(155, 165, 180) : (level == 5 ? new Color(255, 165, 165) : Color.WHITE));
            drawCenteredOutlinedText(g, capNames[level], x + 6, y + 6, w - 12, 22, F_SMALL, titleCol, Color.BLACK);

            if (level == 0) {
                BufferedImage landImg = assets.get("square/assets/cap_1_dat_nen.png");
                if (landImg != null) {
                    drawSharpImage(g, assets, landImg, x + (w - 44) / 2, y + 32, 44, 44);
                }
            } else if (level <= 4) {
                BufferedImage houseImg = assets.get("square/assets/house.png");
                int hSz = (level <= 3) ? 28 : 24;
                int hGap = (level <= 3) ? 6 : 4;
                int totalW = level * hSz + (level - 1) * hGap;
                int hx = x + (w - totalW) / 2;
                int hy = y + 34 + (40 - hSz) / 2;
                for (int k = 0; k < level; k++) {
                    if (houseImg != null) {
                        drawSharpImage(g, assets, houseImg, hx + k * (hSz + hGap), hy, hSz, hSz);
                    }
                }
            } else {
                BufferedImage hotelImg = assets.get("square/assets/hotel.png");
                if (hotelImg != null) {
                    drawSharpImage(g, assets, hotelImg, x + (w - 46) / 2, y + 32, 46, 46);
                }
            }

            if (alreadyBuilt) {
                drawCenteredOutlinedText(g, "✓ Đã đạt cấp này", x + 6, y + 86, w - 12, 26,
                        F_SMALL, new Color(115, 235, 145), Color.BLACK);
            } else if (isLocked) {
                String lockText = unowned ? "🔒 Mua Cấp 0 trước" : ("🔒 Lên Cấp " + allowedLevel + " trước");
                drawCenteredOutlinedText(g, lockText, x + 6, y + 84, w - 12, 20,
                        F_TINY, new Color(185, 195, 210), Color.BLACK);
                drawCenteredOutlinedText(g,
                        "Thuê dự kiến: $" + prop.getRentAtLevel(level),
                        x + 6, y + 106, w - 12, 20, F_TINY,
                        new Color(165, 185, 205), Color.BLACK);
            } else {
                String costText = unowned
                        ? (activeP.getBalance() >= stepCost ? ("Giá đất: $" + stepCost) : ("Cần $" + stepCost + " (Thiếu)"))
                        : (canAct ? ("Nâng cấp: $" + stepCost) : (activeP.getBalance() < stepCost ? "Thiếu $" + stepCost : "Chưa đủ ĐK nâng"));
                drawCenteredOutlinedText(g, costText, x + 6, y + 84, w - 12, 20, F_TINY,
                        canAct ? new Color(175, 230, 255) : new Color(255, 145, 125), Color.BLACK);
                drawCenteredOutlinedText(g,
                        "Tiền thuê: $" + prop.getRentAtLevel(level),
                        x + 6, y + 106, w - 12, 20, F_SMALL,
                        new Color(255, 215, 110), Color.BLACK);
            }

            if (canAct) {
                g.setColor(new Color(45, 195, 65));
                g.fillOval(x + w - 26, y + height - 26, 20, 20);
                drawCenteredOutlinedText(g, "✓", x + w - 26, y + height - 26, 20, 20,
                        uiFont(Font.BOLD, 11), Color.WHITE, Color.BLACK);
            }
        });
    }
}
