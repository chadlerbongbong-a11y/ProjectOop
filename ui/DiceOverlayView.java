package ProjectOop.ui;

import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Font;
import java.awt.FontMetrics;
import java.awt.GradientPaint;
import java.awt.Graphics2D;
import java.awt.Polygon;
import java.awt.Shape;
import java.awt.image.BufferedImage;

import static ProjectOop.ui.BoardView.BOARD_SIZE;
import static ProjectOop.ui.BoardView.BOARD_X;
import static ProjectOop.ui.BoardView.BOARD_Y;
import static ProjectOop.ui.UIRenderer.*;

/**
 * View hiệu ứng ném xúc xắc xoay nảy 3D và hiệu ứng nổ tổng điểm trên tâm bàn cờ.
 */
public class DiceOverlayView {

    private final AssetLoader assets;
    private final UIViewState state;

    public DiceOverlayView(AssetLoader assets, UIViewState state) {
        this.assets = assets;
        this.state = state;
    }

    public void paintRollingDiceOverlay(Graphics2D g) {
        Shape oldClip = g.getClip();
        g.clipRect(BOARD_X, BOARD_Y, BOARD_SIZE, BOARD_SIZE);
        g.setColor(new Color(6, 12, 22, 115));
        g.fillRect(BOARD_X, BOARD_Y, BOARD_SIZE, BOARD_SIZE);

        double t = Math.min(1.0, (double) state.rollTicks / state.rollTotalTicks);
        double ease = 1.0 - Math.pow(1.0 - t, 2.4);

        int cx = BOARD_X + BOARD_SIZE / 2;
        int cy = BOARD_Y + BOARD_SIZE / 2;
        double startX = BOARD_X + BOARD_SIZE - 70;
        double startY = BOARD_Y + BOARD_SIZE - 70;

        double x1 = startX + ((cx - 52) - startX) * ease;
        double y1 = startY + (cy - startY) * ease;
        double x2 = startX + ((cx + 52) - startX) * ease;
        double y2 = startY + ((cy + 12) - startY) * ease;

        double bounce1 = Math.abs(Math.sin(t * Math.PI * 3.0)) * Math.pow(1.0 - t, 1.35) * 115.0;
        double bounce2 = Math.abs(Math.sin((t + 0.08) * Math.PI * 3.0)) * Math.pow(1.0 - t, 1.35) * 105.0;

        double angle1 = (1.0 - ease) * Math.PI * 4.5 + 0.15;
        double angle2 = -(1.0 - ease) * Math.PI * 4.0 - 0.12;

        drawThrownDie(g, x1, y1, bounce1, angle1, state.animDie1, 72);
        drawThrownDie(g, x2, y2, bounce2, angle2, state.animDie2, 72);
        g.setClip(oldClip);
    }

    private void drawThrownDie(Graphics2D g, double gx, double gy, double height, double angle, int face, int size) {
        double shScale = Math.max(0.45, 1.0 - height / 200.0);
        int shW = (int) (size * shScale);
        int shH = (int) (size * 0.35 * shScale);
        g.setColor(new Color(0, 0, 0, (int) (135 * shScale)));
        g.fillOval((int) gx - shW / 2, (int) gy + size / 3, shW, shH);

        Graphics2D dg = (Graphics2D) g.create();
        dg.translate(gx, gy - height);
        dg.rotate(angle);
        BufferedImage img = assets.get("dice/assets/dice_" + face + ".png");
        if (img != null) drawSharpImage(dg, assets, img, -size / 2, -size / 2, size, size);
        dg.dispose();
    }

    public void paintScoreSplashOverlay(Graphics2D g) {
        Shape oldClip = g.getClip();
        g.clipRect(BOARD_X, BOARD_Y, BOARD_SIZE, BOARD_SIZE);
        g.setColor(new Color(6, 12, 22, 165));
        g.fillRect(BOARD_X, BOARD_Y, BOARD_SIZE, BOARD_SIZE);

        int cx = BOARD_X + BOARD_SIZE / 2;
        int cy = BOARD_Y + BOARD_SIZE / 2 - 8;

        double p = Math.min(1.0, state.splashTicks / 12.0);
        double popScale = (p < 0.65)
                ? (0.45 + (p / 0.65) * 0.68)
                : (1.13 - ((p - 0.65) / 0.35) * 0.13);

        Graphics2D sg = (Graphics2D) g.create();
        sg.translate(cx, cy);
        sg.scale(popScale, popScale);

        double rot = state.tick * 0.025;
        for (int i = 0; i < 12; i++) {
            double a1 = rot + i * (Math.PI * 2 / 12);
            double a2 = a1 + 0.18;
            Polygon ray = new Polygon();
            ray.addPoint(0, 0);
            ray.addPoint((int) (Math.cos(a1) * 215), (int) (Math.sin(a1) * 215));
            ray.addPoint((int) (Math.cos(a2) * 215), (int) (Math.sin(a2) * 215));
            sg.setColor(new Color(255, 215, 60, 42));
            sg.fillPolygon(ray);
        }

        sg.setColor(new Color(255, 195, 30, 80));
        sg.fillOval(-150, -118, 300, 236);

        BufferedImage d1 = assets.get("dice/assets/dice_" + state.lastDie1 + ".png");
        BufferedImage d2 = assets.get("dice/assets/dice_" + state.lastDie2 + ".png");
        if (d1 != null) {
            Graphics2D g1 = (Graphics2D) sg.create();
            g1.translate(-70, -80);
            g1.rotate(-0.16);
            drawSharpImage(g1, assets, d1, -36, -36, 72, 72);
            g1.dispose();
        }
        if (d2 != null) {
            Graphics2D g2 = (Graphics2D) sg.create();
            g2.translate(70, -80);
            g2.rotate(0.16);
            drawSharpImage(g2, assets, d2, -36, -36, 72, 72);
            g2.dispose();
        }

        int total = state.lastDie1 + state.lastDie2;
        String numStr = String.valueOf(total);
        Font numFont = uiFont(Font.BOLD, 108);
        sg.setFont(numFont);
        FontMetrics nfm = sg.getFontMetrics();
        int nw = nfm.stringWidth(numStr);

        sg.setColor(new Color(95, 18, 8));
        for (int dx = -4; dx <= 4; dx++) {
            for (int dy = -4; dy <= 5; dy++) {
                sg.drawString(numStr, -nw / 2 + dx, 54 + dy);
            }
        }
        sg.setPaint(new GradientPaint(0, -25, new Color(255, 250, 165), 0, 62, new Color(255, 175, 15)));
        sg.drawString(numStr, -nw / 2, 54);

        drawCenteredOutlinedText(sg, "ĐIỂM!", -120, 68, 240, 38, uiFont(Font.BOLD, 32),
                Color.WHITE, new Color(40, 15, 5));

        if (state.showExtraTurnSplash) {
            sg.setColor(new Color(0, 175, 225, 235));
            sg.fillRoundRect(-140, 114, 280, 36, 18, 18);
            sg.setColor(Color.WHITE);
            sg.setStroke(new BasicStroke(2.2f));
            sg.drawRoundRect(-140, 114, 280, 36, 18, 18);
            drawCenteredOutlinedText(sg, "⚡ ĐỔ ĐÔI! ĐI THÊM LƯỢT", -140, 114, 280, 36, F_SMALL, Color.WHITE, Color.BLACK);
        }

        sg.dispose();
        g.setClip(oldClip);
    }
}
