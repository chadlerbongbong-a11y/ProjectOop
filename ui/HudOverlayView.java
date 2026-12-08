package ProjectOop.ui;

import ProjectOop.player.Player;
import ProjectOop.ui.UIViewState.PlayerProfile;

import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Font;
import java.awt.FontMetrics;
import java.awt.GradientPaint;
import java.awt.Graphics2D;
import java.awt.Polygon;
import java.awt.geom.Rectangle2D;
import java.awt.image.BufferedImage;
import java.util.List;

import static ProjectOop.ui.UIRenderer.*;

/**
 * View thanh trạng thái người chơi phía trên và khay 4 nút điều khiển phía dưới màn hình.
 */
public class HudOverlayView {

    private final AssetLoader assets;
    private final UIViewState state;
    private final UIController controller;

    public HudOverlayView(AssetLoader assets, UIViewState state, UIController controller) {
        this.assets = assets;
        this.state = state;
        this.controller = controller;
    }

    public Rectangle2D.Double getTopPillBounds(int idx) {
        int n = state.playerCount;
        int pillW = (n <= 4) ? 216 : (n == 5 ? 182 : 154);
        int gap = (n <= 4) ? 18 : (n == 5 ? 12 : 8);
        int totalW = n * pillW + (n - 1) * gap;
        int startX = (LOGICAL_W - totalW) / 2;
        return new Rectangle2D.Double(startX + idx * (pillW + gap), 10, pillW, 62);
    }

    public void buildMainHudHotspots(List<Hotspot> hotspots) {
        hotspots.add(new Hotspot("bp_reset", 14, 16, 118, 38,
                controller::backToSelectPlayers,
                (g, h) -> drawButton3D(g, h, "↩ Đổi người", new Color(55, 70, 95), true)));

        hotspots.add(new Hotspot("bp_color", 1134, 16, 132, 38,
                controller::cycleActivePlayerToken,
                (g, h) -> drawButton3D(g, h, "● Màu quân cờ", new Color(50, 62, 82), true)));

        for (int i = 0; i < state.playerCount; i++) {
            final int idx = i;
            Rectangle2D.Double r = getTopPillBounds(i);
            hotspots.add(new Hotspot("top_pill_" + i, r.x, r.y, r.width, r.height,
                    () -> controller.openViewAllAssetsModal(idx), null));
        }

        hotspots.add(new Hotspot("btn_dock_manage", 335, 620, 136, 86,
                controller::openManageAssetsModal,
                (g, h) -> applyTransform(g, h, () -> drawDockButtonVisual(
                        g, (int) h.bounds.getX(), (int) h.bounds.getY(), (int) h.bounds.getWidth(), (int) h.bounds.getHeight(),
                        1, "QUẢN LÝ TS", "CÁ NHÂN", new Color(46, 118, 128), true))));

        hotspots.add(new Hotspot("btn_dock_view_all", 493, 620, 136, 86,
                () -> controller.openViewAllAssetsModal(-1),
                (g, h) -> applyTransform(g, h, () -> drawDockButtonVisual(
                        g, (int) h.bounds.getX(), (int) h.bounds.getY(), (int) h.bounds.getWidth(), (int) h.bounds.getHeight(),
                        2, "XEM TÀI SẢN", "TẤT CẢ", new Color(215, 148, 35), true))));

        hotspots.add(new Hotspot("btn_dock_trade", 651, 620, 136, 86,
                controller::openTradeModal,
                (g, h) -> applyTransform(g, h, () -> drawDockButtonVisual(
                        g, (int) h.bounds.getX(), (int) h.bounds.getY(), (int) h.bounds.getWidth(), (int) h.bounds.getHeight(),
                        3, "GIAO DỊCH", "TRADING", new Color(220, 125, 35), state.getActivePlayerCount() > 1))));

        boolean canEndTurn = controller.canEndTurn();
        hotspots.add(new Hotspot("btn_dock_end_turn", 809, 620, 136, 86, () -> {
            if (!controller.canEndTurn()) {
                state.showBoardNotice("⚠️ Bạn phải tung xúc xắc xong mới được kết thúc lượt!");
                return;
            }
            controller.onEndTurn();
        }, (g, h) -> applyTransform(g, h, () -> drawDockButtonVisual(
                g, (int) h.bounds.getX(), (int) h.bounds.getY(), (int) h.bounds.getWidth(), (int) h.bounds.getHeight(),
                4, "KẾT THÚC", "END TURN",
                canEndTurn ? new Color(42, 135, 235) : new Color(52, 72, 102), canEndTurn))));
    }

    public void paintTopPlayersBar(Graphics2D g) {
        Font fTotal = uiFont(Font.BOLD, 11);
        int highlightIdx = state.getActiveProfileIndex();
        if (state.subState == UIViewState.BoardSubState.MODAL_GAME_OVER) {
            Player winner = state.getWinner();
            PlayerProfile winProf = state.findProfile(winner);
            highlightIdx = (winProf != null) ? state.profiles.indexOf(winProf) : -1;
        }
        for (int i = 0; i < state.playerCount; i++) {
            Rectangle2D.Double r = getTopPillBounds(i);
            int x = (int) r.x, y = (int) r.y, w = (int) r.width, h = (int) r.height;
            PlayerProfile slot = state.profiles.get(i);
            Player p = slot.player;
            Color pCol = AssetLoader.TOKEN_COLORS[slot.tokenIdx];
            boolean isTurn = (i == highlightIdx);
            boolean bankrupt = (p != null && p.isBankrupt());

            if (isTurn) {
                g.setColor(new Color(255, 225, 85, 95));
                g.fillRoundRect(x + 20, y + 1, w - 20, h - 2, 18, 18);
            }

            int px = x + 24;
            int py = y + 4;
            int pw = w - 24;
            int ph = h - 6;

            Color fillTop = bankrupt ? new Color(75, 80, 90) : pCol.brighter();
            Color fillBot = bankrupt ? new Color(42, 46, 54) : pCol.darker();
            g.setPaint(new GradientPaint(px, py, fillTop, px, py + ph, fillBot));
            g.fillRoundRect(px, py, pw, ph, 16, 16);

            g.setColor(isTurn ? new Color(255, 235, 90) : new Color(255, 255, 255, 165));
            g.setStroke(new BasicStroke(isTurn ? 2.6f : 1.4f));
            g.drawRoundRect(px, py, pw, ph, 16, 16);

            int avSize = (w >= 180) ? 54 : 46;
            int avY = y + (h - avSize) / 2;
            g.setColor(new Color(14, 22, 34, 220));
            g.fillOval(x, avY, avSize, avSize);
            BufferedImage tok = assets.get(AssetLoader.TOKEN_FILES[slot.tokenIdx]);
            if (tok != null) {
                drawSharpImage(g, assets, tok, x + 2, avY + 2, avSize - 4, avSize - 4);
            }
            g.setColor(isTurn ? new Color(255, 230, 85) : Color.WHITE);
            g.setStroke(new BasicStroke(isTurn ? 2.4f : 1.6f));
            g.drawOval(x, avY, avSize, avSize);

            int tx = x + avSize + 4;
            String nameText = slot.name.toUpperCase() + ((p != null && p.isInJail()) ? " [TÙ]" : "");
            drawOutlinedText(g, nameText, tx, py + 16, F_SMALL, Color.WHITE, new Color(15, 20, 30));

            if (bankrupt) {
                drawOutlinedText(g, "PHÁ SẢN", tx, py + 40, F_MED, new Color(255, 130, 130), Color.BLACK);
            } else {
                int cash = (p != null) ? p.getBalance() : 0;
                int totalAsset = (p != null) ? p.getTotalAssetValue() : 0;
                drawOutlinedText(g, "$" + cash, tx, py + 37,
                        (w >= 180) ? uiFont(Font.BOLD, 18) : F_MED,
                        new Color(255, 245, 175), new Color(15, 20, 30));
                drawOutlinedText(g, "Tổng TS: $" + totalAsset, tx, py + 52,
                        fTotal, new Color(215, 250, 235), new Color(10, 18, 28));
            }

            if (isTurn && state.passedGoThisTurn && state.passGoRewardThisTurn > 0) {
                int gx = px + pw - 68;
                int gy = py - 4;
                g.setColor(new Color(22, 165, 72));
                g.fillRoundRect(gx, gy, 66, 17, 8, 8);
                g.setColor(new Color(255, 235, 110));
                g.setStroke(new BasicStroke(1.4f));
                g.drawRoundRect(gx, gy, 66, 17, 8, 8);
                drawCenteredOutlinedText(g, "+$" + state.passGoRewardThisTurn + " GO",
                        gx, gy, 66, 17, uiFont(Font.BOLD, 10), Color.WHITE, Color.BLACK);
            }
        }
    }

    public void paintBottomControlDock(Graphics2D g) {
        g.setColor(new Color(0, 0, 0, 120));
        g.fillRoundRect(318, 632, 650, 74, 14, 14);
        g.setPaint(new GradientPaint(315, 628, new Color(155, 114, 76), 315, 702, new Color(102, 70, 44)));
        g.fillRoundRect(315, 628, 650, 74, 14, 14);
        g.setColor(new Color(218, 178, 122, 185));
        g.setStroke(new BasicStroke(2f));
        g.drawRoundRect(315, 628, 650, 74, 14, 14);

        boolean isGameOver = (state.subState == UIViewState.BoardSubState.MODAL_GAME_OVER);
        Player winner = isGameOver ? state.getWinner() : null;
        Player activeP = (isGameOver && winner != null) ? winner : state.getCurrentPlayer();
        PlayerProfile activeProfile = (isGameOver && winner != null) ? state.findProfile(winner) : state.getActiveProfile();
        String turnLine1 = (isGameOver && winner != null) ? "Người chiến thắng" : ("Lượt " + state.getTurnNumber() + " của");
        String turnLine2 = (activeP != null) ? activeP.getName() : "";

        Font fTurnTop = uiFont(Font.BOLD, 22);
        Font fTurnName = uiFont(Font.BOLD, 26);
        g.setFont(fTurnTop);
        FontMetrics fm1 = g.getFontMetrics();
        drawOutlinedText(g, turnLine1, 1254 - fm1.stringWidth(turnLine1), 658, fTurnTop, Color.WHITE, Color.BLACK);

        g.setFont(fTurnName);
        FontMetrics fm2 = g.getFontMetrics();
        Color nameCol = (activeProfile != null)
                ? AssetLoader.TOKEN_COLORS[activeProfile.tokenIdx].brighter()
                : Color.WHITE;
        drawOutlinedText(g, turnLine2, 1254 - fm2.stringWidth(turnLine2), 692, fTurnName, nameCol, Color.BLACK);
    }

    public void drawStaticDockButtons(Graphics2D g) {
        drawDockButtonVisual(g, 335, 620, 136, 86, 1, "QUẢN LÝ TS", "CÁ NHÂN", new Color(46, 118, 128), false);
        drawDockButtonVisual(g, 493, 620, 136, 86, 2, "XEM TÀI SẢN", "TẤT CẢ", new Color(215, 148, 35), false);
        drawDockButtonVisual(g, 651, 620, 136, 86, 3, "GIAO DỊCH", "TRADING", new Color(220, 125, 35), false);
        drawDockButtonVisual(g, 809, 620, 136, 86, 4, "KẾT THÚC", "END TURN", new Color(52, 95, 165), false);
    }

    private void drawDockButtonVisual(Graphics2D g, int x, int y, int w, int h, int kind,
                                      String line1, String line2, Color baseColor, boolean enabled) {
        Color cTop = enabled ? baseColor.brighter() : baseColor.darker();
        Color cBot = enabled ? baseColor.darker() : new Color(45, 52, 62);
        g.setColor(new Color(0, 0, 0, 130));
        g.fillRoundRect(x + 2, y + 4, w, h, 16, 16);
        g.setPaint(new GradientPaint(x, y, cTop, x, y + h, cBot));
        g.fillRoundRect(x, y, w, h, 16, 16);

        g.setColor(enabled ? new Color(255, 232, 150, 230) : new Color(120, 130, 145, 150));
        g.setStroke(new BasicStroke(enabled ? 2.4f : 1.5f));
        g.drawRoundRect(x, y, w, h, 16, 16);

        int icx = x + w / 2;
        int icy = y + 29;
        if (kind == 1) {
            g.setColor(new Color(45, 175, 95));
            g.fillRect(icx - 16, icy - 4, 24, 18);
            Polygon roof = new Polygon(new int[]{icx - 20, icx - 4, icx + 12}, new int[]{icy - 4, icy - 19, icy - 4}, 3);
            g.setColor(new Color(220, 62, 52));
            g.fillPolygon(roof);
            g.setColor(new Color(245, 210, 85));
            g.fillOval(icx + 4, icy - 2, 16, 16);
            g.setColor(new Color(60, 70, 85));
            g.fillOval(icx + 9, icy + 3, 6, 6);
        } else if (kind == 2) {
            g.setColor(new Color(250, 245, 228));
            g.fillRoundRect(icx - 22, icy - 14, 21, 28, 4, 4);
            g.fillRoundRect(icx + 1, icy - 14, 21, 28, 4, 4);
            g.setColor(new Color(65, 180, 105));
            g.fillRect(icx - 19, icy - 10, 15, 6);
            g.setColor(new Color(235, 105, 65));
            g.fillRect(icx + 4, icy - 10, 15, 6);
            g.setColor(new Color(85, 195, 245, 200));
            g.fillOval(icx + 2, icy - 4, 18, 18);
            g.setColor(new Color(45, 95, 165));
            g.setStroke(new BasicStroke(2.5f));
            g.drawOval(icx + 2, icy - 4, 18, 18);
            g.drawLine(icx + 17, icy + 11, icx + 25, icy + 19);
        } else if (kind == 3) {
            g.setColor(new Color(65, 195, 105));
            g.fillRoundRect(icx - 20, icy - 10, 24, 14, 4, 4);
            g.fillRoundRect(icx - 4, icy - 2, 24, 14, 4, 4);
            g.setColor(Color.WHITE);
            g.setStroke(new BasicStroke(2.4f));
            g.drawArc(icx - 18, icy - 16, 36, 32, 25, 130);
            g.drawArc(icx - 18, icy - 16, 36, 32, 205, 130);
        } else {
            g.setColor(Color.WHITE);
            g.setStroke(new BasicStroke(3.2f));
            g.drawArc(icx - 18, icy - 18, 36, 36, 40, 265);
            Polygon head = new Polygon(new int[]{icx + 10, icx + 20, icx + 17}, new int[]{icy - 16, icy - 16, icy - 6}, 3);
            g.fillPolygon(head);
            g.setColor(new Color(220, 48, 48));
            g.fillRoundRect(icx - 10, icy - 7, 11, 11, 3, 3);
            g.fillRoundRect(icx + 1, icy - 2, 11, 11, 3, 3);
        }

        Font fBtn = uiFont(Font.BOLD, 12);
        drawCenteredOutlinedText(g, line1, x + 4, y + 50, w - 8, 17, fBtn, Color.WHITE, Color.BLACK);
        drawCenteredOutlinedText(g, line2, x + 4, y + 66, w - 8, 16, F_TINY, new Color(255, 232, 145), Color.BLACK);
    }
}
