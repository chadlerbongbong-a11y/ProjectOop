package ProjectOop.ui;

import javax.swing.JFrame;
import javax.swing.SwingUtilities;
import javax.swing.UIManager;
import java.awt.Dimension;
import java.awt.GraphicsEnvironment;
import java.awt.Rectangle;

import static ProjectOop.ui.UIRenderer.FULL_HD_H;
import static ProjectOop.ui.UIRenderer.FULL_HD_W;

/**
 * Điểm khởi chạy chính thức của giao diện đồ họa Cờ Tỷ Phú Việt Nam (Java Swing 60 FPS).
 */
public class GameUI {

    public static void main(String[] args) {
        System.setProperty("awt.useSystemAAFontSettings", "on");
        System.setProperty("swing.aatext", "true");

        AssetLoader assets = new AssetLoader();
        UIViewState state = new UIViewState();
        UIController controller = new UIController(state, assets, null);

        SwingUtilities.invokeLater(() -> {
            try {
                UIManager.setLookAndFeel(UIManager.getSystemLookAndFeelClassName());
            } catch (Exception ignored) {}

            JFrame frame = new JFrame("Cờ Tỷ Phú Việt Nam — Monopoly Edition");
            frame.setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);

            Rectangle screenBounds = GraphicsEnvironment.getLocalGraphicsEnvironment().getMaximumWindowBounds();
            int initW = Math.min(FULL_HD_W, screenBounds.width);
            int initH = Math.min(FULL_HD_H, screenBounds.height);

            MainStagePanel stage = new MainStagePanel(assets, state, controller, frame);
            stage.setPreferredSize(new Dimension(initW, initH));
            frame.setContentPane(stage);
            frame.pack();
            frame.setMinimumSize(new Dimension(960, 540));
            frame.setLocationRelativeTo(null);
            frame.setExtendedState(frame.getExtendedState() | JFrame.MAXIMIZED_BOTH);

            if (assets.get("player/assets/mr_monopoly.png") != null) {
                frame.setIconImage(assets.get("player/assets/mr_monopoly.png"));
            }

            frame.setVisible(true);
            stage.startLoop();
        });
    }
}
