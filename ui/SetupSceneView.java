package ProjectOop.ui;

import ProjectOop.ui.UIViewState.PlayerProfile;

import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Component;
import java.awt.Composite;
import java.awt.AlphaComposite;
import java.awt.GradientPaint;
import java.awt.Graphics2D;
import java.awt.image.BufferedImage;
import java.util.List;
import java.util.Locale;

import static ProjectOop.ui.UIRenderer.*;

/**
 * View hiển thị Giai đoạn 1 (Chọn người chơi & màu quân) và Giai đoạn 2 (Tung xúc xắc phân lượt).
 */
public class SetupSceneView {

    private final AssetLoader assets;
    private final UIViewState state;
    private final UIController controller;
    private final Component dialogParent;

    public SetupSceneView(AssetLoader assets, UIViewState state, UIController controller, Component dialogParent) {
        this.assets = assets;
        this.state = state;
        this.controller = controller;
        this.dialogParent = dialogParent;
    }

    public void buildSelectPlayersHotspots(List<Hotspot> hotspots) {
        for (int i = 0; i < 5; i++) {
            final int count = 2 + i;
            double bx = 250 + i * 160;
            hotspots.add(new Hotspot("sel_count_" + count, bx, 128, 144, 52,
                    () -> controller.resetSetupPlayers(count),
                    (g, h) -> drawButton3D(g, h, count + " Người",
                            state.playerCount == count ? new Color(245, 165, 25) : new Color(45, 58, 78),
                            state.playerCount == count)));
        }

        int n = state.playerCount;
        double cardW = (n <= 4) ? 236 : (n == 5 ? 210 : 184);
        double gap = (n <= 4) ? 30 : (n == 5 ? 18 : 14);
        double startX = (LOGICAL_W - (n * cardW + (n - 1) * gap)) / 2.0;

        for (int i = 0; i < n; i++) {
            final int idx = i;
            double cx = startX + i * (cardW + gap);
            double cy = 222;
            double ch = 310;

            hotspots.add(new Hotspot("sel_player_" + i, cx, cy, cardW, ch - 52,
                    () -> controller.renamePlayer(idx, dialogParent),
                    (g, h) -> drawSelectPlayerCard(g, h, idx)));

            hotspots.add(new Hotspot("sel_token_" + i, cx + 14, cy + ch - 46, cardW - 28, 36,
                    () -> controller.cyclePlayerToken(idx),
                    (g, h) -> drawButton3D(g, h, "Đổi màu quân",
                            AssetLoader.TOKEN_COLORS[state.profiles.get(idx).tokenIdx], true)));
        }

        hotspots.add(new Hotspot("go_turn_order", 310, 585, 660, 74,
                controller::goToRollTurnOrder,
                (g, h) -> drawButton3D(g, h, "🎲  TIẾP TỤC: TUNG XÚC XẮC PHÂN ĐỊNH LƯỢT", new Color(240, 155, 18), true)));
    }

    public void buildRollOrderHotspots(List<Hotspot> hotspots) {
        hotspots.add(new Hotspot("order_back", 24, 18, 170, 44,
                controller::backToSelectPlayers,
                (g, h) -> drawButton3D(g, h, "◀ Chọn lại", new Color(55, 70, 95), true)));

        int n = state.playerCount;
        double cardW = (n <= 4) ? 236 : (n == 5 ? 210 : 184);
        double gap = (n <= 4) ? 30 : (n == 5 ? 18 : 14);
        double startX = (LOGICAL_W - (n * cardW + (n - 1) * gap)) / 2.0;

        for (int i = 0; i < n; i++) {
            final int idx = i;
            double cx = startX + i * (cardW + gap);
            hotspots.add(new Hotspot("order_card_" + i, cx, 152, cardW, 355,
                    () -> controller.rollOrderForSlot(idx),
                    (g, h) -> drawOrderPlayerCard(g, h, idx)));
        }

        if (!state.turnOrderReady) {
            hotspots.add(new Hotspot("roll_all_order", 380, 566, 520, 76,
                    controller::triggerTurnOrderRollAll,
                    (g, h) -> drawButton3D(g, h, "🎲  TUNG XÚC XẮC & TỰ ĐỘNG BẮT ĐẦU", new Color(245, 165, 20), true)));
        } else {
            hotspots.add(new Hotspot("enter_board_now", 430, 588, 420, 56,
                    controller::enterBoardWithRealGame,
                    (g, h) -> drawButton3D(g, h, "▶  VÀO BÀN NGAY", new Color(45, 185, 75), true)));
        }
    }

    private void paintBackdrop(Graphics2D g) {
        g.setPaint(new GradientPaint(0, 0, new Color(16, 30, 48), 0, LOGICAL_H, new Color(10, 18, 30)));
        g.fillRect(0, 0, LOGICAL_W, LOGICAL_H);
        BufferedImage board = assets.get("board/assets/board.png");
        if (board != null) {
            Composite old = g.getComposite();
            g.setComposite(AlphaComposite.getInstance(AlphaComposite.SRC_OVER, 0.14f));
            drawSharpImage(g, assets, board, (LOGICAL_W - 680) / 2, 20, 680, 680);
            g.setComposite(old);
        }
    }

    public void paintSelectPlayersScene(Graphics2D g, List<Hotspot> hotspots) {
        paintBackdrop(g);
        drawCenteredOutlinedText(g, "CỜ TỶ PHÚ VIỆT NAM — CHỌN SỐ NGƯỜI CHƠI",
                0, 26, LOGICAL_W, 44, F_BIG, new Color(255, 222, 85), Color.BLACK);
        drawCenteredOutlinedText(g, "Chạm vào thẻ để đổi tên người chơi • Đổi màu quân cờ tùy thích",
                0, 74, LOGICAL_W, 28, F_MED, new Color(185, 225, 250), Color.BLACK);

        drawRoundedGlassPanel(g, 36, 114, LOGICAL_W - 72, 444, 18,
                new Color(18, 28, 44, 210), new Color(75, 145, 205));

        for (Hotspot h : hotspots) {
            if (h.renderer != null) h.renderer.draw(g, h);
        }
    }

    private void drawSelectPlayerCard(Graphics2D g, Hotspot h, int idx) {
        applyTransform(g, h, () -> {
            int x = (int) h.bounds.getX(), y = (int) h.bounds.getY();
            int w = (int) h.bounds.getWidth(), fullH = (int) h.bounds.getHeight() + 52;
            PlayerProfile p = state.profiles.get(idx);
            Color col = AssetLoader.TOKEN_COLORS[p.tokenIdx];

            drawRoundedGlassPanel(g, x, y, w, fullH, 16, new Color(26, 36, 54, 235), col);

            g.setColor(col);
            g.fillRoundRect(x + 12, y + 12, 44, 34, 8, 8);
            drawCenteredOutlinedText(g, "P" + p.setupId, x + 12, y + 12, 44, 34, F_MED, Color.WHITE, Color.BLACK);
            drawCenteredOutlinedText(g, p.name + " ✎", x + 60, y + 12, w - 72, 34, F_TITLE, Color.WHITE, Color.BLACK);

            BufferedImage tok = assets.get(AssetLoader.TOKEN_FILES[p.tokenIdx]);
            if (tok != null) {
                int ts = Math.min(126, w - 34);
                drawSharpImage(g, assets, tok, x + (w - ts) / 2, y + 66, ts, ts);
            }

            drawCenteredOutlinedText(g, "Quân " + AssetLoader.TOKEN_NAMES[p.tokenIdx],
                    x, y + fullH - 86, w, 26, F_SMALL, new Color(210, 230, 250), Color.BLACK);
        });
    }

    public void paintRollTurnOrderScene(Graphics2D g, List<Hotspot> hotspots) {
        paintBackdrop(g);
        drawCenteredOutlinedText(g, "TUNG XÚC XẮC PHÂN ĐỊNH NGƯỜI ĐI ĐẦU / ĐI SAU",
                0, 24, LOGICAL_W, 42, F_BIG, new Color(255, 222, 85), Color.BLACK);

        String sub = state.turnOrderReady
                ? "Đã phân lượt theo điểm xúc xắc! Tự động bắt đầu trò chơi..."
                : "Bấm nút bên dưới để tung xúc xắc — sau khi tung hệ thống sẽ tự phân lượt và bắt đầu ngay!";
        drawCenteredOutlinedText(g, sub, 0, 72, LOGICAL_W, 30, F_MED,
                state.turnOrderReady ? new Color(115, 245, 165) : new Color(185, 225, 250), Color.BLACK);

        if (state.turnOrderReady) {
            int bw = 540, bh = 28;
            int bx = (LOGICAL_W - bw) / 2;
            int by = 532;
            double progress = 1.0 - (double) state.autoStartCountdownTicks / state.autoStartMaxTicks;
            g.setColor(new Color(16, 26, 40, 220));
            g.fillRoundRect(bx, by, bw, bh, 14, 14);
            g.setPaint(new GradientPaint(bx, by, new Color(55, 210, 95), bx + bw, by, new Color(255, 215, 55)));
            g.fillRoundRect(bx + 2, by + 2, Math.max(12, (int) ((bw - 4) * progress)), bh - 4, 12, 12);
            g.setColor(new Color(255, 235, 145));
            g.setStroke(new BasicStroke(2f));
            g.drawRoundRect(bx, by, bw, bh, 14, 14);

            double secsLeft = Math.max(0.0, state.autoStartCountdownTicks / 60.0);
            drawCenteredOutlinedText(g, String.format(Locale.US, "Đang vào bàn cờ sau %.1fs... (Đi đầu: %s)",
                    secsLeft, state.profiles.get(0).name), bx, by, bw, bh, F_SMALL, Color.WHITE, Color.BLACK);
        }

        for (Hotspot h : hotspots) {
            if (h.renderer != null) h.renderer.draw(g, h);
        }
    }

    private void drawOrderPlayerCard(Graphics2D g, Hotspot h, int idx) {
        applyTransform(g, h, () -> {
            int x = (int) h.bounds.getX(), y = (int) h.bounds.getY();
            int w = (int) h.bounds.getWidth(), height = (int) h.bounds.getHeight();
            PlayerProfile p = state.profiles.get(idx);
            Color col = AssetLoader.TOKEN_COLORS[p.tokenIdx];
            boolean isFirst = state.turnOrderReady && idx == 0;

            if (isFirst) {
                g.setColor(new Color(255, 215, 60, 75));
                g.fillRoundRect(x - 6, y - 6, w + 12, height + 12, 20, 20);
            }
            drawRoundedGlassPanel(g, x, y, w, height, 16,
                    isFirst ? new Color(46, 52, 32, 240) : new Color(24, 34, 52, 235),
                    isFirst ? new Color(255, 215, 60) : col);

            if (state.turnOrderReady) {
                Color rankBg = (idx == 0) ? new Color(235, 165, 20)
                        : (idx == 1 ? new Color(100, 165, 215) : new Color(85, 95, 120));
                g.setColor(rankBg);
                g.fillRoundRect(x + 12, y + 10, w - 24, 36, 10, 10);
                String rankText = (idx == 0) ? "🥇 #1 ĐI ĐẦU"
                        : ("#" + (idx + 1) + (idx == state.playerCount - 1 ? " (ĐI CUỐI)" : ""));
                drawCenteredOutlinedText(g, rankText, x + 12, y + 10, w - 24, 36, F_MED, Color.WHITE, Color.BLACK);
            } else {
                g.setColor(col);
                g.fillRoundRect(x + 12, y + 10, w - 24, 36, 10, 10);
                drawCenteredOutlinedText(g, "Người chơi P" + p.setupId, x + 12, y + 10, w - 24, 36, F_MED, Color.WHITE, Color.BLACK);
            }

            drawCenteredOutlinedText(g, p.name, x, y + 54, w, 30, F_TITLE, Color.WHITE, Color.BLACK);
            BufferedImage tok = assets.get(AssetLoader.TOKEN_FILES[p.tokenIdx]);
            if (tok != null) {
                int ts = Math.min(104, w - 50);
                drawSharpImage(g, assets, tok, x + (w - ts) / 2, y + 92, ts, ts);
            }

            int dSize = Math.min(58, (w - 46) / 2);
            int dx1 = x + w / 2 - dSize - 6;
            int dx2 = x + w / 2 + 6;
            int dy = y + 216;
            BufferedImage d1 = assets.get("dice/assets/dice_" + p.orderDie1 + ".png");
            BufferedImage d2 = assets.get("dice/assets/dice_" + p.orderDie2 + ".png");
            if (p.orderRolled || p.orderRollingTicks > 0) {
                if (d1 != null) drawSharpImage(g, assets, d1, dx1, dy, dSize, dSize);
                if (d2 != null) drawSharpImage(g, assets, d2, dx2, dy, dSize, dSize);
            } else {
                g.setColor(new Color(40, 52, 72));
                g.fillRoundRect(dx1, dy, dSize, dSize, 10, 10);
                g.fillRoundRect(dx2, dy, dSize, dSize, 10, 10);
                drawCenteredOutlinedText(g, "?", dx1, dy, dSize, dSize, F_TITLE, Color.LIGHT_GRAY, Color.BLACK);
                drawCenteredOutlinedText(g, "?", dx2, dy, dSize, dSize, F_TITLE, Color.LIGHT_GRAY, Color.BLACK);
            }

            String foot = (p.orderRollingTicks > 0) ? "Đang lắc..."
                    : (p.orderRolled ? (p.orderTotal() + " ĐIỂM") : "Chạm để tung");
            Color fCol = p.orderRolled ? new Color(255, 222, 75) : new Color(165, 200, 230);
            drawCenteredOutlinedText(g, foot, x, y + height - 54, w, 40,
                    p.orderRolled ? F_BIG : F_MED, fCol, Color.BLACK);
        });
    }
}
