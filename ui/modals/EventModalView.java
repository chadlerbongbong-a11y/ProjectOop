package ProjectOop.ui.modals;

import ProjectOop.player.Player;
import ProjectOop.ui.AssetLoader;
import ProjectOop.ui.Hotspot;
import ProjectOop.ui.UIController;
import ProjectOop.ui.UIViewState;

import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Graphics2D;
import java.awt.image.BufferedImage;
import java.util.List;

import static ProjectOop.ui.UIRenderer.*;

/**
 * Modal thông báo sự kiện (thẻ Cơ Hội/Khí Vận, thuế, tiền thuê, tù) và màn hình Kết thúc ván.
 */
public class EventModalView {

    private final AssetLoader assets;
    private final UIViewState state;
    private final UIController controller;

    public EventModalView(AssetLoader assets, UIViewState state, UIController controller) {
        this.assets = assets;
        this.state = state;
        this.controller = controller;
    }

    public void buildEventHotspots(List<Hotspot> hotspots) {
        String okLabel = state.autoEndTurnAfterModal ? "KẾT THÚC LƯỢT ▶" : "TIẾP TỤC ▶";
        Color okCol = state.autoEndTurnAfterModal ? new Color(220, 95, 45) : new Color(45, 165, 225);
        hotspots.add(new Hotspot("modal_ok_event", 500, 520, 280, 52,
                controller::onFinishModal,
                (g, h) -> drawButton3D(g, h, okLabel, okCol, true)));
    }

    public void buildGameOverHotspots(List<Hotspot> hotspots) {
        hotspots.add(new Hotspot("modal_restart", 490, 470, 300, 62,
                controller::backToSelectPlayers,
                (g, h) -> drawButton3D(g, h, "🔄 CHƠI VÁN MỚI", new Color(245, 165, 20), true)));
    }

    public void paintEventModal(Graphics2D g) {
        g.setColor(new Color(4, 8, 16, 170));
        g.fillRect(0, 0, LOGICAL_W, LOGICAL_H);

        int mx = 290, my = 114, mw = 700, mh = 474;
        drawRoundedGlassPanel(g, mx, my, mw, mh, 20, new Color(22, 32, 48, 246), state.eventAccent);

        g.setColor(state.eventAccent);
        g.fillRoundRect(mx + 14, my + 14, mw - 28, 52, 12, 12);
        drawCenteredOutlinedText(g, state.eventTitle, mx + 14, my + 14, mw - 28, 52, F_TITLE, Color.WHITE, Color.BLACK);

        BufferedImage img = assets.get(state.eventImage);
        if (img != null) {
            int maxW = 168, maxH = 232;
            int iw = maxW;
            int ih = (int) ((double) img.getHeight() / img.getWidth() * iw);
            if (ih > maxH) {
                ih = maxH;
                iw = (int) ((double) img.getWidth() / img.getHeight() * ih);
            }
            int ix = mx + (mw - iw) / 2;
            int iy = my + 72 + (maxH - ih) / 2;
            g.setColor(new Color(0, 0, 0, 125));
            g.fillRoundRect(ix + 5, iy + 6, iw, ih, 14, 14);
            drawSharpImage(g, assets, img, ix, iy, iw, ih);
        }

        drawCenteredOutlinedText(g, state.eventSubtitle, mx + 24, my + 310, mw - 48, 28, F_MED,
                new Color(255, 225, 110), Color.BLACK);

        if (state.eventDetail != null && !state.eventDetail.isEmpty()) {
            g.setFont(F_SMALL);
            List<String> lines = wrapText(state.eventDetail, g.getFontMetrics(), mw - 64);
            int maxLines = Math.min(2, lines.size());
            int lineH = 18;
            int startY = my + 340;
            for (int i = 0; i < maxLines; i++) {
                String line = lines.get(i);
                if (i == 1 && lines.size() > 2) line = line + "...";
                drawCenteredOutlinedText(g, line, mx + 24, startY + i * lineH, mw - 48, lineH, F_SMALL,
                        new Color(205, 232, 255), Color.BLACK);
            }
        }

        if (state.passedGoThisTurn && state.passGoRewardThisTurn > 0
                && (state.eventTitle == null || !state.eventTitle.startsWith("Ô BẮT ĐẦU (GO)"))) {
            g.setColor(new Color(22, 132, 62, 235));
            g.fillRoundRect(mx + 90, my + 378, mw - 180, 24, 10, 10);
            g.setColor(new Color(125, 245, 165));
            g.setStroke(new BasicStroke(1.5f));
            g.drawRoundRect(mx + 90, my + 378, mw - 180, 24, 10, 10);
            drawCenteredOutlinedText(g,
                    "★ Đã cộng +$" + state.passGoRewardThisTurn + " khi đi qua ô Bắt Đầu (GO)!",
                    mx + 90, my + 378, mw - 180, 24, F_TINY, Color.WHITE, Color.BLACK);
        }
    }

    public void paintGameOverModal(Graphics2D g) {
        g.setColor(new Color(4, 8, 16, 195));
        g.fillRect(0, 0, LOGICAL_W, LOGICAL_H);

        int mx = 340, my = 150, mw = 600, mh = 410;
        drawRoundedGlassPanel(g, mx, my, mw, mh, 22, new Color(26, 36, 52, 248), new Color(255, 215, 55));

        Player winner = state.getWinner();
        drawCenteredOutlinedText(g, "🏆 CHIẾN THẮNG CHUNG CUỘC!", mx, my + 26, mw, 50, F_BIG,
                new Color(255, 220, 75), Color.BLACK);
        if (winner != null) {
            drawCenteredOutlinedText(g, winner.getName() + " là Tỷ Phú Độc Tôn!", mx, my + 120, mw, 44, F_TITLE,
                    Color.WHITE, Color.BLACK);
            drawCenteredOutlinedText(g, "Tiền mặt: $" + winner.getBalance() + "  •  Tài sản: "
                    + winner.getOwnedAssets().size() + " ô", mx, my + 190, mw, 36, F_MED,
                    new Color(145, 235, 175), Color.BLACK);
        } else {
            drawCenteredOutlinedText(g, "Tất cả người chơi đã phá sản!", mx, my + 140, mw, 44, F_TITLE,
                    Color.WHITE, Color.BLACK);
        }
    }
}
