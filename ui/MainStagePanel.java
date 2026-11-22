package ProjectOop.ui;

import ProjectOop.ui.UIViewState.BoardSubState;
import ProjectOop.ui.modals.BuyPropertyModalView;
import ProjectOop.ui.modals.EventModalView;
import ProjectOop.ui.modals.ManageAssetsModalView;
import ProjectOop.ui.modals.TradeModalView;
import ProjectOop.ui.modals.ViewAllAssetsModalView;

import javax.swing.JFrame;
import javax.swing.JPanel;
import javax.swing.Timer;
import java.awt.Color;
import java.awt.Cursor;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.Point;
import java.awt.RenderingHints;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.awt.geom.Point2D;
import java.util.ArrayList;
import java.util.List;

import static ProjectOop.ui.UIRenderer.LOGICAL_H;
import static ProjectOop.ui.UIRenderer.LOGICAL_W;

/**
 * Canvas Swing chính (60 FPS): quản lý vòng lặp animation, chuột/hotspot và điều phối các View con.
 */
public final class MainStagePanel extends JPanel {

    private static final long serialVersionUID = 1L;

    private final UIViewState state;
    private final UIController controller;
    private final List<Hotspot> hotspots = new ArrayList<>();
    private Timer loopTimer;

    private final SetupSceneView setupView;
    private final BoardView boardView;
    private final DiceOverlayView diceOverlayView;
    private final HudOverlayView hudView;
    private final BuyPropertyModalView buyModalView;
    private final EventModalView eventModalView;
    private final ManageAssetsModalView manageModalView;
    private final ViewAllAssetsModalView viewAllModalView;
    private final TradeModalView tradeModalView;

    @SuppressWarnings("this-escape")
    public MainStagePanel(AssetLoader assets, UIViewState state, UIController controller, JFrame ownerFrame) {
        this.state = state;
        this.controller = controller;
        this.controller.setOnHotspotsDirty(this::rebuildHotspots);

        this.setupView = new SetupSceneView(assets, state, controller, ownerFrame);
        this.boardView = new BoardView(assets, state, controller);
        this.diceOverlayView = new DiceOverlayView(assets, state);
        this.hudView = new HudOverlayView(assets, state, controller);
        this.buyModalView = new BuyPropertyModalView(assets, state, controller);
        this.eventModalView = new EventModalView(assets, state, controller);
        this.manageModalView = new ManageAssetsModalView(assets, state, controller);
        this.viewAllModalView = new ViewAllAssetsModalView(state, controller);
        this.tradeModalView = new TradeModalView(state, controller, ownerFrame);

        setDoubleBuffered(true);
        setBackground(new Color(14, 24, 38));
        rebuildHotspots();
        installMouse();
    }

    public UIController getController() {
        return controller;
    }

    public UIViewState getViewState() {
        return state;
    }

    public void startLoop() {
        loopTimer = new Timer(16, e -> {
            controller.tickAnimations();
            for (Hotspot h : hotspots) h.update();
            repaint();
        });
        loopTimer.start();
    }

    public void rebuildHotspots() {
        hotspots.clear();
        setCursor(Cursor.getDefaultCursor());

        switch (state.phase) {
            case SELECT_PLAYERS -> setupView.buildSelectPlayersHotspots(hotspots);
            case ROLL_TURN_ORDER -> setupView.buildRollOrderHotspots(hotspots);
            case BOARD_PLAY -> buildBoardPlayHotspots();
        }
    }

    private void buildBoardPlayHotspots() {
        boolean onMainBoard = (state.subState == BoardSubState.WAIT_ROLL
                || state.subState == BoardSubState.WAIT_END_TURN);

        if (onMainBoard) {
            hudView.buildMainHudHotspots(hotspots);
            boardView.buildCenterHotspots(hotspots);
        } else if (state.subState == BoardSubState.SCORE_SPLASH) {
            boardView.buildCenterHotspots(hotspots);
        } else if (state.subState == BoardSubState.MODAL_BUY_PROPERTY) {
            buyModalView.buildHotspots(hotspots, this::rebuildHotspots);
        } else if (state.subState == BoardSubState.MODAL_MANAGE_MY_ASSETS) {
            manageModalView.buildHotspots(hotspots, this::rebuildHotspots);
        } else if (state.subState == BoardSubState.MODAL_VIEW_ALL_ASSETS) {
            viewAllModalView.buildHotspots(hotspots, this::rebuildHotspots);
        } else if (state.subState == BoardSubState.MODAL_TRADE) {
            tradeModalView.buildHotspots(hotspots, this::rebuildHotspots);
        } else if (state.subState == BoardSubState.MODAL_EVENT) {
            eventModalView.buildEventHotspots(hotspots);
        } else if (state.subState == BoardSubState.MODAL_GAME_OVER) {
            eventModalView.buildGameOverHotspots(hotspots);
        }
    }

    private Point2D toLogical(Point p) {
        double sx = getWidth() <= 0 ? 1.0 : (double) LOGICAL_W / getWidth();
        double sy = getHeight() <= 0 ? 1.0 : (double) LOGICAL_H / getHeight();
        return new Point2D.Double(p.x * sx, p.y * sy);
    }

    private void installMouse() {
        MouseAdapter adapter = new MouseAdapter() {
            @Override
            public void mouseMoved(MouseEvent e) {
                Point2D lp = toLogical(e.getPoint());
                Hotspot hit = null;
                for (int i = hotspots.size() - 1; i >= 0; i--) {
                    if (hotspots.get(i).bounds.contains(lp)) {
                        hit = hotspots.get(i);
                        break;
                    }
                }
                for (Hotspot h : hotspots) h.hovered = (h == hit);
                setCursor(hit != null ? Cursor.getPredefinedCursor(Cursor.HAND_CURSOR) : Cursor.getDefaultCursor());
            }

            @Override
            public void mousePressed(MouseEvent e) {
                Point2D lp = toLogical(e.getPoint());
                for (int i = hotspots.size() - 1; i >= 0; i--) {
                    Hotspot h = hotspots.get(i);
                    if (h.bounds.contains(lp)) {
                        h.pressed = true;
                        break;
                    }
                }
            }

            @Override
            public void mouseReleased(MouseEvent e) {
                Point2D lp = toLogical(e.getPoint());
                Hotspot clicked = null;
                for (int i = hotspots.size() - 1; i >= 0; i--) {
                    Hotspot h = hotspots.get(i);
                    if (h.pressed && h.bounds.contains(lp)) clicked = h;
                    h.pressed = false;
                }
                if (clicked != null && clicked.onClick != null) {
                    clicked.onClick.run();
                }
            }
        };
        addMouseListener(adapter);
        addMouseMotionListener(adapter);
    }

    @Override
    protected void paintComponent(Graphics g) {
        super.paintComponent(g);
        Graphics2D g2 = (Graphics2D) g.create();
        renderScene(g2, getWidth(), getHeight());
        g2.dispose();
    }

    public void renderScene(Graphics2D g2, int targetW, int targetH) {
        g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        g2.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
        g2.setRenderingHint(RenderingHints.KEY_FRACTIONALMETRICS, RenderingHints.VALUE_FRACTIONALMETRICS_ON);
        g2.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_BICUBIC);
        g2.setRenderingHint(RenderingHints.KEY_RENDERING, RenderingHints.VALUE_RENDER_QUALITY);
        g2.setRenderingHint(RenderingHints.KEY_STROKE_CONTROL, RenderingHints.VALUE_STROKE_PURE);
        g2.setRenderingHint(RenderingHints.KEY_ALPHA_INTERPOLATION, RenderingHints.VALUE_ALPHA_INTERPOLATION_QUALITY);

        g2.scale((double) targetW / LOGICAL_W, (double) targetH / LOGICAL_H);

        switch (state.phase) {
            case SELECT_PLAYERS -> setupView.paintSelectPlayersScene(g2, hotspots);
            case ROLL_TURN_ORDER -> setupView.paintRollTurnOrderScene(g2, hotspots);
            case BOARD_PLAY -> paintBoardPlayScene(g2);
        }
    }

    private void paintBoardPlayScene(Graphics2D g) {
        boardView.paintTabletopAndBoard(g);
        hudView.paintTopPlayersBar(g);
        hudView.paintBottomControlDock(g);

        boolean onMainBoard = (state.subState == BoardSubState.WAIT_ROLL
                || state.subState == BoardSubState.WAIT_END_TURN);
        if (onMainBoard) {
            drawHotspots(g);
        } else {
            hudView.drawStaticDockButtons(g);
        }

        boardView.paintBoardNoticeBanner(g);

        boolean showingModal = false;
        if (state.subState == BoardSubState.ROLLING_DICE) {
            diceOverlayView.paintRollingDiceOverlay(g);
        } else if (state.subState == BoardSubState.SCORE_SPLASH) {
            diceOverlayView.paintScoreSplashOverlay(g);
        } else if (state.subState == BoardSubState.MODAL_BUY_PROPERTY) {
            buyModalView.paint(g);
            drawHotspots(g);
            showingModal = true;
        } else if (state.subState == BoardSubState.MODAL_MANAGE_MY_ASSETS) {
            manageModalView.paint(g);
            drawHotspots(g);
            showingModal = true;
        } else if (state.subState == BoardSubState.MODAL_VIEW_ALL_ASSETS) {
            viewAllModalView.paint(g);
            drawHotspots(g);
            showingModal = true;
        } else if (state.subState == BoardSubState.MODAL_TRADE) {
            tradeModalView.paint(g);
            drawHotspots(g);
            showingModal = true;
        } else if (state.subState == BoardSubState.MODAL_EVENT) {
            eventModalView.paintEventModal(g);
            drawHotspots(g);
            showingModal = true;
        } else if (state.subState == BoardSubState.MODAL_GAME_OVER) {
            eventModalView.paintGameOverModal(g);
            drawHotspots(g);
            showingModal = true;
        }

        if (showingModal) {
            hudView.paintTopPlayersBar(g);
        }
    }

    private void drawHotspots(Graphics2D g) {
        for (Hotspot h : hotspots) {
            if (h.renderer != null) h.renderer.draw(g, h);
        }
    }
}
