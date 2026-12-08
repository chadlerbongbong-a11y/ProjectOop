package ProjectOop.ui;

import ProjectOop.GameController;
import ProjectOop.board.Board;
import ProjectOop.player.Player;
import ProjectOop.square.AssetSquare;
import ProjectOop.square.JailSquare;
import ProjectOop.square.PropertySquare;
import ProjectOop.square.Square;
import ProjectOop.ui.UIViewState.BoardSubState;
import ProjectOop.ui.UIViewState.PlayerProfile;

import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Font;
import java.awt.GradientPaint;
import java.awt.Graphics2D;
import java.awt.Point;
import java.awt.Polygon;
import java.awt.RadialGradientPaint;
import java.awt.geom.Point2D;
import java.awt.image.BufferedImage;
import java.util.List;

import static ProjectOop.ui.UIRenderer.*;

/**
 * View bàn cờ 40 ô: vẽ nền mặt bàn gỗ, ô sở hữu, nhà/khách sạn, quân cờ nhảy từng bước và nút giữa bàn.
 */
public class BoardView {

    public static final int BOARD_SIZE = 524;
    public static final int BOARD_X = (LOGICAL_W - BOARD_SIZE) / 2; // 378
    public static final int BOARD_Y = 80;

    private final AssetLoader assets;
    private final UIViewState state;
    private final UIController controller;

    public BoardView(AssetLoader assets, UIViewState state, UIController controller) {
        this.assets = assets;
        this.state = state;
        this.controller = controller;
    }

    public void buildCenterHotspots(List<Hotspot> hotspots) {
        Player activeP = state.getCurrentPlayer();
        if (state.subState == BoardSubState.WAIT_ROLL && activeP != null) {
            if (activeP.isInJail()) {
                boolean canBail = activeP.getBalance() >= JailSquare.BAIL_AMOUNT;
                boolean hasTicket = activeP.getOutOfJailTicket() > 0;

                hotspots.add(new Hotspot("jail_pay_bail", BOARD_X + 96, BOARD_Y + 208, 332, 44,
                        controller::onPayJailBail,
                        (g, h) -> drawButton3D(g, h,
                                "💸 Cách 1: Nộp phạt $" + JailSquare.BAIL_AMOUNT + " & Tung",
                                canBail ? new Color(46, 155, 88) : new Color(85, 92, 105), canBail)));

                hotspots.add(new Hotspot("jail_use_card", BOARD_X + 96, BOARD_Y + 260, 332, 44,
                        controller::onUseJailCard,
                        (g, h) -> drawButton3D(g, h,
                                "★ Cách 2: Dùng thẻ Ra tù (" + activeP.getOutOfJailTicket() + ") & Tung",
                                hasTicket ? new Color(45, 140, 195) : new Color(85, 92, 105), hasTicket)));

                hotspots.add(new Hotspot("jail_roll_double", BOARD_X + 96, BOARD_Y + 312, 332, 46,
                        controller::onRollDiceClicked,
                        (g, h) -> drawButton3D(g, h,
                                "🎲 Cách 3: Tung xúc xắc thử vận may (Đôi)",
                                new Color(240, 158, 22), true)));
            } else {
                GameController gc = state.getGameController();
                String rollLabel = (gc != null && gc.canRollAgain())
                        ? "⚡ ĐỔ TIẾP (LƯỢT ĐÔI)"
                        : "🎲 ĐỔ XÚC XẮC";
                hotspots.add(new Hotspot("roll_center_dice", BOARD_X + 180, BOARD_Y + 205, 164, 84,
                        controller::onRollDiceClicked, null));
                hotspots.add(new Hotspot("roll_board_center", BOARD_X + 132, BOARD_Y + 296, 260, 54,
                        controller::onRollDiceClicked,
                        (g, h) -> drawButton3D(g, h, rollLabel, new Color(245, 165, 20), true)));
            }
        } else if (state.subState == BoardSubState.SCORE_SPLASH) {
            hotspots.add(new Hotspot("skip_splash", BOARD_X, BOARD_Y, BOARD_SIZE, BOARD_SIZE,
                    controller::onScoreSplashFinished, null));
        }
    }

    public void paintTabletopAndBoard(Graphics2D g) {
        paintTabletopBackdrop(g);

        BufferedImage boardImg = assets.get("board/assets/board.png");
        if (boardImg != null) {
            g.setColor(new Color(0, 0, 0, 150));
            g.fillRoundRect(BOARD_X + 8, BOARD_Y + 10, BOARD_SIZE, BOARD_SIZE, 12, 12);
            drawSharpImage(g, assets, boardImg, BOARD_X, BOARD_Y, BOARD_SIZE, BOARD_SIZE);
            g.setColor(new Color(220, 185, 70));
            g.setStroke(new BasicStroke(2.5f));
            g.drawRect(BOARD_X, BOARD_Y, BOARD_SIZE, BOARD_SIZE);
        }

        paintBoardCenterDecor(g);
        paintBoardOwnershipAndBuildings(g);

        if (state.landedFlashTicks > 0 && state.landedFlashPos >= 0) {
            Point cp = getBoardCellCenter(state.landedFlashPos);
            int alpha = Math.min(200, state.landedFlashTicks * 14);
            g.setColor(new Color(255, 230, 75, alpha));
            g.setStroke(new BasicStroke(3.5f));
            g.drawOval(cp.x - 18, cp.y - 18, 36, 36);
        }

        paintBoardTokens(g);

        if (state.passGoFlashTicks > 0) {
            Point goPt = getBoardCellCenter(0);
            double lift = (210 - state.passGoFlashTicks) * 0.12;
            int bx = goPt.x - 54;
            int by = (int) Math.max(BOARD_Y + 40, goPt.y - 44 - Math.min(18, lift));
            g.setColor(new Color(22, 148, 68, 240));
            g.fillRoundRect(bx, by, 108, 26, 12, 12);
            g.setColor(new Color(255, 232, 95));
            g.setStroke(new BasicStroke(2f));
            g.drawRoundRect(bx, by, 108, 26, 12, 12);
            drawCenteredOutlinedText(g, "+$" + Player.PASS_GO_REWARD + " QUA GO!",
                    bx, by, 108, 26, uiFont(Font.BOLD, 11), Color.WHITE, Color.BLACK);
        }
    }

    public void paintBoardNoticeBanner(Graphics2D g) {
        boolean onMainBoard = (state.subState == BoardSubState.WAIT_ROLL
                || state.subState == BoardSubState.WAIT_END_TURN);
        if (state.boardNoticeTicks > 0 && state.boardNotice != null && !state.boardNotice.isEmpty() && onMainBoard) {
            boolean isGoBanner = state.boardNotice.contains("GO");
            g.setColor(isGoBanner ? new Color(18, 68, 42, 235) : new Color(14, 24, 38, 225));
            g.fillRoundRect(BOARD_X + 24, BOARD_Y + 76, BOARD_SIZE - 48, 34, 14, 14);
            g.setColor(isGoBanner ? new Color(85, 235, 135) : new Color(255, 215, 65));
            g.setStroke(new BasicStroke(1.8f));
            g.drawRoundRect(BOARD_X + 24, BOARD_Y + 76, BOARD_SIZE - 48, 34, 14, 14);
            drawCenteredOutlinedText(g, state.boardNotice, BOARD_X + 24, BOARD_Y + 76, BOARD_SIZE - 48, 34,
                    F_SMALL, isGoBanner ? new Color(165, 255, 195) : new Color(255, 235, 130), Color.BLACK);
        }
    }

    private void paintTabletopBackdrop(Graphics2D g) {
        g.setPaint(new GradientPaint(0, 0, new Color(34, 42, 54), 0, 120, new Color(56, 38, 28)));
        g.fillRect(0, 0, LOGICAL_W, LOGICAL_H);

        g.setPaint(new GradientPaint(0, 72, new Color(92, 62, 42), 0, LOGICAL_H, new Color(46, 30, 20)));
        g.fillRect(0, 72, LOGICAL_W, LOGICAL_H - 72);

        g.setColor(new Color(32, 20, 12, 55));
        for (int y = 96; y < LOGICAL_H; y += 44) {
            g.drawLine(0, y, LOGICAL_W, y);
        }

        g.setPaint(new RadialGradientPaint(
                new Point2D.Float(LOGICAL_W / 2f, BOARD_Y + BOARD_SIZE / 2f), 460f,
                new float[]{0f, 1f},
                new Color[]{new Color(255, 225, 165, 28), new Color(0, 0, 0, 0)}));
        g.fillRect(0, 0, LOGICAL_W, LOGICAL_H);
    }

    private void paintBoardCenterDecor(Graphics2D g) {
        if (state.subState != BoardSubState.ROLLING_DICE && state.subState != BoardSubState.SCORE_SPLASH) {
            Player activeP = state.getCurrentPlayer();
            if (state.subState == BoardSubState.WAIT_ROLL && activeP != null && activeP.isInJail()) {
                drawRoundedGlassPanel(g, BOARD_X + 80, BOARD_Y + 144, 364, 224, 16,
                        new Color(14, 22, 36, 245), new Color(235, 115, 45));
                drawCenteredOutlinedText(g,
                        "🔒 ĐANG Ở TRONG TÙ — Lượt " + (activeP.getTurnsInJail() + 1) + "/3",
                        BOARD_X + 86, BOARD_Y + 148, 352, 28, F_MED, new Color(255, 195, 85), Color.BLACK);
                drawCenteredOutlinedText(g,
                        "Vẫn thu tiền thuê, xây/bán nhà, thế chấp & giao dịch",
                        BOARD_X + 86, BOARD_Y + 176, 352, 22, F_TINY, new Color(175, 225, 255), Color.BLACK);
                return;
            }

            drawRestingBoardDie(g, BOARD_X + 236, BOARD_Y + 250, -0.14, state.lastDie1, 44);
            drawRestingBoardDie(g, BOARD_X + 292, BOARD_Y + 230, 0.20, state.lastDie2, 44);

            if (state.subState == BoardSubState.WAIT_END_TURN) {
                g.setColor(new Color(14, 24, 38, 200));
                g.fillRoundRect(BOARD_X + 114, BOARD_Y + 296, 296, 46, 14, 14);
                g.setColor(new Color(115, 215, 255, 190));
                g.setStroke(new BasicStroke(1.8f));
                g.drawRoundRect(BOARD_X + 114, BOARD_Y + 296, 296, 46, 14, 14);
                drawCenteredOutlinedText(g, "Vừa đổ: " + (state.lastDie1 + state.lastDie2) + " điểm",
                        BOARD_X + 114, BOARD_Y + 298, 296, 22, F_SMALL, new Color(255, 228, 105), Color.BLACK);
                drawCenteredOutlinedText(g, "Dùng 3 nút dưới hoặc bấm KẾT THÚC",
                        BOARD_X + 114, BOARD_Y + 318, 296, 20, F_TINY, Color.WHITE, Color.BLACK);
            }
        }
    }

    private void drawRestingBoardDie(Graphics2D g, int cx, int cy, double angle, int face, int size) {
        g.setColor(new Color(0, 0, 0, 95));
        g.fillOval(cx - size / 2 + 3, cy - size / 3 + size / 2, size - 4, size / 3);
        Graphics2D dg = (Graphics2D) g.create();
        dg.translate(cx, cy);
        dg.rotate(angle);
        BufferedImage img = assets.get("dice/assets/dice_" + face + ".png");
        if (img != null) drawSharpImage(dg, assets, img, -size / 2, -size / 2, size, size);
        dg.dispose();
    }

    private void paintBoardOwnershipAndBuildings(Graphics2D g) {
        Board board = state.getBoard();
        if (board == null) return;

        for (int pos = 0; pos < 40; pos++) {
            Square sq = board.getSquare(pos);
            if (!(sq instanceof AssetSquare asset)) continue;
            if (asset.getOwner() == null) continue;

            PlayerProfile ownerSlot = state.findProfile(asset.getOwner());
            if (ownerSlot == null) continue;
            Color ownerCol = AssetLoader.TOKEN_COLORS[ownerSlot.tokenIdx];
            Point pt = getBoardCellCenter(pos);

            int dx = 0, dy = 0;
            if (pos > 0 && pos < 10) dy = -25;
            else if (pos > 10 && pos < 20) dx = 25;
            else if (pos > 20 && pos < 30) dy = 25;
            else if (pos > 30 && pos < 40) dx = -25;

            int bx = pt.x + dx;
            int by = pt.y + dy;

            g.setColor(ownerCol);
            g.fillRoundRect(bx - 11, by - 11, 22, 22, 5, 5);
            g.setColor(asset.isMortgaged() ? Color.RED : Color.WHITE);
            g.setStroke(new BasicStroke(1.5f));
            g.drawRoundRect(bx - 11, by - 11, 22, 22, 5, 5);

            String bPath = "square/assets/cap_1_dat_nen.png";
            String badgeText = null;
            Color badgeBg = new Color(16, 24, 38, 225);
            if (asset instanceof PropertySquare prop) {
                int lvl = prop.getHouseLevel();
                if (lvl >= 5) {
                    bPath = "square/assets/hotel.png";
                    badgeText = "KS";
                    badgeBg = new Color(185, 32, 32, 235);
                } else if (lvl >= 1) {
                    bPath = "square/assets/house.png";
                    badgeText = String.valueOf(lvl);
                    badgeBg = new Color(20, 120, 48, 235);
                }
            }
            BufferedImage bImg = assets.get(bPath);
            if (bImg != null) {
                drawSharpImage(g, assets, bImg, bx - 8, by - 8, 16, 16);
            }
            if (badgeText != null) {
                g.setColor(badgeBg);
                g.fillRoundRect(bx + 2, by - 12, 13, 12, 4, 4);
                g.setColor(Color.WHITE);
                g.setStroke(new BasicStroke(1f));
                g.drawRoundRect(bx + 2, by - 12, 13, 12, 4, 4);
                drawCenteredOutlinedText(g, badgeText, bx + 2, by - 12, 13, 12,
                        uiFont(Font.BOLD, 9), Color.WHITE, Color.BLACK);
            }
        }
    }

    private void paintBoardTokens(Graphics2D g) {
        int activeIdx = state.getActiveProfileIndex();
        int[][] subOffsets = {{-10, 6}, {10, 6}, {-10, -6}, {10, -6}, {0, 10}, {0, -10}};
        for (int i = 0; i < state.profiles.size(); i++) {
            if (i == activeIdx) continue;
            PlayerProfile slot = state.profiles.get(i);
            Player p = slot.player;
            if (p == null || p.isBankrupt()) continue;

            Point cp = getBoardCellCenter(p.getPosition());
            int cx = cp.x + subOffsets[i][0];
            int cy = cp.y + subOffsets[i][1];

            g.setColor(new Color(0, 0, 0, 105));
            g.fillOval(cx - 11, cy + 6, 22, 8);

            BufferedImage tok = assets.get(AssetLoader.TOKEN_FILES[slot.tokenIdx]);
            if (tok != null) drawSharpImage(g, assets, tok, cx - 14, cy - 15, 28, 28);
        }

        PlayerProfile activeSlot = state.getActiveProfile();
        if (activeSlot == null || activeSlot.player == null) return;
        Player activeP = activeSlot.player;
        if (activeP.isBankrupt() && state.subState == BoardSubState.MODAL_GAME_OVER) return;

        Point2D posPt;
        double hopArc = 0;

        if (state.subState == BoardSubState.HOPPING) {
            double t = Math.min(1.0, (double) state.hopProgressTicks / state.hopTicksPerStep);
            Point pA = getBoardCellCenter(state.hopFromPos);
            Point pB = getBoardCellCenter(state.hopToPos);
            posPt = new Point2D.Double(pA.x + (pB.x - pA.x) * t, pA.y + (pB.y - pA.y) * t);
            hopArc = Math.sin(t * Math.PI) * 28.0;
        } else {
            Point cp = getBoardCellCenter(activeP.getPosition());
            posPt = new Point2D.Double(cp.x, cp.y);
        }

        int baseX = (int) Math.round(posPt.getX());
        int baseY = (int) Math.round(posPt.getY());
        double idleBob = (state.subState == BoardSubState.HOPPING) ? 0 : Math.sin(state.tick * 0.1) * 2.5;

        int ringPulse = (int) (Math.sin(state.tick * 0.12) * 3);
        g.setColor(new Color(255, 215, 45, 95));
        g.fillOval(baseX - 19 - ringPulse / 2, baseY - 2 - ringPulse / 4, 38 + ringPulse, 18 + ringPulse / 2);
        g.setColor(new Color(255, 240, 110, 220));
        g.setStroke(new BasicStroke(2.2f));
        g.drawOval(baseX - 19 - ringPulse / 2, baseY - 2 - ringPulse / 4, 38 + ringPulse, 18 + ringPulse / 2);

        int shW = (int) (30 - hopArc * 0.25);
        g.setColor(new Color(0, 0, 0, 145));
        g.fillOval(baseX - shW / 2, baseY + 4, shW, 10);

        int tokSize = 44;
        int tokX = baseX - tokSize / 2;
        int tokY = (int) (baseY - 36 - hopArc + idleBob);
        BufferedImage activeTok = assets.get(AssetLoader.TOKEN_FILES[activeSlot.tokenIdx]);
        if (activeTok != null) {
            drawSharpImage(g, assets, activeTok, tokX, tokY, tokSize, tokSize);
        } else {
            g.setColor(AssetLoader.TOKEN_COLORS[activeSlot.tokenIdx]);
            g.fillOval(tokX, tokY, tokSize, tokSize);
        }

        double arrowBob = Math.sin(state.tick * 0.16) * 4.5;
        int tipX = baseX;
        int tipY = (int) (tokY - 3 + arrowBob);
        Polygon arrow = new Polygon();
        arrow.addPoint(tipX, tipY);
        arrow.addPoint(tipX - 12, tipY - 13);
        arrow.addPoint(tipX - 5, tipY - 13);
        arrow.addPoint(tipX - 5, tipY - 26);
        arrow.addPoint(tipX + 5, tipY - 26);
        arrow.addPoint(tipX + 5, tipY - 13);
        arrow.addPoint(tipX + 12, tipY - 13);

        g.setPaint(new GradientPaint(tipX, tipY - 26, new Color(255, 235, 65), tipX, tipY, new Color(245, 70, 25)));
        g.fillPolygon(arrow);
        g.setColor(Color.WHITE);
        g.setStroke(new BasicStroke(1.8f));
        g.drawPolygon(arrow);

        g.setColor(new Color(220, 40, 25, 235));
        g.fillRoundRect(tipX - 22, tipY - 44, 44, 16, 7, 7);
        g.setColor(new Color(255, 230, 85));
        g.setStroke(new BasicStroke(1.4f));
        g.drawRoundRect(tipX - 22, tipY - 44, 44, 16, 7, 7);
        drawCenteredOutlinedText(g, "LƯỢT", tipX - 22, tipY - 44, 44, 16, uiFont(Font.BOLD, 10), Color.WHITE, Color.BLACK);
    }

    public static Point getBoardCellCenter(int pos) {
        double corner = BOARD_SIZE * (268.0 / 2010.0);
        double edge = (BOARD_SIZE - 2 * corner) / 9.0;
        if (pos == 0) return new Point((int) (BOARD_X + BOARD_SIZE - corner / 2), (int) (BOARD_Y + BOARD_SIZE - corner / 2));
        if (pos < 10) return new Point((int) (BOARD_X + BOARD_SIZE - corner - (pos - 0.5) * edge), (int) (BOARD_Y + BOARD_SIZE - corner / 2));
        if (pos == 10) return new Point((int) (BOARD_X + corner / 2), (int) (BOARD_Y + BOARD_SIZE - corner / 2));
        if (pos < 20) return new Point((int) (BOARD_X + corner / 2), (int) (BOARD_Y + BOARD_SIZE - corner - (pos - 10 - 0.5) * edge));
        if (pos == 20) return new Point((int) (BOARD_X + corner / 2), (int) (BOARD_Y + corner / 2));
        if (pos < 30) return new Point((int) (BOARD_X + corner + (pos - 20 - 0.5) * edge), (int) (BOARD_Y + corner / 2));
        if (pos == 30) return new Point((int) (BOARD_X + BOARD_SIZE - corner / 2), (int) (BOARD_Y + corner / 2));
        return new Point((int) (BOARD_X + BOARD_SIZE - corner / 2), (int) (BOARD_Y + corner + (pos - 30 - 0.5) * edge));
    }
}
