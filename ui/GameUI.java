package ProjectOop.ui;

import ProjectOop.GameController;
import ProjectOop.board.Board;
import ProjectOop.card.Card;
import ProjectOop.card.CardDeck;
import ProjectOop.card.CardType;
import ProjectOop.dice.Dice;
import ProjectOop.player.Player;
import ProjectOop.square.*;
import ProjectOop.trade.*;

import javax.imageio.ImageIO;
import javax.swing.*;
import java.awt.*;
import java.awt.event.*;
import java.awt.geom.*;
import java.awt.image.BufferedImage;
import java.io.File;
import java.io.IOException;
import java.util.*;
import java.util.List;

/**
 * Giao diện đồ họa chính thức Cờ Tỷ Phú Việt Nam (Java Swing 60 FPS) gắn trực tiếp với
 * Logic OOP cốt lõi của dự án: {@link Board}, {@link Player}, {@link Dice},
 * {@link Square} ({@link PropertySquare}, {@link RailroadSquare}, {@link UtilitySquare},
 * {@link CardSquare}, {@link TaxSquare}, {@link JailSquare}), {@link Card},
 * {@link TradeOffer}, {@link TradeValidator}, {@link TradeExecutor}.
 */
public class GameUI {

    public static final int LOGICAL_W = 1280;
    public static final int LOGICAL_H = 720;
    public static final int FULL_HD_W = 1920;
    public static final int FULL_HD_H = 1080;

    private static String resolvedUiFontFamily = null;
    private static String resolvedSymbolFontFamily = null;

    static String getUiFontFamily() {
        if (resolvedUiFontFamily != null) {
            return resolvedUiFontFamily;
        }
        String[] preferred = {"Segoe UI", "Tahoma", "Verdana", Font.DIALOG};
        String[] available = GraphicsEnvironment.getLocalGraphicsEnvironment().getAvailableFontFamilyNames();
        Set<String> availSet = new HashSet<>();
        for (String name : available) {
            availSet.add(name.toLowerCase(Locale.ROOT));
        }
        for (String cand : preferred) {
            if (availSet.contains(cand.toLowerCase(Locale.ROOT))) {
                resolvedUiFontFamily = cand;
                return resolvedUiFontFamily;
            }
        }
        resolvedUiFontFamily = Font.DIALOG;
        return resolvedUiFontFamily;
    }

    static String getSymbolFontFamily() {
        if (resolvedSymbolFontFamily != null) {
            return resolvedSymbolFontFamily;
        }
        String[] available = GraphicsEnvironment.getLocalGraphicsEnvironment().getAvailableFontFamilyNames();
        Set<String> availSet = new HashSet<>();
        for (String name : available) {
            availSet.add(name.toLowerCase(Locale.ROOT));
        }
        for (String cand : new String[]{"Segoe UI Symbol", Font.SANS_SERIF}) {
            if (availSet.contains(cand.toLowerCase(Locale.ROOT))) {
                resolvedSymbolFontFamily = cand;
                return resolvedSymbolFontFamily;
            }
        }
        resolvedSymbolFontFamily = Font.SANS_SERIF;
        return resolvedSymbolFontFamily;
    }

    static Font uiFont(int style, int size) {
        return new Font(getUiFontFamily(), style, size);
    }

    static Font symbolFont(Font primary) {
        return new Font(getSymbolFontFamily(), primary.getStyle(), primary.getSize());
    }

    static int measureSmartWidth(Graphics2D g, Font baseFont, String text) {
        if (text == null || text.isEmpty()) return 0;
        if (baseFont.canDisplayUpTo(text) == -1) {
            return g.getFontMetrics(baseFont).stringWidth(text);
        }
        Font symFont = symbolFont(baseFont);
        int width = 0;
        int len = text.length();
        int i = 0;
        while (i < len) {
            boolean useBase = baseFont.canDisplay(text.codePointAt(i));
            int start = i;
            while (i < len) {
                int cp = text.codePointAt(i);
                if (baseFont.canDisplay(cp) != useBase) break;
                i += Character.charCount(cp);
            }
            Font segFont = useBase ? baseFont : symFont;
            width += g.getFontMetrics(segFont).stringWidth(text.substring(start, i));
        }
        return width;
    }

    static void drawSmartString(Graphics2D g, String text, int x, int y, Font baseFont) {
        if (text == null || text.isEmpty()) return;
        if (baseFont.canDisplayUpTo(text) == -1) {
            g.setFont(baseFont);
            g.drawString(text, x, y);
            return;
        }
        Font symFont = symbolFont(baseFont);
        int curX = x;
        int len = text.length();
        int i = 0;
        while (i < len) {
            boolean useBase = baseFont.canDisplay(text.codePointAt(i));
            int start = i;
            while (i < len) {
                int cp = text.codePointAt(i);
                if (baseFont.canDisplay(cp) != useBase) break;
                i += Character.charCount(cp);
            }
            String seg = text.substring(start, i);
            Font segFont = useBase ? baseFont : symFont;
            g.setFont(segFont);
            g.drawString(seg, curX, y);
            curX += g.getFontMetrics(segFont).stringWidth(seg);
        }
        g.setFont(baseFont);
    }

    public enum Phase {
        SELECT_PLAYERS,
        ROLL_TURN_ORDER,
        BOARD_PLAY
    }

    public enum BoardSubState {
        WAIT_ROLL,
        ROLLING_DICE,
        SCORE_SPLASH,
        HOPPING,
        MODAL_BUY_PROPERTY,
        MODAL_EVENT,
        WAIT_END_TURN,
        MODAL_MANAGE_MY_ASSETS,
        MODAL_VIEW_ALL_ASSETS,
        MODAL_TRADE,
        MODAL_GAME_OVER
    }

    // =========================================================================
    // MAIN ENTRY POINT
    // =========================================================================
    public static void main(String[] args) {
        boolean exportPreviews = false;
        boolean generateCards = false;
        if (args != null) {
            for (String arg : args) {
                if ("--export-previews".equalsIgnoreCase(arg)) {
                    exportPreviews = true;
                } else if ("--generate-cards".equalsIgnoreCase(arg)) {
                    generateCards = true;
                }
            }
        }

        System.setProperty("awt.useSystemAAFontSettings", "on");
        System.setProperty("swing.aatext", "true");

        AssetCache assets = new AssetCache();
        CardArtGenerator.ensureCardAssetsGenerated(assets.getProjectRoot(), exportPreviews || generateCards);
        DemoState state = new DemoState();

        if (generateCards && !exportPreviews) {
            return;
        }
        if (exportPreviews) {
            exportPreviews(assets, state);
            return;
        }

        SwingUtilities.invokeLater(() -> {
            try {
                UIManager.setLookAndFeel(UIManager.getSystemLookAndFeelClassName());
            } catch (Exception ignored) {}

            JFrame frame = new JFrame("Cờ Tỷ Phú Việt Nam — Monopoly Edition");
            frame.setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);

            Rectangle screenBounds = GraphicsEnvironment.getLocalGraphicsEnvironment().getMaximumWindowBounds();
            int initW = Math.min(FULL_HD_W, screenBounds.width);
            int initH = Math.min(FULL_HD_H, screenBounds.height);

            DemoStagePanel stage = new DemoStagePanel(assets, state, frame);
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

    private static void exportPreviews(AssetCache assets, DemoState state) {
        File scratchDir = new File("scratch");
        if (!scratchDir.exists()) scratchDir.mkdirs();

        DemoStagePanel stage = new DemoStagePanel(assets, state, null);
        stage.setSize(FULL_HD_W, FULL_HD_H);

        // 1. SELECT_PLAYERS
        state.phase = Phase.SELECT_PLAYERS;
        state.resetSetupPlayers(4);
        stage.rebuildHotspots();
        renderToPng(stage, new File(scratchDir, "preview_1_select_players.png"));

        // 2. ROLL_TURN_ORDER (sorted + auto-start countdown active!)
        state.phase = Phase.ROLL_TURN_ORDER;
        int[][] sampleRolls = {{5, 6}, {4, 4}, {3, 4}, {2, 3}};
        for (int i = 0; i < state.playerCount; i++) {
            PlayerSlot slot = state.slots.get(i);
            slot.orderDie1 = sampleRolls[i][0];
            slot.orderDie2 = sampleRolls[i][1];
            slot.orderRolled = true;
            slot.orderRollingTicks = 0;
        }
        state.sortSlotsByRollOrder();
        state.turnOrderReady = true;
        state.autoStartCountdownTicks = 65;
        stage.rebuildHotspots();
        renderToPng(stage, new File(scratchDir, "preview_2_roll_order.png"));

        // 3. BOARD_PLAY attached to real Board + Player + PropertySquare + SCORE_SPLASH
        state.startNewRealGame();
        state.phase = Phase.BOARD_PLAY;
        state.turnNumber = 3;
        state.subState = BoardSubState.SCORE_SPLASH;
        state.slots.get(0).domainPlayer.setPosition(6);
        PropertySquare langSon = (PropertySquare) state.board.getSquare(3);
        langSon.buyAsset(state.slots.get(1).domainPlayer);
        langSon.setHouseLevel(1);
        PropertySquare haiPhong = (PropertySquare) state.board.getSquare(11);
        haiPhong.buyAsset(state.slots.get(2).domainPlayer);
        haiPhong.setHouseLevel(5);
        state.slots.get(1).domainPlayer.setPosition(3);
        state.slots.get(2).domainPlayer.setPosition(11);
        state.lastDie1 = 5;
        state.lastDie2 = 3;
        state.splashTicks = 30;
        stage.rebuildHotspots();
        renderToPng(stage, new File(scratchDir, "preview_3_dice_splash.png"));

        // 4. MODAL_BUY_PROPERTY reading real PropertySquare #9 (Phú Thọ)
        state.subState = BoardSubState.MODAL_BUY_PROPERTY;
        state.slots.get(0).domainPlayer.setPosition(9);
        state.selectedBuildLevel = 0;
        state.passedGoThisTurn = true;
        state.passGoRewardThisTurn = Player.PASS_GO_REWARD;
        state.passGoFlashTicks = 180;
        stage.rebuildHotspots();
        renderToPng(stage, new File(scratchDir, "preview_4_buy_4_levels.png"));

        // 5. BOARD_PLAY tabletop layout with top player pills & 4 bottom control buttons
        state.subState = BoardSubState.WAIT_ROLL;
        state.showBoardNotice("★ Minh ĐI QUA Ô BẮT ĐẦU (GO): +$200!");
        stage.rebuildHotspots();
        renderToPng(stage, new File(scratchDir, "preview_5_board_4_buttons.png"));

        // 6. MODAL_MANAGE_MY_ASSETS (Quản lý tài sản cá nhân)
        PropertySquare tuyenQuang = (PropertySquare) state.board.getSquare(1);
        tuyenQuang.buyAsset(state.slots.get(0).domainPlayer);
        PropertySquare phuTho = (PropertySquare) state.board.getSquare(9);
        phuTho.buyAsset(state.slots.get(0).domainPlayer);
        phuTho.setHouseLevel(2);
        state.subState = BoardSubState.MODAL_MANAGE_MY_ASSETS;
        state.manageSelectedIdx = 0;
        stage.rebuildHotspots();
        renderToPng(stage, new File(scratchDir, "preview_6_manage_assets.png"));

        // 7. MODAL_VIEW_ALL_ASSETS (Xem tài sản tất cả)
        state.subState = BoardSubState.MODAL_VIEW_ALL_ASSETS;
        state.viewFilterPlayerIdx = -1;
        state.viewPage = 0;
        stage.rebuildHotspots();
        renderToPng(stage, new File(scratchDir, "preview_7_view_all_assets.png"));

        // 8. MODAL_TRADE (Giao dịch giữa các người chơi)
        state.subState = BoardSubState.MODAL_TRADE;
        state.resetTradeDraft();
        state.tradeOfferedCash = 200;
        state.tradeOfferedAssets.add(tuyenQuang);
        state.tradeRequestedCash = 100;
        stage.rebuildHotspots();
        renderToPng(stage, new File(scratchDir, "preview_8_trade.png"));

        // 9. MODAL_EVENT (Thẻ Cơ Hội CH_09 — Đi lùi 3 ô với ảnh thẻ minh họa riêng)
        state.subState = BoardSubState.MODAL_EVENT;
        state.eventTitle = "THẺ CƠ HỘI";
        state.eventSubtitle = "Đi lùi 3 ô";
        state.eventDetail = "Lùi lại 3 ô và kích hoạt hiệu ứng của ô dừng chân.";
        state.eventImage = "card/assets/CH_09.png";
        state.eventAccent = new Color(245, 130, 35);
        stage.rebuildHotspots();
        renderToPng(stage, new File(scratchDir, "preview_9_chance_card_modal.png"));
    }

    private static void renderToPng(DemoStagePanel stage, File outFile) {
        BufferedImage img = new BufferedImage(FULL_HD_W, FULL_HD_H, BufferedImage.TYPE_INT_ARGB);
        Graphics2D g2 = img.createGraphics();
        stage.renderScene(g2, FULL_HD_W, FULL_HD_H);
        g2.dispose();
        try {
            ImageIO.write(img, "PNG", outFile);
            System.out.println("Exported: " + outFile.getAbsolutePath());
        } catch (IOException e) {
            System.err.println("Failed export " + outFile + ": " + e.getMessage());
        }
    }

    // =========================================================================
    // ASSET CACHE (PER-PACKAGE ASSETS: board/assets, player/assets, square/assets, dice/assets, card/assets)
    // =========================================================================
    static class AssetCache {
        private final File projectRoot;
        private final Map<String, BufferedImage> cache = new HashMap<>();
        private final Map<String, BufferedImage> scaledCache = new LinkedHashMap<>(256, 0.75f, true) {
            @Override
            protected boolean removeEldestEntry(Map.Entry<String, BufferedImage> eldest) {
                return size() > 256;
            }
        };

        AssetCache() {
            this.projectRoot = findProjectRoot();
        }

        File getProjectRoot() {
            return projectRoot;
        }

        private File findProjectRoot() {
            String[] candidates = {
                ".",
                "ProjectOop",
                "..",
                "d:/Code/Github/OOP Project/OOP/ProjectOop"
            };
            for (String c : candidates) {
                File f = new File(c);
                if (new File(f, "board").isDirectory() && new File(f, "square").isDirectory()) {
                    return f;
                }
            }
            return new File(".");
        }

        private File resolveAssetFile(String relativePath) {
            File direct = new File(projectRoot, relativePath);
            if (direct.exists()) return direct;

            String mapped = relativePath;
            if (!relativePath.contains("/assets/")) {
                if (relativePath.startsWith("board/")) {
                    mapped = "board/assets/" + relativePath.substring("board/".length());
                } else if (relativePath.startsWith("player/")) {
                    mapped = "player/assets/" + relativePath.substring("player/".length());
                } else if (relativePath.startsWith("dice/")) {
                    mapped = "dice/assets/" + relativePath.substring("dice/".length());
                } else if (relativePath.startsWith("squares/")) {
                    mapped = "square/assets/" + relativePath.substring("squares/".length());
                } else if (relativePath.startsWith("square/")) {
                    mapped = "square/assets/" + relativePath.substring("square/".length());
                } else if (relativePath.startsWith("buildings/")) {
                    mapped = "square/assets/" + relativePath.substring("buildings/".length());
                } else if (relativePath.startsWith("cards/")) {
                    mapped = "card/assets/" + relativePath.substring("cards/".length());
                } else if (relativePath.startsWith("card/")) {
                    mapped = "card/assets/" + relativePath.substring("card/".length());
                }
            }
            return new File(projectRoot, mapped);
        }

        BufferedImage get(String relativePath) {
            if (relativePath == null) return null;
            if (cache.containsKey(relativePath)) return cache.get(relativePath);
            File f = resolveAssetFile(relativePath);
            if (!f.exists()) {
                cache.put(relativePath, null);
                return null;
            }
            try {
                BufferedImage img = ImageIO.read(f);
                cache.put(relativePath, img);
                return img;
            } catch (IOException e) {
                cache.put(relativePath, null);
                return null;
            }
        }

        BufferedImage getScaled(BufferedImage src, int targetW, int targetH) {
            if (src == null || targetW <= 0 || targetH <= 0) {
                return src;
            }
            if (src.getWidth() == targetW && src.getHeight() == targetH) {
                return src;
            }
            String key = System.identityHashCode(src) + "@" + targetW + "x" + targetH;
            BufferedImage cached = scaledCache.get(key);
            if (cached != null) {
                return cached;
            }

            BufferedImage current = src;
            int cw = src.getWidth();
            int ch = src.getHeight();

            // Thu nhỏ đa bước (Progressive Halving) khi ảnh gốc lớn hơn nhiều lần kích thước hiển thị
            while (cw / 2 >= targetW && ch / 2 >= targetH) {
                cw = Math.max(targetW, cw / 2);
                ch = Math.max(targetH, ch / 2);
                BufferedImage next = new BufferedImage(cw, ch, BufferedImage.TYPE_INT_ARGB);
                Graphics2D g2 = next.createGraphics();
                g2.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_BILINEAR);
                g2.setRenderingHint(RenderingHints.KEY_RENDERING, RenderingHints.VALUE_RENDER_QUALITY);
                g2.setRenderingHint(RenderingHints.KEY_ALPHA_INTERPOLATION, RenderingHints.VALUE_ALPHA_INTERPOLATION_QUALITY);
                g2.drawImage(current, 0, 0, cw, ch, null);
                g2.dispose();
                current = next;
            }

            if (cw != targetW || ch != targetH) {
                BufferedImage fin = new BufferedImage(targetW, targetH, BufferedImage.TYPE_INT_ARGB);
                Graphics2D g2 = fin.createGraphics();
                g2.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_BICUBIC);
                g2.setRenderingHint(RenderingHints.KEY_RENDERING, RenderingHints.VALUE_RENDER_QUALITY);
                g2.setRenderingHint(RenderingHints.KEY_ALPHA_INTERPOLATION, RenderingHints.VALUE_ALPHA_INTERPOLATION_QUALITY);
                g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                g2.drawImage(current, 0, 0, targetW, targetH, null);
                g2.dispose();
                current = fin;
            }

            scaledCache.put(key, current);
            return current;
        }
    }

    // =========================================================================
    // DOMAIN BRIDGE & GAME STATE (WRAPS REAL BOARD, PLAYER, DICE, SQUARE)
    // =========================================================================
    static class PlayerSlot {
        final int setupId;
        String name;
        int tokenIdx;

        // Turn-order roll state
        int orderDie1 = 1;
        int orderDie2 = 1;
        boolean orderRolled = false;
        int orderRollingTicks = 0;

        // Real OOP Domain Player
        Player domainPlayer;

        PlayerSlot(int setupId, String name, int tokenIdx) {
            this.setupId = setupId;
            this.name = name;
            this.tokenIdx = tokenIdx;
        }

        int orderTotal() {
            return orderDie1 + orderDie2;
        }
    }

    static class DemoState {
        static final String[] TOKEN_FILES = {
            "player/assets/player_1_blue.png",
            "player/assets/player_2_green.png",
            "player/assets/player_3_red.png",
            "player/assets/player_4_yellow.png",
            "player/assets/player_5_purple.png",
            "player/assets/player_6_orange.png"
        };
        static final Color[] TOKEN_COLORS = {
            new Color(45, 145, 255),
            new Color(45, 195, 95),
            new Color(235, 65, 65),
            new Color(245, 195, 35),
            new Color(165, 85, 240),
            new Color(245, 130, 35)
        };
        static final String[] TOKEN_NAMES = {
            "Xanh Dương", "Xanh Lá", "Đỏ", "Vàng", "Tím", "Cam"
        };
        static final String[] UPRIGHT_CARD_FILES = {
            "square/assets/cells_40_upright/o_00_go.png",
            "square/assets/cells_40_upright/o_01_tuyen_quang.png",
            "square/assets/cells_40_upright/o_02_khi_van.png",
            "square/assets/cells_40_upright/o_03_lang_son.png",
            "square/assets/cells_40_upright/o_04_thue_thu_nhap.png",
            "square/assets/cells_40_upright/o_05_ga_lao_cai.png",
            "square/assets/cells_40_upright/o_06_thai_nguyen.png",
            "square/assets/cells_40_upright/o_07_co_hoi.png",
            "square/assets/cells_40_upright/o_08_bac_ninh.png",
            "square/assets/cells_40_upright/o_09_phu_tho.png",
            "square/assets/cells_40_upright/o_10_nha_tu.png",
            "square/assets/cells_40_upright/o_11_hai_phong.png",
            "square/assets/cells_40_upright/o_12_dien_luc_evn.png",
            "square/assets/cells_40_upright/o_13_hung_yen.png",
            "square/assets/cells_40_upright/o_14_ninh_binh.png",
            "square/assets/cells_40_upright/o_15_ga_nam_dinh.png",
            "square/assets/cells_40_upright/o_16_thanh_hoa.png",
            "square/assets/cells_40_upright/o_17_khi_van.png",
            "square/assets/cells_40_upright/o_18_nghe_an.png",
            "square/assets/cells_40_upright/o_19_ha_tinh.png",
            "square/assets/cells_40_upright/o_20_bai_do_xe.png",
            "square/assets/cells_40_upright/o_21_hue.png",
            "square/assets/cells_40_upright/o_22_co_hoi.png",
            "square/assets/cells_40_upright/o_23_da_nang.png",
            "square/assets/cells_40_upright/o_24_nha_trang.png",
            "square/assets/cells_40_upright/o_25_ga_quy_nhon.png",
            "square/assets/cells_40_upright/o_26_da_lat.png",
            "square/assets/cells_40_upright/o_27_lam_dong.png",
            "square/assets/cells_40_upright/o_28_nuoc_sach_sai_gon.png",
            "square/assets/cells_40_upright/o_29_gia_lai.png",
            "square/assets/cells_40_upright/o_30_vao_tu.png",
            "square/assets/cells_40_upright/o_31_binh_duong.png",
            "square/assets/cells_40_upright/o_32_can_tho.png",
            "square/assets/cells_40_upright/o_33_khi_van.png",
            "square/assets/cells_40_upright/o_34_vung_tau.png",
            "square/assets/cells_40_upright/o_35_ga_sai_gon.png",
            "square/assets/cells_40_upright/o_36_co_hoi.png",
            "square/assets/cells_40_upright/o_37_tp_ho_chi_minh.png",
            "square/assets/cells_40_upright/o_38_thue_cao_cap.png",
            "square/assets/cells_40_upright/o_39_ha_noi.png"
        };

        Phase phase = Phase.SELECT_PLAYERS;
        BoardSubState subState = BoardSubState.WAIT_ROLL;

        int playerCount = 4;
        final List<PlayerSlot> slots = new ArrayList<>();
        boolean turnOrderReady = false;
        int autoStartCountdownTicks = 0;
        final int autoStartMaxTicks = 105; // ~1.75 seconds after order roll finishes

        // Real OOP Domain Entities
        Board board = new Board();
        Dice dice = new Dice();
        final List<Player> domainPlayers = new ArrayList<>();
        int currentTurnIndex = 0;
        int turnNumber = 1;
        long tick = 0;

        // Board dice throw animation
        int rollTicks = 0;
        final int rollTotalTicks = 48;
        int animDie1 = 1, animDie2 = 1;
        int lastDie1 = 4, lastDie2 = 3;
        boolean rolledDouble = false;
        boolean allowExtraTurnOnDouble = true;
        boolean hasCompletedRollThisTurn = false;

        // Big score splash
        int splashTicks = 0;
        final int splashTotalTicks = 56;

        // Step-by-step hopping
        int hopStepsRemaining = 0;
        int hopFromPos = 0;
        int hopToPos = 0;
        int hopProgressTicks = 0;
        final int hopTicksPerStep = 12;
        int landedFlashPos = -1;
        int landedFlashTicks = 0;

        // Modals & Bottom 4-button action screens
        BoardSubState returnSubState = BoardSubState.WAIT_ROLL;
        int selectedBuildLevel = 0; // 0=Đất trống (0 nhà), 1..4=Nhà cấp 1..4, 5=Khách sạn
        String eventTitle = "";
        String eventSubtitle = "";
        String eventDetail = "";
        String eventImage = null;
        Color eventAccent = new Color(245, 185, 55);
        boolean pendingPostModalRedirect = false;
        boolean autoEndTurnAfterModal = false;

        // Track kept Get Out of Jail Free cards to return exact card to its deck when used
        final List<Card> heldGetOutOfJailCards = new ArrayList<>();

        // Manage My Assets modal
        int manageSelectedIdx = 0;
        int managePage = 0;
        String manageFeedback = "";

        // View All Assets modal
        int viewFilterPlayerIdx = -1;
        int viewPage = 0;

        // Trade modal
        int tradePartnerSlotIdx = -1;
        int tradeOfferedCash = 0;
        int tradeRequestedCash = 0;
        int tradeOfferedTickets = 0;
        int tradeRequestedTickets = 0;
        final Set<AssetSquare> tradeOfferedAssets = new HashSet<>();
        final Set<AssetSquare> tradeRequestedAssets = new HashSet<>();
        int tradePageLeft = 0;
        int tradePageRight = 0;
        boolean tradeAwaitingConfirm = false;
        String tradeFeedback = "";

        String boardNotice = "";
        int boardNoticeTicks = 0;
        boolean passedGoThisTurn = false;
        int passGoRewardThisTurn = 0;
        int passGoFlashTicks = 0;

        final List<String> logs = new ArrayList<>();
        final Random rng = new Random();

        DemoState() {
            resetSetupPlayers(4);
            startNewRealGame();
        }

        void resetSetupPlayers(int count) {
            this.playerCount = count;
            slots.clear();
            String[] defaults = {"Minh", "Hương", "Tuấn", "Lan", "Hoàng", "Ngọc"};
            for (int i = 0; i < count; i++) {
                slots.add(new PlayerSlot(i + 1, defaults[i], i));
            }
            turnOrderReady = false;
            autoStartCountdownTicks = 0;
            currentTurnIndex = 0;
            logs.clear();
        }

        void sortSlotsByRollOrder() {
            slots.sort((a, b) -> {
                int cmp = Integer.compare(b.orderTotal(), a.orderTotal());
                if (cmp != 0) return cmp;
                return Integer.compare(b.orderDie1, a.orderDie1);
            });
        }

        /**
         * Khởi tạo ván đấu thật bằng các class {@link Board}, {@link Dice}, {@link Player}
         * theo đúng thứ tự người chơi đã được phân định từ xúc xắc.
         */
        void startNewRealGame() {
            this.board = new Board();
            this.dice = new Dice();
            this.domainPlayers.clear();

            for (PlayerSlot slot : slots) {
                Player realPlayer = new Player(slot.name, GameController.STARTING_BALANCE);
                slot.domainPlayer = realPlayer;
                domainPlayers.add(realPlayer);
            }

            currentTurnIndex = 0;
            turnNumber = 1;
            subState = BoardSubState.WAIT_ROLL;
            returnSubState = BoardSubState.WAIT_ROLL;
            rolledDouble = false;
            allowExtraTurnOnDouble = true;
            hasCompletedRollThisTurn = false;
            pendingPostModalRedirect = false;
            autoEndTurnAfterModal = false;
            tradeAwaitingConfirm = false;
            heldGetOutOfJailCards.clear();
            boardNotice = "";
            boardNoticeTicks = 0;
            passedGoThisTurn = false;
            passGoRewardThisTurn = 0;
            passGoFlashTicks = 0;
            logs.clear();
            addLog("Khởi tạo Board (40 ô) & " + slots.size() + " Player ($" + GameController.STARTING_BALANCE + ")");
            addLog("Đi đầu theo xúc xắc: #1 " + slots.get(0).name);
        }

        int computeTotalAssetValue(Player p) {
            if (p == null) return 0;
            int total = p.getBalance();
            for (AssetSquare asset : p.getOwnedAssets()) {
                total += asset.isMortgaged() ? asset.getMortgageValue() : asset.getPrice();
                if (asset instanceof PropertySquare prop && prop.getHouseLevel() > 0) {
                    total += prop.getHouseLevel() * prop.getHouseCost();
                }
            }
            return total;
        }

        void resetTradeDraft() {
            tradeOfferedCash = 0;
            tradeRequestedCash = 0;
            tradeOfferedTickets = 0;
            tradeRequestedTickets = 0;
            tradeOfferedAssets.clear();
            tradeRequestedAssets.clear();
            tradeFeedback = "";
            tradePageLeft = 0;
            tradePageRight = 0;
            tradeAwaitingConfirm = false;
            tradePartnerSlotIdx = -1;
            for (int i = 0; i < slots.size(); i++) {
                Player p = slots.get(i).domainPlayer;
                if (i != currentTurnIndex && p != null && !p.isBankrupt()) {
                    tradePartnerSlotIdx = i;
                    break;
                }
            }
        }

        void showBoardNotice(String msg) {
            this.boardNotice = msg;
            this.boardNoticeTicks = 180;
        }

        PlayerSlot activeSlot() {
            return slots.get(currentTurnIndex);
        }

        Player activePlayer() {
            return activeSlot().domainPlayer;
        }

        PlayerSlot findSlotByDomainPlayer(Player p) {
            if (p == null) return null;
            for (PlayerSlot slot : slots) {
                if (slot.domainPlayer == p) return slot;
            }
            return null;
        }

        int activeNonBankruptCount() {
            int c = 0;
            for (PlayerSlot s : slots) {
                if (s.domainPlayer != null && !s.domainPlayer.isBankrupt()) c++;
            }
            return c;
        }

        void addLog(String msg) {
            logs.add(0, msg);
            if (logs.size() > 7) logs.remove(logs.size() - 1);
        }

        static Color awtColorFor(ColorGroup cg) {
            if (cg == null) return new Color(110, 125, 145);
            return switch (cg) {
                case BROWN -> new Color(139, 69, 19);
                case LIGHT_BLUE -> new Color(105, 185, 225);
                case PINK -> new Color(219, 60, 145);
                case ORANGE -> new Color(245, 140, 25);
                case RED -> new Color(220, 40, 40);
                case YELLOW -> new Color(225, 190, 20);
                case GREEN -> new Color(34, 155, 70);
                case DARK_BLUE -> new Color(25, 95, 195);
            };
        }

        static final int[] RENT_MULTS = {1, 5, 15, 36, 44, 52};

        static int propertyCostForLevel(PropertySquare prop, int targetHouseLevel) {
            int lvl = Math.max(0, Math.min(5, targetHouseLevel));
            if (prop.getOwner() == null) {
                return prop.getPrice() + lvl * prop.getHouseCost();
            }
            int delta = Math.max(0, lvl - prop.getHouseLevel());
            return delta * prop.getHouseCost();
        }

        static int propertyRentAtLevel(PropertySquare prop, int houseLevel) {
            int idx = Math.max(0, Math.min(5, houseLevel));
            return prop.getBaseRent() * RENT_MULTS[idx];
        }

        /**
         * Định dạng nhãn tiền thuê hiển thị thống nhất cho Đất màu, Nhà ga và Tiện ích.
         */
        static String formatAssetRentLabel(AssetSquare asset, Player viewer) {
            if (asset == null) return "$0";
            if (asset.isMortgaged()) return "$0 (Thế chấp)";
            if (asset instanceof PropertySquare) {
                return "$" + asset.calculateRent(viewer);
            }
            if (asset instanceof RailroadSquare) {
                if (asset.getOwner() == null) return "$25–$200";
                return "$" + asset.calculateRent(viewer);
            }
            if (asset instanceof UtilitySquare) {
                Player owner = asset.getOwner();
                if (owner == null) return "4×/10× xúc xắc";
                int count = 0;
                for (AssetSquare a : owner.getOwnedAssets()) {
                    if (a instanceof UtilitySquare) count++;
                }
                return (count >= 2 ? "10×" : "4×") + " xúc xắc";
            }
            return "$" + asset.calculateRent(viewer);
        }

        static String formatPropertyLevelShort(PropertySquare prop) {
            if (prop.getOwner() == null) return "Cấp 0 (Chưa sở hữu)";
            return switch (prop.getHouseLevel()) {
                case 0 -> "Đất trống (0 nhà)";
                case 1, 2, 3, 4 -> "Nhà cấp " + prop.getHouseLevel();
                case 5 -> "Khách sạn";
                default -> "Cấp " + prop.getHouseLevel();
            };
        }

        static String formatPropertyLevelFull(PropertySquare prop) {
            if (prop.getOwner() == null) return "Cấp 0: Chưa thuộc sở hữu";
            return switch (prop.getHouseLevel()) {
                case 0 -> "Đã mua đất (0 nhà)";
                case 1 -> "Cấp 1: 1 Nhà";
                case 2 -> "Cấp 2: 2 Nhà";
                case 3 -> "Cấp 3: 3 Nhà";
                case 4 -> "Cấp 4: 4 Nhà";
                case 5 -> "Cấp 5: Khách sạn";
                default -> "Cấp " + prop.getHouseLevel();
            };
        }

        /**
         * Giải thích lý do nếu {@code prop} chưa thể nâng cấp theo đúng luật {@link PropertySquare#canUpgrade(Player)}.
         * Trả về {@code null} nếu hợp lệ hoàn toàn.
         */
        static String getUpgradeBlockReason(Player p, PropertySquare prop) {
            if (p == null || prop == null) return "Dữ liệu ô đất không hợp lệ.";
            if (prop.getOwner() != p) {
                return "Bạn chưa sở hữu ô đất này — phải mua Cấp 0 (Đất trống) trước.";
            }
            if (prop.getHouseLevel() >= 5) {
                return "Ô đất đã đạt cấp tối đa (Cấp 5: Khách sạn).";
            }
            if (prop.isMortgaged()) {
                return "Ô đất đang bị thế chấp — hãy chuộc lại trước!";
            }
            ColorGroup cg = prop.getColorGroup();
            if (cg == null || !p.hasFullColorGroup(cg)) {
                int ownedCount = (cg == null) ? 0 : p.getOwnedPropertiesByColorGroup(cg).size();
                int totalInGroup = (cg == null) ? 0 : cg.getTotalProperties();
                String cgName = (cg == null) ? "không xác định" : cg.getDisplayName();
                return "Chưa đủ bộ màu " + cgName + " (" + ownedCount + "/" + totalInGroup + " ô) — phải sở hữu trọn bộ màu mới được xây nhà!";
            }
            for (PropertySquare other : p.getOwnedPropertiesByColorGroup(cg)) {
                if (other.isMortgaged()) {
                    return "Ô \"" + other.getName() + "\" cùng bộ màu đang bị thế chấp — phải chuộc hết cả bộ!";
                }
                if (other.getHouseLevel() < prop.getHouseLevel()) {
                    return "Luật xây đều tay: Phải nâng \"" + other.getName() + "\" lên Cấp " + prop.getHouseLevel() + " trước!";
                }
            }
            if (p.getBalance() < prop.getHouseCost()) {
                return "Không đủ tiền nâng nhà (Cần $" + prop.getHouseCost() + ", hiện có $" + p.getBalance() + ").";
            }
            return null;
        }

        static String getDowngradeBlockReason(Player p, PropertySquare prop) {
            if (p == null || prop == null || prop.getOwner() != p) {
                return "Bạn không sở hữu ô đất này.";
            }
            if (prop.getHouseLevel() <= 0) {
                return "Ô đất chưa có nhà để bán.";
            }
            ColorGroup cg = prop.getColorGroup();
            if (cg != null) {
                for (PropertySquare other : p.getOwnedPropertiesByColorGroup(cg)) {
                    if (other.getHouseLevel() > prop.getHouseLevel()) {
                        return "Luật bán đều tay: Phải bán bớt nhà ở \"" + other.getName()
                                + "\" (Cấp " + other.getHouseLevel() + ") trước!";
                    }
                }
            }
            return null;
        }

        static boolean canDowngradeProperty(Player p, PropertySquare prop) {
            return getDowngradeBlockReason(p, prop) == null;
        }
    }

    // =========================================================================
    // HOTSPOTS
    // =========================================================================
    interface HotspotRenderer {
        void draw(Graphics2D g, Hotspot h);
    }

    static class Hotspot {
        final String id;
        final Rectangle2D bounds;
        final Runnable onClick;
        final HotspotRenderer renderer;
        float scale = 1.0f;
        float hover = 0.0f;
        boolean hovered = false;
        boolean pressed = false;

        Hotspot(String id, double x, double y, double w, double h, Runnable onClick, HotspotRenderer renderer) {
            this.id = id;
            this.bounds = new Rectangle2D.Double(x, y, w, h);
            this.onClick = onClick;
            this.renderer = renderer;
        }

        void update() {
            float ts = pressed ? 0.95f : (hovered ? 1.05f : 1.0f);
            float th = hovered ? 1.0f : 0.0f;
            scale += (ts - scale) * 0.28f;
            hover += (th - hover) * 0.25f;
        }
    }

    // =========================================================================
    // STAGE PANEL (RENDER + ANIMATION + REAL DOMAIN EXECUTION)
    // =========================================================================
    static class DemoStagePanel extends JPanel {
        private final AssetCache assets;
        private final DemoState state;
        private final JFrame ownerFrame;
        private final List<Hotspot> hotspots = new ArrayList<>();
        private javax.swing.Timer loopTimer;

        private final Font fBig = uiFont(Font.BOLD, 30);
        private final Font fTitle = uiFont(Font.BOLD, 22);
        private final Font fMed = uiFont(Font.BOLD, 17);
        private final Font fSmall = uiFont(Font.BOLD, 14);
        private final Font fTiny = uiFont(Font.BOLD, 12);

        private static final int BOARD_SIZE = 524;
        private static final int BOARD_X = (LOGICAL_W - BOARD_SIZE) / 2; // 378
        private static final int BOARD_Y = 80; // 80..604

        DemoStagePanel(AssetCache assets, DemoState state, JFrame ownerFrame) {
            this.assets = assets;
            this.state = state;
            this.ownerFrame = ownerFrame;
            setDoubleBuffered(true);
            setBackground(new Color(14, 24, 38));
            rebuildHotspots();
            installMouse();
        }

        void startLoop() {
            loopTimer = new javax.swing.Timer(16, e -> {
                state.tick++;
                tickAnimations();
                for (Hotspot h : hotspots) h.update();
                repaint();
            });
            loopTimer.start();
        }

        private void tickAnimations() {
            if (state.landedFlashTicks > 0) state.landedFlashTicks--;
            if (state.passGoFlashTicks > 0) state.passGoFlashTicks--;
            if (state.boardNoticeTicks > 0
                    && (state.subState == BoardSubState.WAIT_ROLL || state.subState == BoardSubState.WAIT_END_TURN)) {
                state.boardNoticeTicks--;
            }

            // Phase 2: Turn-order roll & automatic start into BOARD_PLAY!
            if (state.phase == Phase.ROLL_TURN_ORDER) {
                for (PlayerSlot slot : state.slots) {
                    if (slot.orderRollingTicks > 0) {
                        slot.orderRollingTicks--;
                        if (slot.orderRollingTicks % 3 == 0) {
                            state.dice.roll();
                            slot.orderDie1 = state.dice.getDie1();
                            slot.orderDie2 = state.dice.getDie2();
                        }
                        if (slot.orderRollingTicks == 0) {
                            slot.orderRolled = true;
                            ensureUniqueOrderRoll(slot);
                        }
                    }
                }
                if (!state.turnOrderReady && allPlayersRolledOrder()) {
                    state.sortSlotsByRollOrder();
                    state.turnOrderReady = true;
                    state.autoStartCountdownTicks = state.autoStartMaxTicks;
                    rebuildHotspots();
                }

                // Auto-start countdown -> straight into BOARD_PLAY!
                if (state.turnOrderReady && state.autoStartCountdownTicks > 0) {
                    state.autoStartCountdownTicks--;
                    if (state.autoStartCountdownTicks == 0) {
                        enterBoardWithRealGame();
                    }
                }
            }

            // Phase 3: Board gameplay animations
            if (state.phase == Phase.BOARD_PLAY) {
                if (state.subState == BoardSubState.ROLLING_DICE) {
                    state.rollTicks++;
                    if (state.rollTicks < state.rollTotalTicks - 8) {
                        int freq = (state.rollTicks < 22) ? 3 : 6;
                        if (state.rollTicks % freq == 0) {
                            state.animDie1 = 1 + state.rng.nextInt(6);
                            state.animDie2 = 1 + state.rng.nextInt(6);
                        }
                    } else {
                        state.animDie1 = state.lastDie1;
                        state.animDie2 = state.lastDie2;
                    }
                    if (state.rollTicks >= state.rollTotalTicks) {
                        state.subState = BoardSubState.SCORE_SPLASH;
                        state.splashTicks = 0;
                        rebuildHotspots();
                    }
                } else if (state.subState == BoardSubState.SCORE_SPLASH) {
                    state.splashTicks++;
                    if (state.splashTicks >= state.splashTotalTicks) {
                        afterScoreSplash();
                    }
                } else if (state.subState == BoardSubState.HOPPING) {
                    state.hopProgressTicks++;
                    if (state.hopProgressTicks >= state.hopTicksPerStep) {
                        Player activeP = state.activePlayer();
                        activeP.setPosition(state.hopToPos);
                        state.landedFlashPos = state.hopToPos;
                        state.landedFlashTicks = 14;

                        // Pass GO reward via real Player.passGo()
                        if (state.hopToPos == 0) {
                            activeP.passGo();
                            state.passedGoThisTurn = true;
                            state.passGoRewardThisTurn += Player.PASS_GO_REWARD;
                            state.passGoFlashTicks = 210;
                            state.showBoardNotice("★ " + activeP.getName() + " ĐI QUA Ô BẮT ĐẦU (GO): +$" + Player.PASS_GO_REWARD + "!");
                            state.addLog(activeP.getName() + " đi qua ô GO (+$" + Player.PASS_GO_REWARD + ")!");
                        }

                        state.hopStepsRemaining--;
                        if (state.hopStepsRemaining > 0) {
                            state.hopFromPos = state.hopToPos;
                            state.hopToPos = (state.hopToPos + 1) % 40;
                            state.hopProgressTicks = 0;
                        } else {
                            Square landedSq = state.board.getSquare(activeP.getPosition());
                            handleRealSquareInteraction(activeP, landedSq);
                        }
                    }
                }
            }
        }

        private void ensureUniqueOrderRoll(PlayerSlot rolledSlot) {
            Set<Integer> used = new HashSet<>();
            for (PlayerSlot other : state.slots) {
                if (other != rolledSlot && other.orderRolled) {
                    used.add(other.orderTotal());
                }
            }
            int safety = 0;
            while (used.contains(rolledSlot.orderTotal()) && safety++ < 40) {
                state.dice.roll();
                rolledSlot.orderDie1 = state.dice.getDie1();
                rolledSlot.orderDie2 = state.dice.getDie2();
            }
        }

        private boolean allPlayersRolledOrder() {
            for (PlayerSlot slot : state.slots) {
                if (!slot.orderRolled || slot.orderRollingTicks > 0) return false;
            }
            return true;
        }

        private void triggerTurnOrderRollAll() {
            if (allPlayersRolledOrder()) {
                if (!state.turnOrderReady) {
                    state.sortSlotsByRollOrder();
                    state.turnOrderReady = true;
                }
                enterBoardWithRealGame();
                return;
            }
            for (int i = 0; i < state.slots.size(); i++) {
                PlayerSlot slot = state.slots.get(i);
                if (!slot.orderRolled && slot.orderRollingTicks == 0) {
                    slot.orderRollingTicks = 34 + i * 7;
                }
            }
        }

        private void enterBoardWithRealGame() {
            state.startNewRealGame();
            state.phase = Phase.BOARD_PLAY;
            rebuildHotspots();
        }

        /**
         * Đổ xúc xắc thật bằng {@link Dice#roll()}.
         */
        private void beginBoardRoll() {
            if (state.subState != BoardSubState.WAIT_ROLL) return;
            state.autoEndTurnAfterModal = false;
            state.passedGoThisTurn = false;
            state.passGoRewardThisTurn = 0;
            state.dice.roll();
            state.lastDie1 = state.dice.getDie1();
            state.lastDie2 = state.dice.getDie2();
            state.rolledDouble = state.dice.isDouble();
            state.rollTicks = 0;
            state.subState = BoardSubState.ROLLING_DICE;
            rebuildHotspots();
        }

        private void returnGetOutOfJailCardToDeck() {
            if (!state.heldGetOutOfJailCards.isEmpty()) {
                Card card = state.heldGetOutOfJailCards.remove(0);
                if (card.getCardType() == CardType.COMMUNITY_CHEST) {
                    state.board.getCommunityChestDeck().returnCard(card);
                } else {
                    state.board.getChanceDeck().returnCard(card);
                }
            } else {
                state.board.getChanceDeck().returnCard(new ProjectOop.card.ActionCard(
                        "JAIL_FREE", CardType.CHANCE, "Thẻ ra tù miễn phí",
                        "Thẻ này được giữ lại cho đến khi cần dùng hoặc bán lại.",
                        (p, a, b) -> p.addOutOfJailTicket(), true));
            }
        }

        /**
         * Xử lý sau hiệu ứng hiện to tổng điểm: kiểm tra tù / speeding 3 lần đôi / bắt đầu nhảy ô.
         */
        private void afterScoreSplash() {
            Player activeP = state.activePlayer();
            int steps = state.dice.getTotal();

            // 1. Nếu đang ở tù (Cách 3: Tung xúc xắc thử vận may ra số đôi)
            if (activeP.isInJail()) {
                JailSquare jailSq = (JailSquare) state.board.getSquare(JailSquare.JAIL_POSITION);
                activeP.setTurnsInJail(activeP.getTurnsInJail() + 1);
                activeP.setLastDiceRoll(steps);

                if (state.dice.isDouble()) {
                    // Ra số đôi: thoát tù ngay và đi theo tổng nút, KHÔNG được tung thêm lượt
                    activeP.releaseFromJail();
                    state.rolledDouble = false;
                    state.allowExtraTurnOnDouble = false;
                    state.autoEndTurnAfterModal = false;
                    state.addLog("🔓 " + activeP.getName() + " đổ ĐÔI (" + state.lastDie1 + "+" + state.lastDie2 + ") thoát tù!");
                    state.showBoardNotice("🔓 " + activeP.getName() + " đổ ĐÔI ra tù! Di chuyển " + steps + " bước (không được tung thêm).");
                    startHopping(activeP.getPosition(), steps);
                    return;
                } else if (activeP.getTurnsInJail() >= 3) {
                    // Lượt thứ 3 không ra đôi: bắt buộc nộp $50, thoát tù và di chuyển đúng số nút lần 3
                    int balBefore = activeP.getBalance();
                    boolean bankrupt = false;
                    if (!jailSq.payBail(activeP)) {
                        int paid = balBefore;
                        activeP.deductMoney(balBefore);
                        int shortage = JailSquare.BAIL_AMOUNT - paid;
                        bankrupt = resolveDebtShortageUI(activeP, shortage, null);
                    }
                    state.rolledDouble = false;
                    state.allowExtraTurnOnDouble = false;
                    if (!bankrupt && !activeP.isBankrupt()) {
                        activeP.releaseFromJail();
                        state.autoEndTurnAfterModal = false;
                        state.addLog("⌛ Lượt tù thứ 3: " + activeP.getName() + " bắt buộc nộp $" + JailSquare.BAIL_AMOUNT + " ra tù và đi " + steps + " bước.");
                        state.showBoardNotice("⌛ Lượt tù 3: Bắt buộc nộp $" + JailSquare.BAIL_AMOUNT + ", ra tù & đi " + steps + " bước!");
                        startHopping(activeP.getPosition(), steps);
                    } else {
                        state.autoEndTurnAfterModal = true;
                        state.eventTitle = "PHÁ SẢN KHI NỘP PHẠT TÙ!";
                        state.eventSubtitle = activeP.getName() + " không đủ $" + JailSquare.BAIL_AMOUNT + " nộp phạt ở lượt tù thứ 3!";
                        state.eventDetail = "Toàn bộ tài sản đã được thu hồi về Ngân hàng.";
                        state.eventImage = DemoState.UPRIGHT_CARD_FILES[10];
                        state.eventAccent = new Color(220, 55, 55);
                        state.subState = BoardSubState.MODAL_EVENT;
                        rebuildHotspots();
                    }
                    return;
                } else {
                    // Không ra đôi ở lượt 1 hoặc lượt 2: giữ nguyên trong tù và KẾT THÚC LƯỢT NGAY
                    state.rolledDouble = false;
                    state.allowExtraTurnOnDouble = false;
                    state.autoEndTurnAfterModal = true;
                    state.eventTitle = "KHÔNG RA ĐÔI — Ở LẠI TÙ (" + activeP.getTurnsInJail() + "/3)";
                    state.eventSubtitle = activeP.getName() + " tung được " + state.lastDie1 + " + " + state.lastDie2 + " (Không phải số đôi).";
                    state.eventDetail = "Bạn vẫn ở nguyên trong tù và lượt chơi kết thúc. Lượt sau có thể nộp $50, dùng thẻ Ra tù hoặc tung tiếp.";
                    state.eventImage = DemoState.UPRIGHT_CARD_FILES[10];
                    state.eventAccent = new Color(235, 115, 45);
                    state.subState = BoardSubState.MODAL_EVENT;
                    state.addLog("🔒 " + activeP.getName() + " không ra đôi -> ở lại tù (" + activeP.getTurnsInJail() + "/3).");
                    rebuildHotspots();
                    return;
                }
            }

            // 2. Luật Speeding (3 lần đổ đôi liên tiếp vào tù) thông qua Player.handleDiceRoll(Dice)
            boolean speeding = activeP.handleDiceRoll(state.dice);
            if (speeding) {
                state.rolledDouble = false;
                state.allowExtraTurnOnDouble = false;
                state.pendingPostModalRedirect = false;
                state.autoEndTurnAfterModal = true;
                state.eventTitle = "VI PHẠM TỐC ĐỘ (3 LẦN ĐÔI)!";
                state.eventSubtitle = activeP.getName() + " đổ đôi 3 lần liên tiếp và bị áp giải vào Nhà Tù!";
                state.eventDetail = "Vị trí: Ô #10 (Nhà Tù) • Không nhận $200 qua GO • Lượt kết thúc ngay.";
                state.eventImage = DemoState.UPRIGHT_CARD_FILES[30];
                state.eventAccent = new Color(230, 65, 55);
                state.subState = BoardSubState.MODAL_EVENT;
                state.addLog("🚔 " + activeP.getName() + " đổ đôi 3 lần -> Vào Tù & kết thúc lượt!");
                rebuildHotspots();
                return;
            }

            // 3. Bình thường: bắt đầu nhảy từng ô
            state.allowExtraTurnOnDouble = true;
            state.autoEndTurnAfterModal = false;
            state.addLog(activeP.getName() + " đổ " + state.lastDie1 + " + " + state.lastDie2 + " = " + steps
                    + (state.rolledDouble ? " (Đổ Đôi!)" : ""));
            startHopping(activeP.getPosition(), steps);
        }

        private void startHopping(int startPos, int steps) {
            state.hopStepsRemaining = steps;
            state.hopFromPos = startPos;
            state.hopToPos = (startPos + 1) % 40;
            state.hopProgressTicks = 0;
            state.subState = BoardSubState.HOPPING;
            rebuildHotspots();
        }

        /**
         * Kích hoạt tương tác đa hình trực tiếp với {@link Square} thật từ {@link Board}.
         */
        private void handleRealSquareInteraction(Player activeP, Square sq) {
            state.addLog(activeP.getName() + " đáp xuống Ô #" + sq.getPosition() + ": " + sq.getName());
            state.pendingPostModalRedirect = false;

            if (sq instanceof PropertySquare prop) {
                if (prop.getOwner() == null) {
                    state.selectedBuildLevel = 0;
                    state.subState = BoardSubState.MODAL_BUY_PROPERTY;
                    rebuildHotspots();
                    return;
                } else if (prop.getOwner() == activeP) {
                    if (prop.getHouseLevel() < 5) {
                        state.selectedBuildLevel = prop.getHouseLevel() + 1;
                        state.subState = BoardSubState.MODAL_BUY_PROPERTY;
                        rebuildHotspots();
                        return;
                    }
                    state.eventTitle = "TÀI SẢN CỦA BẠN (CẤP TỐI ĐA)";
                    state.eventSubtitle = prop.getName() + " đã đạt cấp Khách Sạn (Cấp 5)!";
                    state.eventDetail = "Chủ sở hữu: " + activeP.getName() + " • Tiền thuê hiện tại: $" + prop.calculateRent(activeP);
                    state.eventImage = DemoState.UPRIGHT_CARD_FILES[sq.getPosition()];
                    state.eventAccent = DemoState.awtColorFor(prop.getColorGroup());
                    state.subState = BoardSubState.MODAL_EVENT;
                    rebuildHotspots();
                    return;
                } else {
                    handleOtherOwnerRent(activeP, prop);
                    return;
                }
            }

            if (sq instanceof AssetSquare asset) {
                if (asset.getOwner() == null) {
                    state.selectedBuildLevel = 0;
                    state.subState = BoardSubState.MODAL_BUY_PROPERTY;
                    rebuildHotspots();
                    return;
                } else if (asset.getOwner() == activeP) {
                    state.eventTitle = "TÀI SẢN CỦA BẠN";
                    state.eventSubtitle = activeP.getName() + " ghé thăm " + asset.getName() + " của mình (An toàn).";
                    state.eventDetail = "Số dư hiện tại: $" + activeP.getBalance();
                    state.eventImage = DemoState.UPRIGHT_CARD_FILES[sq.getPosition()];
                    state.eventAccent = new Color(75, 185, 135);
                    state.subState = BoardSubState.MODAL_EVENT;
                    rebuildHotspots();
                    return;
                } else {
                    handleOtherOwnerRent(activeP, asset);
                    return;
                }
            }

            if (sq instanceof CardSquare cardSq) {
                int posBefore = activeP.getPosition();
                int balBefore = activeP.getBalance();
                Card drawn = cardSq.applyEffect(activeP, state.domainPlayers, null);
                boolean isChance = (cardSq.getCardType() == CardType.CHANCE);

                state.eventTitle = isChance ? "THẺ CƠ HỘI" : "THẺ KHÍ VẬN";
                if (drawn != null) {
                    state.eventSubtitle = drawn.getTitle();
                    state.eventDetail = drawn.getDescription()
                            + (drawn.isKeptByPlayer() ? " (Đã cất vào túi đồ!)" : "");
                    state.addLog(activeP.getName() + " rút: " + drawn.getTitle());
                } else {
                    state.eventSubtitle = "Không có thẻ trong xấp bài";
                    state.eventDetail = "";
                }
                int diff = activeP.getBalance() - balBefore;
                if (diff != 0) {
                    state.eventDetail += " | Số dư: " + (diff > 0 ? "+$" + diff : "-$" + (-diff));
                }
                String candidatePath = (drawn != null) ? ("card/assets/" + drawn.getId() + ".png") : null;
                state.eventImage = (candidatePath != null && assets.get(candidatePath) != null)
                        ? candidatePath
                        : (isChance ? "card/assets/card_template_chance.png" : "card/assets/card_template_chest.png");
                state.eventAccent = isChance ? new Color(245, 130, 35) : new Color(240, 195, 35);

                if (drawn != null && drawn.isKeptByPlayer()) {
                    state.heldGetOutOfJailCards.add(drawn);
                }

                if (drawn != null && !"CH_09".equals(drawn.getId()) && !activeP.isInJail() && activeP.getPosition() < posBefore) {
                    state.passedGoThisTurn = true;
                    state.passGoRewardThisTurn += Player.PASS_GO_REWARD;
                    state.passGoFlashTicks = 210;
                    state.showBoardNotice("★ " + activeP.getName() + " ĐI QUA Ô BẮT ĐẦU (GO): +$" + Player.PASS_GO_REWARD + "!");
                }

                // Nếu thẻ bài đưa người chơi vào tù: hủy bỏ mọi lượt đôi & kết thúc lượt ngay sau khi đóng thông báo
                if (activeP.isInJail()) {
                    state.rolledDouble = false;
                    state.allowExtraTurnOnDouble = false;
                    state.pendingPostModalRedirect = false;
                    state.autoEndTurnAfterModal = true;
                } else if (activeP.getPosition() != posBefore) {
                    // Nếu thẻ bài dịch chuyển người chơi đến ô khác, kích hoạt tiếp ô mới khi đóng modal!
                    state.pendingPostModalRedirect = true;
                }
                state.subState = BoardSubState.MODAL_EVENT;
                rebuildHotspots();
                return;
            }

            if (sq instanceof TaxSquare taxSq) {
                int tax = taxSq.getTaxAmount();
                int before = activeP.getBalance();
                taxSq.applyEffect(activeP);
                int paid = before - activeP.getBalance();
                int shortage = Math.max(0, tax - paid);
                boolean bankrupt = false;
                if (shortage > 0) {
                    bankrupt = resolveDebtShortageUI(activeP, shortage, null);
                }

                state.eventTitle = taxSq.getName().toUpperCase();
                if (bankrupt || activeP.isBankrupt()) {
                    state.autoEndTurnAfterModal = true;
                    state.eventSubtitle = activeP.getName() + " PHÁ SẢN vì không đủ $" + tax + " nộp thuế!";
                    state.eventDetail = "Toàn bộ tài sản đã được thu hồi về Ngân hàng.";
                } else {
                    state.eventSubtitle = activeP.getName() + " nộp thuế $" + tax + " cho Ngân hàng"
                            + (shortage > 0 ? " (đã thế chấp tự động để trả nợ)." : ".");
                    state.eventDetail = "Số dư còn lại: $" + activeP.getBalance();
                }
                state.eventImage = DemoState.UPRIGHT_CARD_FILES[sq.getPosition()];
                state.eventAccent = new Color(220, 75, 70);
                state.addLog("🏛 " + activeP.getName() + " nộp thuế $" + tax);
                state.subState = BoardSubState.MODAL_EVENT;
                rebuildHotspots();
                return;
            }

            if (sq instanceof JailSquare jailSq) {
                jailSq.applyEffect(activeP);
                if (jailSq.isGoToJail()) {
                    state.rolledDouble = false;
                    state.allowExtraTurnOnDouble = false;
                    state.pendingPostModalRedirect = false;
                    state.autoEndTurnAfterModal = true;
                    state.eventTitle = "VÀO NHÀ TÙ!";
                    state.eventSubtitle = activeP.getName() + " bị đưa thẳng tới Nhà Tù (Ô #10)!";
                    state.eventDetail = "Không nhận $200 qua GO • Lượt hiện tại kết thúc ngay.";
                    state.eventImage = DemoState.UPRIGHT_CARD_FILES[30];
                    state.eventAccent = new Color(235, 95, 45);
                    state.addLog("🚔 " + activeP.getName() + " vào Nhà Tù (#10) & kết thúc lượt!");
                } else {
                    state.eventTitle = "THĂM NHÀ TÙ";
                    state.eventSubtitle = activeP.getName() + " chỉ ghé thăm Nhà Tù — hoàn toàn tự do.";
                    state.eventDetail = "Số dư: $" + activeP.getBalance();
                    state.eventImage = DemoState.UPRIGHT_CARD_FILES[10];
                    state.eventAccent = new Color(85, 165, 225);
                }
                state.subState = BoardSubState.MODAL_EVENT;
                rebuildHotspots();
                return;
            }

            // GoSquare / FreeParkingSquare
            sq.applyEffect(activeP);
            if (sq instanceof GoSquare) {
                state.eventTitle = "Ô BẮT ĐẦU (GO) — NHẬN LƯƠNG +$" + Player.PASS_GO_REWARD;
                state.eventSubtitle = activeP.getName() + " đến ô Bắt Đầu (GO) và nhận +$" + Player.PASS_GO_REWARD + " tiền lương!";
                state.eventDetail = "Số dư hiện tại: $" + activeP.getBalance()
                        + "  •  Tổng tài sản: $" + state.computeTotalAssetValue(activeP);
            } else {
                state.eventTitle = sq.getName().toUpperCase();
                state.eventSubtitle = activeP.getName() + " nghỉ ngơi miễn phí tại Bãi Đỗ Xe.";
                state.eventDetail = "An toàn không mất phí.";
            }
            state.eventImage = DemoState.UPRIGHT_CARD_FILES[sq.getPosition()];
            state.eventAccent = new Color(75, 185, 135);
            state.subState = BoardSubState.MODAL_EVENT;
            rebuildHotspots();
        }

        private void handleOtherOwnerRent(Player visitor, AssetSquare asset) {
            Player owner = asset.getOwner();
            if (asset.isMortgaged()) {
                state.eventTitle = "ĐẤT ĐANG THẾ CHẤP";
                state.eventSubtitle = asset.getName() + " của " + owner.getName() + " đang thế chấp — Miễn tiền thuê!";
                state.eventDetail = "Số dư của " + visitor.getName() + ": $" + visitor.getBalance();
                state.eventImage = DemoState.UPRIGHT_CARD_FILES[asset.getPosition()];
                state.eventAccent = new Color(95, 175, 155);
                state.subState = BoardSubState.MODAL_EVENT;
                rebuildHotspots();
                return;
            }

            int rent = asset.calculateRent(visitor);
            int before = visitor.getBalance();
            asset.applyEffect(visitor); // Real AssetSquare deduct + transfer to owner!
            int paid = before - visitor.getBalance();
            int shortage = Math.max(0, rent - paid);
            boolean bankrupt = false;
            if (shortage > 0) {
                bankrupt = resolveDebtShortageUI(visitor, shortage, owner);
            }

            String jailOwnerNote = owner.isInJail() ? " (Chủ đất đang ở tù vẫn nhận tiền thuê!)" : "";
            if (bankrupt || visitor.isBankrupt()) {
                state.autoEndTurnAfterModal = true;
                state.eventTitle = "PHÁ SẢN KHI TRẢ TIỀN THUÊ";
                state.eventSubtitle = visitor.getName() + " không đủ $" + rent + " trả cho " + owner.getName() + " và bị loại!";
                state.eventDetail = "Toàn bộ tiền & tài sản của " + visitor.getName() + " đã chuyển cho " + owner.getName() + ".";
            } else {
                state.eventTitle = "TRẢ TIỀN THUÊ TÀI SẢN";
                state.eventSubtitle = visitor.getName() + " trả $" + rent + " cho chủ sở hữu " + owner.getName() + jailOwnerNote;
                state.eventDetail = "Tại " + asset.getName()
                        + (shortage > 0 ? " (Đã thế chấp tự động để thanh toán đủ)" : " (Số dư còn: $" + visitor.getBalance() + ")");
            }
            state.eventImage = DemoState.UPRIGHT_CARD_FILES[asset.getPosition()];
            state.eventAccent = new Color(235, 85, 75);
            state.addLog("💸 " + visitor.getName() + " trả $" + rent + " cho " + owner.getName());
            state.subState = BoardSubState.MODAL_EVENT;
            rebuildHotspots();
        }

        /**
         * Giải quyết nợ còn thiếu theo đúng quy trình {@link GameController#resolveDebtShortage}:
         * tự động thế chấp tài sản hợp lệ, nếu vẫn không đủ thì tuyên bố phá sản.
         */
        private boolean resolveDebtShortageUI(Player debtor, int shortage, Player creditor) {
            if (shortage <= 0) return false;

            for (AssetSquare asset : new ArrayList<>(debtor.getOwnedAssets())) {
                if (debtor.getBalance() >= shortage) break;
                if (asset.canMortgage(debtor)) {
                    asset.mortgage(debtor);
                    state.addLog("🏦 " + debtor.getName() + " tự động thế chấp " + asset.getName() + " (+$" + asset.getMortgageValue() + ")");
                }
            }

            if (debtor.getBalance() >= shortage) {
                debtor.deductMoney(shortage);
                if (creditor != null) {
                    creditor.addMoney(shortage);
                }
                return false;
            }

            // Phá sản
            if (creditor == null) {
                for (AssetSquare a : new ArrayList<>(debtor.getOwnedAssets())) {
                    a.setOwner(null);
                    a.setMortgaged(false);
                    if (a instanceof PropertySquare prop) prop.setHouseLevel(0);
                    debtor.removeAsset(a);
                }
            } else {
                creditor.addMoney(debtor.getBalance());
                for (AssetSquare a : new ArrayList<>(debtor.getOwnedAssets())) {
                    a.setOwner(creditor);
                    creditor.addAsset(a);
                    debtor.removeAsset(a);
                }
                while (debtor.useOutOfJailTicket()) {
                    creditor.addOutOfJailTicket();
                }
            }
            debtor.deductMoney(debtor.getBalance());
            debtor.setBankrupt(true);
            state.addLog("💀 " + debtor.getName() + " đã PHÁ SẢN!");
            return true;
        }

        private void finishModalAndReturnToBoard() {
            if (state.pendingPostModalRedirect) {
                state.pendingPostModalRedirect = false;
                Player activeP = state.activePlayer();
                Square newSq = state.board.getSquare(activeP.getPosition());
                handleRealSquareInteraction(activeP, newSq);
                return;
            }

            if (state.activeNonBankruptCount() <= 1) {
                state.autoEndTurnAfterModal = false;
                state.subState = BoardSubState.MODAL_GAME_OVER;
                rebuildHotspots();
                return;
            }

            if (state.activePlayer().isBankrupt() || state.autoEndTurnAfterModal) {
                state.autoEndTurnAfterModal = false;
                endCurrentTurnAndAdvance();
                return;
            }

            if (state.rolledDouble && state.allowExtraTurnOnDouble && !state.activePlayer().isInJail()) {
                state.hasCompletedRollThisTurn = false;
                state.subState = BoardSubState.WAIT_ROLL;
                state.showBoardNotice("⚡ " + state.activePlayer().getName() + " ĐỔ ĐÔI! Bạn được tung xúc xắc thêm 1 lần nữa!");
                rebuildHotspots();
                return;
            }

            state.hasCompletedRollThisTurn = true;
            state.subState = BoardSubState.WAIT_END_TURN;
            rebuildHotspots();
        }

        private void endCurrentTurnAndAdvance() {
            if (state.activeNonBankruptCount() <= 1) {
                state.subState = BoardSubState.MODAL_GAME_OVER;
                rebuildHotspots();
                return;
            }

            int guard = 0;
            do {
                state.currentTurnIndex = (state.currentTurnIndex + 1) % state.playerCount;
                guard++;
            } while (state.activePlayer().isBankrupt() && guard < state.playerCount);

            state.activePlayer().resetConsecutiveDoubles();
            state.rolledDouble = false;
            state.allowExtraTurnOnDouble = true;
            state.hasCompletedRollThisTurn = false;
            state.autoEndTurnAfterModal = false;
            state.pendingPostModalRedirect = false;
            state.tradeAwaitingConfirm = false;
            state.turnNumber++;
            state.boardNotice = "";
            state.boardNoticeTicks = 0;
            state.passedGoThisTurn = false;
            state.passGoRewardThisTurn = 0;
            state.passGoFlashTicks = 0;
            state.subState = BoardSubState.WAIT_ROLL;
            rebuildHotspots();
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

        // =====================================================================
        // HOTSPOTS PER PHASE
        // =====================================================================
        void rebuildHotspots() {
            hotspots.clear();
            setCursor(Cursor.getDefaultCursor());

            switch (state.phase) {
                case SELECT_PLAYERS -> buildSelectPlayersHotspots();
                case ROLL_TURN_ORDER -> buildRollOrderHotspots();
                case BOARD_PLAY -> buildBoardPlayHotspots();
            }
        }

        private void buildSelectPlayersHotspots() {
            for (int i = 0; i < 5; i++) {
                final int count = 2 + i;
                double bx = 250 + i * 160;
                hotspots.add(new Hotspot("sel_count_" + count, bx, 128, 144, 52, () -> {
                    state.resetSetupPlayers(count);
                    rebuildHotspots();
                }, (g, h) -> drawButton3D(g, h, count + " Người",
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

                hotspots.add(new Hotspot("sel_player_" + i, cx, cy, cardW, ch - 52, () -> {
                    PlayerSlot p = state.slots.get(idx);
                    String name = JOptionPane.showInputDialog(ownerFrame, "Nhập tên Người chơi " + p.setupId + ":", p.name);
                    if (name != null && !name.trim().isEmpty()) {
                        p.name = name.trim();
                    }
                }, (g, h) -> drawSelectPlayerCard(g, h, idx)));

                hotspots.add(new Hotspot("sel_token_" + i, cx + 14, cy + ch - 46, cardW - 28, 36, () -> {
                    PlayerSlot p = state.slots.get(idx);
                    p.tokenIdx = (p.tokenIdx + 1) % DemoState.TOKEN_FILES.length;
                }, (g, h) -> drawButton3D(g, h, "Đổi màu quân", DemoState.TOKEN_COLORS[state.slots.get(idx).tokenIdx], true)));
            }

            hotspots.add(new Hotspot("go_turn_order", 310, 585, 660, 74, () -> {
                for (PlayerSlot p : state.slots) {
                    p.orderRolled = false;
                    p.orderRollingTicks = 0;
                }
                state.turnOrderReady = false;
                state.autoStartCountdownTicks = 0;
                state.phase = Phase.ROLL_TURN_ORDER;
                rebuildHotspots();
            }, (g, h) -> drawButton3D(g, h, "🎲  TIẾP TỤC: TUNG XÚC XẮC PHÂN ĐỊNH LƯỢT", new Color(240, 155, 18), true)));
        }

        private void buildRollOrderHotspots() {
            hotspots.add(new Hotspot("order_back", 24, 18, 170, 44, () -> {
                state.phase = Phase.SELECT_PLAYERS;
                rebuildHotspots();
            }, (g, h) -> drawButton3D(g, h, "◀ Chọn lại", new Color(55, 70, 95), true)));

            int n = state.playerCount;
            double cardW = (n <= 4) ? 236 : (n == 5 ? 210 : 184);
            double gap = (n <= 4) ? 30 : (n == 5 ? 18 : 14);
            double startX = (LOGICAL_W - (n * cardW + (n - 1) * gap)) / 2.0;

            for (int i = 0; i < n; i++) {
                final int idx = i;
                double cx = startX + i * (cardW + gap);
                hotspots.add(new Hotspot("order_card_" + i, cx, 152, cardW, 355, () -> {
                    PlayerSlot p = state.slots.get(idx);
                    if (!state.turnOrderReady && !p.orderRolled && p.orderRollingTicks == 0) {
                        p.orderRollingTicks = 34;
                    }
                }, (g, h) -> drawOrderPlayerCard(g, h, idx)));
            }

            if (!state.turnOrderReady) {
                hotspots.add(new Hotspot("roll_all_order", 380, 566, 520, 76, this::triggerTurnOrderRollAll,
                        (g, h) -> drawButton3D(g, h, "🎲  TUNG XÚC XẮC & TỰ ĐỘNG BẮT ĐẦU", new Color(245, 165, 20), true)));
            } else {
                hotspots.add(new Hotspot("enter_board_now", 430, 588, 420, 56, this::enterBoardWithRealGame,
                        (g, h) -> drawButton3D(g, h, "▶  VÀO BÀN NGAY", new Color(45, 185, 75), true)));
            }
        }

        private Rectangle2D.Double getTopPillBounds(int idx) {
            int n = state.playerCount;
            int pillW = (n <= 4) ? 216 : (n == 5 ? 182 : 154);
            int gap = (n <= 4) ? 18 : (n == 5 ? 12 : 8);
            int totalW = n * pillW + (n - 1) * gap;
            int startX = (LOGICAL_W - totalW) / 2;
            return new Rectangle2D.Double(startX + idx * (pillW + gap), 10, pillW, 62);
        }

        private Player getSelectedTradePartner() {
            if (state.tradePartnerSlotIdx < 0 || state.tradePartnerSlotIdx >= state.slots.size()
                    || state.tradePartnerSlotIdx == state.currentTurnIndex) {
                return null;
            }
            Player p = state.slots.get(state.tradePartnerSlotIdx).domainPlayer;
            return (p != null && !p.isBankrupt()) ? p : null;
        }

        private TradeOffer buildCurrentTradeOffer() {
            Player sender = state.activePlayer();
            Player receiver = getSelectedTradePartner();
            return new TradeOffer(
                    sender,
                    receiver,
                    state.tradeOfferedCash,
                    new ArrayList<>(state.tradeOfferedAssets),
                    state.tradeOfferedTickets,
                    state.tradeRequestedCash,
                    new ArrayList<>(state.tradeRequestedAssets),
                    state.tradeRequestedTickets
            );
        }

        private List<AssetSquare> getFilteredDeedsForView() {
            if (state.viewFilterPlayerIdx >= 0 && state.viewFilterPlayerIdx < state.playerCount) {
                Player target = state.slots.get(state.viewFilterPlayerIdx).domainPlayer;
                return target != null ? new ArrayList<>(target.getOwnedAssets()) : new ArrayList<>();
            }
            List<AssetSquare> owned = new ArrayList<>();
            List<AssetSquare> unowned = new ArrayList<>();
            for (int pos = 0; pos < 40; pos++) {
                Square sq = state.board.getSquare(pos);
                if (sq instanceof AssetSquare asset) {
                    if (asset.getOwner() != null) owned.add(asset);
                    else unowned.add(asset);
                }
            }
            owned.addAll(unowned);
            return owned;
        }

        private void buildBoardPlayHotspots() {
            boolean onMainBoard = (state.subState == BoardSubState.WAIT_ROLL
                    || state.subState == BoardSubState.WAIT_END_TURN);

            if (onMainBoard) {
                Player activeP = state.activePlayer();

                // Nút góc trên trái & phải
                hotspots.add(new Hotspot("bp_reset", 14, 16, 118, 38, () -> {
                    state.phase = Phase.SELECT_PLAYERS;
                    rebuildHotspots();
                }, (g, h) -> drawButton3D(g, h, "↩ Đổi người", new Color(55, 70, 95), true)));

                hotspots.add(new Hotspot("bp_color", 1134, 16, 132, 38, () -> {
                    PlayerSlot activeSlot = state.activeSlot();
                    activeSlot.tokenIdx = (activeSlot.tokenIdx + 1) % DemoState.TOKEN_FILES.length;
                }, (g, h) -> drawButton3D(g, h, "● Màu quân cờ", new Color(50, 62, 82), true)));

                // Nhấn vào thẻ người chơi ở thanh trên để xem tài sản người đó
                for (int i = 0; i < state.playerCount; i++) {
                    final int idx = i;
                    Rectangle2D.Double r = getTopPillBounds(i);
                    hotspots.add(new Hotspot("top_pill_" + i, r.x, r.y, r.width, r.height, () -> {
                        state.returnSubState = state.subState;
                        state.viewFilterPlayerIdx = idx;
                        state.viewPage = 0;
                        state.subState = BoardSubState.MODAL_VIEW_ALL_ASSETS;
                        rebuildHotspots();
                    }, null));
                }

                // Nút đổ xúc xắc ngay trên mặt bàn cờ
                if (state.subState == BoardSubState.WAIT_ROLL) {
                    if (activeP.isInJail()) {
                        JailSquare jailSq = (JailSquare) state.board.getSquare(JailSquare.JAIL_POSITION);
                        boolean canBail = activeP.getBalance() >= JailSquare.BAIL_AMOUNT;
                        boolean hasTicket = activeP.getOutOfJailTicket() > 0;

                        hotspots.add(new Hotspot("jail_pay_bail", BOARD_X + 96, BOARD_Y + 208, 332, 44, () -> {
                            if (jailSq.payBail(activeP)) {
                                state.allowExtraTurnOnDouble = true;
                                state.addLog("💸 " + activeP.getName() + " nộp $" + JailSquare.BAIL_AMOUNT + " ra tù trước khi tung.");
                                state.showBoardNotice("💸 " + activeP.getName() + " nộp $" + JailSquare.BAIL_AMOUNT + " ra tù & tung xúc xắc!");
                                beginBoardRoll();
                            } else {
                                state.showBoardNotice("❌ Không đủ $" + JailSquare.BAIL_AMOUNT + "! Hãy bán nhà/thế chấp hoặc thử Cách 3.");
                            }
                        }, (g, h) -> drawButton3D(g, h,
                                "💸 Cách 1: Nộp phạt $" + JailSquare.BAIL_AMOUNT + " & Tung",
                                canBail ? new Color(46, 155, 88) : new Color(85, 92, 105), canBail)));

                        hotspots.add(new Hotspot("jail_use_card", BOARD_X + 96, BOARD_Y + 260, 332, 44, () -> {
                            if (activeP.getOutOfJailTicket() > 0 && jailSq.useTicketToFree(activeP)) {
                                returnGetOutOfJailCardToDeck();
                                state.allowExtraTurnOnDouble = true;
                                state.addLog("★ " + activeP.getName() + " dùng Thẻ Ra Tù miễn phí trước khi tung.");
                                state.showBoardNotice("★ " + activeP.getName() + " dùng Thẻ Ra Tù & tung xúc xắc!");
                                beginBoardRoll();
                            } else {
                                state.showBoardNotice("❌ Chưa có Thẻ Ra Tù! Có thể mua từ người khác qua Giao Dịch.");
                            }
                        }, (g, h) -> drawButton3D(g, h,
                                "★ Cách 2: Dùng thẻ Ra tù (" + activeP.getOutOfJailTicket() + ") & Tung",
                                hasTicket ? new Color(45, 140, 195) : new Color(85, 92, 105), hasTicket)));

                        hotspots.add(new Hotspot("jail_roll_double", BOARD_X + 96, BOARD_Y + 312, 332, 46, this::beginBoardRoll,
                                (g, h) -> drawButton3D(g, h,
                                        "🎲 Cách 3: Tung xúc xắc thử vận may (Đôi)",
                                        new Color(240, 158, 22), true)));
                    } else {
                        String rollLabel = (state.rolledDouble && state.allowExtraTurnOnDouble)
                                ? "⚡ ĐỔ TIẾP (LƯỢT ĐÔI)"
                                : "🎲 ĐỔ XÚC XẮC";
                        hotspots.add(new Hotspot("roll_center_dice", BOARD_X + 180, BOARD_Y + 205, 164, 84, this::beginBoardRoll, null));
                        hotspots.add(new Hotspot("roll_board_center", BOARD_X + 132, BOARD_Y + 296, 260, 54, this::beginBoardRoll,
                                (g, h) -> drawButton3D(g, h, rollLabel, new Color(245, 165, 20), true)));
                    }
                }

                // 4 nút điều khiển phía dưới của người chơi đang đến lượt
                hotspots.add(new Hotspot("btn_dock_manage", 335, 620, 136, 86, () -> {
                    state.returnSubState = state.subState;
                    state.manageSelectedIdx = 0;
                    state.managePage = 0;
                    state.manageFeedback = "";
                    state.subState = BoardSubState.MODAL_MANAGE_MY_ASSETS;
                    rebuildHotspots();
                }, (g, h) -> applyTransform(g, h, () -> drawDockButtonVisual(
                        g, (int) h.bounds.getX(), (int) h.bounds.getY(), (int) h.bounds.getWidth(), (int) h.bounds.getHeight(),
                        1, "QUẢN LÝ TS", "CÁ NHÂN", new Color(46, 118, 128), true))));

                hotspots.add(new Hotspot("btn_dock_view_all", 493, 620, 136, 86, () -> {
                    state.returnSubState = state.subState;
                    state.viewFilterPlayerIdx = -1;
                    state.viewPage = 0;
                    state.subState = BoardSubState.MODAL_VIEW_ALL_ASSETS;
                    rebuildHotspots();
                }, (g, h) -> applyTransform(g, h, () -> drawDockButtonVisual(
                        g, (int) h.bounds.getX(), (int) h.bounds.getY(), (int) h.bounds.getWidth(), (int) h.bounds.getHeight(),
                        2, "XEM TÀI SẢN", "TẤT CẢ", new Color(215, 148, 35), true))));

                hotspots.add(new Hotspot("btn_dock_trade", 651, 620, 136, 86, () -> {
                    state.returnSubState = state.subState;
                    state.resetTradeDraft();
                    state.subState = BoardSubState.MODAL_TRADE;
                    rebuildHotspots();
                }, (g, h) -> applyTransform(g, h, () -> drawDockButtonVisual(
                        g, (int) h.bounds.getX(), (int) h.bounds.getY(), (int) h.bounds.getWidth(), (int) h.bounds.getHeight(),
                        3, "GIAO DỊCH", "TRADING", new Color(220, 125, 35), state.activeNonBankruptCount() > 1))));

                boolean canEndTurn = (state.subState == BoardSubState.WAIT_END_TURN && state.hasCompletedRollThisTurn);
                hotspots.add(new Hotspot("btn_dock_end_turn", 809, 620, 136, 86, () -> {
                    if (!canEndTurn) {
                        state.showBoardNotice("⚠️ Bạn phải tung xúc xắc xong mới được kết thúc lượt!");
                        return;
                    }
                    endCurrentTurnAndAdvance();
                }, (g, h) -> applyTransform(g, h, () -> drawDockButtonVisual(
                        g, (int) h.bounds.getX(), (int) h.bounds.getY(), (int) h.bounds.getWidth(), (int) h.bounds.getHeight(),
                        4, "KẾT THÚC", "END TURN",
                        canEndTurn ? new Color(42, 135, 235) : new Color(52, 72, 102), canEndTurn))));
            } else if (state.subState == BoardSubState.SCORE_SPLASH) {
                hotspots.add(new Hotspot("skip_splash", BOARD_X, BOARD_Y, BOARD_SIZE, BOARD_SIZE, this::afterScoreSplash, null));
            } else if (state.subState == BoardSubState.MODAL_BUY_PROPERTY) {
                buildBuyPropertyHotspots();
            } else if (state.subState == BoardSubState.MODAL_MANAGE_MY_ASSETS) {
                buildManageAssetsHotspots();
            } else if (state.subState == BoardSubState.MODAL_VIEW_ALL_ASSETS) {
                buildViewAllAssetsHotspots();
            } else if (state.subState == BoardSubState.MODAL_TRADE) {
                buildTradeHotspots();
            } else if (state.subState == BoardSubState.MODAL_EVENT) {
                String okLabel = state.autoEndTurnAfterModal ? "KẾT THÚC LƯỢT ▶" : "TIẾP TỤC ▶";
                Color okCol = state.autoEndTurnAfterModal ? new Color(220, 95, 45) : new Color(45, 165, 225);
                hotspots.add(new Hotspot("modal_ok_event", 500, 520, 280, 52, this::finishModalAndReturnToBoard,
                        (g, h) -> drawButton3D(g, h, okLabel, okCol, true)));
            } else if (state.subState == BoardSubState.MODAL_GAME_OVER) {
                hotspots.add(new Hotspot("modal_restart", 490, 470, 300, 62, () -> {
                    state.phase = Phase.SELECT_PLAYERS;
                    rebuildHotspots();
                }, (g, h) -> drawButton3D(g, h, "🔄 CHƠI VÁN MỚI", new Color(245, 165, 20), true)));
            }
        }

        private void buildBuyPropertyHotspots() {
            Player activeP = state.activePlayer();
            Square sq = state.board.getSquare(activeP.getPosition());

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
                        rebuildHotspots();
                    }, (g, h) -> drawBuildingLevelCard(g, h, prop, level, allowedLevel)));
                }
            }

            boolean isOwnedUpgrade = (sq instanceof PropertySquare prop && prop.getOwner() == activeP);
            int cost = (sq instanceof PropertySquare prop)
                    ? (isOwnedUpgrade ? prop.getHouseCost() : prop.getPrice())
                    : ((AssetSquare) sq).getPrice();
            boolean canConfirm = (sq instanceof PropertySquare prop)
                    ? (isOwnedUpgrade ? prop.canUpgrade(activeP) : prop.canBuy(activeP))
                    : ((AssetSquare) sq).canBuy(activeP);

            String buyLabel;
            if (sq instanceof PropertySquare prop) {
                if (isOwnedUpgrade) {
                    String targetName = (state.selectedBuildLevel == 5) ? "KHÁCH SẠN" : ("NHÀ CẤP " + state.selectedBuildLevel);
                    buyLabel = "✓ NÂNG LÊN " + targetName + " ($" + cost + ")";
                } else {
                    buyLabel = "✓ MUA ĐẤT NỀN (0 NHÀ) ($" + cost + ")";
                }
            } else {
                buyLabel = "✓ MUA " + sq.getName().toUpperCase() + " ($" + cost + ")";
            }

            hotspots.add(new Hotspot("modal_confirm_buy", 472, 536, 366, 56, () -> {
                if (sq instanceof PropertySquare prop) {
                    if (prop.getOwner() == null) {
                        if (!prop.buyAsset(activeP)) {
                            state.showBoardNotice("❌ Không đủ $" + prop.getPrice() + " để mua " + prop.getName() + "!");
                            return;
                        }
                        state.addLog("🏠 " + activeP.getName() + " mua đất nền " + prop.getName() + " ($" + prop.getPrice() + ")");
                        state.showBoardNotice("🏠 " + activeP.getName() + " sở hữu " + prop.getName() + " (Đất trống 0 nhà)");
                    } else if (prop.getOwner() == activeP) {
                        if (!prop.upgrade(activeP)) {
                            String reason = DemoState.getUpgradeBlockReason(activeP, prop);
                            state.showBoardNotice("⚠️ " + (reason != null ? reason : "Chưa đủ điều kiện nâng cấp!"));
                            return;
                        }
                        state.addLog("🏗️ " + activeP.getName() + " nâng " + prop.getName() + " -> " + DemoState.formatPropertyLevelShort(prop));
                        state.showBoardNotice("🏗️ " + activeP.getName() + " nâng " + prop.getName()
                                + " (" + DemoState.formatPropertyLevelShort(prop) + ")");
                    }
                } else if (sq instanceof AssetSquare asset) {
                    if (!asset.buyAsset(activeP)) {
                        state.showBoardNotice("❌ Không đủ $" + asset.getPrice() + " để mua " + asset.getName() + "!");
                        return;
                    }
                    state.addLog("🏢 " + activeP.getName() + " đã mua " + asset.getName() + " ($" + cost + ")");
                    state.showBoardNotice("🏢 " + activeP.getName() + " đã mua " + asset.getName() + " (-$" + cost + ")");
                }
                finishModalAndReturnToBoard();
            }, (g, h) -> drawButton3D(g, h, buyLabel,
                    canConfirm ? new Color(45, 185, 75) : new Color(105, 110, 120), canConfirm)));

            hotspots.add(new Hotspot("modal_skip_buy", 854, 536, 166, 56, this::finishModalAndReturnToBoard,
                    (g, h) -> drawButton3D(g, h, "⏭ BỎ QUA", new Color(95, 108, 128), true)));
        }

        private void buildManageAssetsHotspots() {
            int mx = 150, my = 86, mw = 980, mh = 524;
            Player activeP = state.activePlayer();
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
                        rebuildHotspots();
                    }, null));
                }

                if (totalPages > 1) {
                    hotspots.add(new Hotspot("manage_prev", mx + 24, my + 452, 110, 38, () -> {
                        if (state.managePage > 0) {
                            state.managePage--;
                            state.manageSelectedIdx = state.managePage * pageSize;
                            rebuildHotspots();
                        }
                    }, (g, h) -> drawButton3D(g, h, "◀ Trước", new Color(55, 75, 105), state.managePage > 0)));

                    hotspots.add(new Hotspot("manage_next", mx + 358, my + 452, 110, 38, () -> {
                        if (state.managePage < totalPages - 1) {
                            state.managePage++;
                            state.manageSelectedIdx = state.managePage * pageSize;
                            rebuildHotspots();
                        }
                    }, (g, h) -> drawButton3D(g, h, "Sau ▶", new Color(55, 75, 105), state.managePage < totalPages - 1)));
                }

                AssetSquare sel = owned.get(state.manageSelectedIdx);
                if (sel instanceof PropertySquare prop) {
                    boolean canUp = prop.canUpgrade(activeP);

                    hotspots.add(new Hotspot("manage_upgrade", mx + 498, my + 340, 212, 46, () -> {
                        if (prop.upgrade(activeP)) {
                            state.manageFeedback = "✅ Nâng \"" + prop.getName() + "\" lên "
                                    + DemoState.formatPropertyLevelFull(prop) + " (-$" + prop.getHouseCost() + ")";
                            state.addLog("🏗️ " + activeP.getName() + " nâng " + prop.getName() + " -> " + DemoState.formatPropertyLevelShort(prop));
                        } else {
                            String reason = DemoState.getUpgradeBlockReason(activeP, prop);
                            state.manageFeedback = "❌ " + (reason != null ? reason : "Chưa đủ điều kiện nâng cấp!");
                        }
                        rebuildHotspots();
                    }, (g, h) -> drawButton3D(g, h, "▲ Nâng cấp (-$" + prop.getHouseCost() + ")",
                            canUp ? new Color(45, 165, 85) : new Color(90, 98, 112), canUp)));

                    boolean canDown = DemoState.canDowngradeProperty(activeP, prop);
                    int refund = prop.getHouseCost() / 2;
                    hotspots.add(new Hotspot("manage_downgrade", mx + 724, my + 340, 212, 46, () -> {
                        if (DemoState.canDowngradeProperty(activeP, prop)) {
                            prop.setHouseLevel(prop.getHouseLevel() - 1);
                            activeP.addMoney(refund);
                            state.manageFeedback = "▼ Bán bớt nhà tại \"" + prop.getName() + "\" -> "
                                    + DemoState.formatPropertyLevelShort(prop) + " (+$" + refund + ")";
                        } else {
                            String reason = DemoState.getDowngradeBlockReason(activeP, prop);
                            state.manageFeedback = "❌ " + (reason != null ? reason : "Không thể bán nhà lúc này!");
                        }
                        rebuildHotspots();
                    }, (g, h) -> drawButton3D(g, h, "▼ Bán nhà (+$" + refund + ")",
                            canDown ? new Color(210, 130, 35) : new Color(90, 98, 112), canDown)));
                }

                boolean isMortgaged = sel.isMortgaged();
                boolean canMortAction = isMortgaged ? sel.canUnmortgage(activeP) : sel.canMortgage(activeP);
                String mortLabel = isMortgaged
                        ? ("✓ Chuộc lại (-$" + sel.getUnmortgageCost() + ")")
                        : ("◆ Thế chấp (+$" + sel.getMortgageValue() + ")");

                hotspots.add(new Hotspot("manage_mortgage", mx + 498, my + 398, 438, 46, () -> {
                    if (sel.isMortgaged()) {
                        if (sel.unmortgage(activeP)) {
                            state.manageFeedback = "✅ Đã chuộc lại \"" + sel.getName() + "\" (-$" + sel.getUnmortgageCost() + ")";
                        } else {
                            state.manageFeedback = "❌ Cần $" + sel.getUnmortgageCost() + " để chuộc lại!";
                        }
                    } else {
                        if (sel.mortgage(activeP)) {
                            state.manageFeedback = "◆ Đã thế chấp \"" + sel.getName() + "\" (+$" + sel.getMortgageValue() + ")";
                        } else {
                            state.manageFeedback = "❌ Không thể thế chấp (nhóm màu đang có nhà)!";
                        }
                    }
                    rebuildHotspots();
                }, (g, h) -> drawButton3D(g, h, mortLabel,
                        canMortAction ? new Color(55, 115, 175) : new Color(95, 100, 112), canMortAction)));
            }

            hotspots.add(new Hotspot("manage_close", mx + mw - 184, my + mh - 56, 160, 42, () -> {
                state.subState = state.returnSubState;
                rebuildHotspots();
            }, (g, h) -> drawButton3D(g, h, "✕ ĐÓNG", new Color(165, 65, 65), true)));
        }

        private void buildViewAllAssetsHotspots() {
            int mx = 110, my = 78, mw = 1060, mh = 536;

            // Tab "Tất cả" + từng người chơi
            hotspots.add(new Hotspot("view_tab_all", mx + 22, my + 68, 112, 34, () -> {
                state.viewFilterPlayerIdx = -1;
                state.viewPage = 0;
                rebuildHotspots();
            }, (g, h) -> drawButton3D(g, h, "Tất cả",
                    state.viewFilterPlayerIdx == -1 ? new Color(240, 165, 25) : new Color(48, 62, 84),
                    state.viewFilterPlayerIdx == -1)));

            int tabW = Math.min(150, (mw - 160) / state.playerCount - 8);
            for (int i = 0; i < state.playerCount; i++) {
                final int idx = i;
                PlayerSlot s = state.slots.get(i);
                int tx = mx + 144 + i * (tabW + 8);
                boolean active = (state.viewFilterPlayerIdx == i);
                hotspots.add(new Hotspot("view_tab_p" + i, tx, my + 68, tabW, 34, () -> {
                    state.viewFilterPlayerIdx = idx;
                    state.viewPage = 0;
                    rebuildHotspots();
                }, (g, h) -> drawButton3D(g, h, s.name + " (" + s.domainPlayer.getOwnedAssets().size() + ")",
                        active ? DemoState.TOKEN_COLORS[s.tokenIdx] : new Color(45, 58, 78), active)));
            }

            List<AssetSquare> deeds = getFilteredDeedsForView();
            int pageSize = 8;
            int totalPages = Math.max(1, (deeds.size() + pageSize - 1) / pageSize);
            if (state.viewPage >= totalPages) state.viewPage = totalPages - 1;
            if (state.viewPage < 0) state.viewPage = 0;

            if (totalPages > 1) {
                hotspots.add(new Hotspot("view_prev", mx + 22, my + mh - 54, 130, 40, () -> {
                    if (state.viewPage > 0) {
                        state.viewPage--;
                        rebuildHotspots();
                    }
                }, (g, h) -> drawButton3D(g, h, "◀ Trước", new Color(55, 75, 105), state.viewPage > 0)));

                hotspots.add(new Hotspot("view_next", mx + 280, my + mh - 54, 130, 40, () -> {
                    if (state.viewPage < totalPages - 1) {
                        state.viewPage++;
                        rebuildHotspots();
                    }
                }, (g, h) -> drawButton3D(g, h, "Sau ▶", new Color(55, 75, 105), state.viewPage < totalPages - 1)));
            }

            hotspots.add(new Hotspot("view_close", mx + mw - 184, my + mh - 54, 160, 40, () -> {
                state.subState = state.returnSubState;
                rebuildHotspots();
            }, (g, h) -> drawButton3D(g, h, "✕ ĐÓNG", new Color(165, 65, 65), true)));
        }

        private void buildTradeHotspots() {
            int mx = 90, my = 76, mw = 1100, mh = 544;
            Player sender = state.activePlayer();
            Player receiver = getSelectedTradePartner();

            // Dọn danh sách tài sản không còn hợp lệ
            state.tradeOfferedAssets.removeIf(a -> !TradeValidator.isAssetTradable(sender, a));
            if (receiver != null) {
                state.tradeRequestedAssets.removeIf(a -> !TradeValidator.isAssetTradable(receiver, a));
            } else {
                state.tradeRequestedAssets.clear();
                state.tradeAwaitingConfirm = false;
            }

            TradeOffer currentOffer = buildCurrentTradeOffer();
            TradeValidationResult valRes = (receiver != null)
                    ? TradeValidator.validate(currentOffer)
                    : TradeValidationResult.fail("Chưa có đối tác hợp lệ để giao dịch.");

            if (state.tradeAwaitingConfirm) {
                if (!valRes.isValid() || receiver == null) {
                    state.tradeAwaitingConfirm = false;
                    state.tradeFeedback = "❌ " + valRes.getErrorMessage();
                } else {
                    // BƯỚC 2: ĐỐI TÁC XEM TÓM TẮT & CHỌN ACCEPT / DECLINE
                    hotspots.add(new Hotspot("trade_back_edit", mx + 22, my + mh - 56, 220, 42, () -> {
                        state.tradeAwaitingConfirm = false;
                        state.tradeFeedback = "";
                        rebuildHotspots();
                    }, (g, h) -> drawButton3D(g, h, "◀ SỬA LẠI ĐỀ NGHỊ", new Color(65, 90, 130), true)));

                    hotspots.add(new Hotspot("trade_partner_accept", mx + 260, my + mh - 56, 330, 42, () -> {
                        TradeOffer finalOffer = buildCurrentTradeOffer();
                        TradeValidationResult finalCheck = TradeValidator.validate(finalOffer);
                        if (!finalCheck.isValid()) {
                            state.tradeAwaitingConfirm = false;
                            state.tradeFeedback = "❌ " + finalCheck.getErrorMessage();
                            rebuildHotspots();
                            return;
                        }
                        if (TradeExecutor.executeTrade(finalOffer)) {
                            String msg = "🎉 Giao dịch thành công: " + sender.getName() + " ⇄ " + receiver.getName() + "!";
                            state.addLog(msg);
                            state.showBoardNotice(msg);
                            state.tradeAwaitingConfirm = false;
                            state.subState = state.returnSubState;
                            rebuildHotspots();
                        } else {
                            state.tradeAwaitingConfirm = false;
                            state.tradeFeedback = "❌ Giao dịch thất bại trong quá trình thực thi!";
                            rebuildHotspots();
                        }
                    }, (g, h) -> drawButton3D(g, h, "✓ ĐỒNG Ý GIAO DỊCH (ACCEPT)", new Color(42, 175, 85), true)));

                    hotspots.add(new Hotspot("trade_partner_decline", mx + 608, my + mh - 56, 280, 42, () -> {
                        String msg = "👋 " + receiver.getName() + " đã từ chối lời đề nghị giao dịch của " + sender.getName() + ".";
                        state.addLog(msg);
                        state.showBoardNotice(msg);
                        state.tradeAwaitingConfirm = false;
                        state.subState = state.returnSubState;
                        rebuildHotspots();
                    }, (g, h) -> drawButton3D(g, h, "✕ TỪ CHỐI (DECLINE)", new Color(210, 75, 55), true)));

                    hotspots.add(new Hotspot("trade_close", mx + mw - 182, my + mh - 56, 160, 42, () -> {
                        state.tradeAwaitingConfirm = false;
                        state.subState = state.returnSubState;
                        rebuildHotspots();
                    }, (g, h) -> drawButton3D(g, h, "✕ ĐÓNG", new Color(145, 60, 60), true)));
                    return;
                }
            }

            // BƯỚC 1: SOẠN THẢO LỜI ĐỀ NGHỊ GIAO DỊCH
            // Tab chọn đối tác
            int px = mx + 440;
            for (int i = 0; i < state.playerCount; i++) {
                if (i == state.currentTurnIndex) continue;
                Player p = state.slots.get(i).domainPlayer;
                if (p == null || p.isBankrupt()) continue;
                final int slotIdx = i;
                boolean selected = (state.tradePartnerSlotIdx == i);
                hotspots.add(new Hotspot("trade_partner_" + i, px, my + 16, 122, 36, () -> {
                    state.tradePartnerSlotIdx = slotIdx;
                    state.tradeRequestedCash = 0;
                    state.tradeRequestedTickets = 0;
                    state.tradeRequestedAssets.clear();
                    state.tradePageRight = 0;
                    state.tradeAwaitingConfirm = false;
                    state.tradeFeedback = "";
                    rebuildHotspots();
                }, (g, h) -> drawButton3D(g, h, p.getName(),
                        selected ? DemoState.TOKEN_COLORS[state.slots.get(slotIdx).tokenIdx] : new Color(48, 60, 82), selected)));
                px += 130;
            }

            // Nút điều chỉnh Tiền & Vé cho 2 bên (trái: Sender, phải: Receiver)
            buildTradeSideHotspots(mx + 22, my + 74, true, sender);
            if (receiver != null) {
                buildTradeSideHotspots(mx + 562, my + 74, false, receiver);
            }

            hotspots.add(new Hotspot("trade_reset", mx + 22, my + mh - 56, 150, 42, () -> {
                state.resetTradeDraft();
                rebuildHotspots();
            }, (g, h) -> drawButton3D(g, h, "↺ Làm mới", new Color(75, 90, 115), true)));

            String partnerUpper = (receiver != null) ? receiver.getName().toUpperCase() : "ĐỐI TÁC";
            hotspots.add(new Hotspot("trade_send_offer", mx + 310, my + mh - 56, 480, 42, () -> {
                TradeOffer offer = buildCurrentTradeOffer();
                TradeValidationResult res = TradeValidator.validate(offer);
                if (!res.isValid()) {
                    state.tradeFeedback = "❌ " + res.getErrorMessage();
                    rebuildHotspots();
                    return;
                }
                state.tradeFeedback = "";
                state.tradeAwaitingConfirm = true;
                rebuildHotspots();
            }, (g, h) -> drawButton3D(g, h, "📩 GỬI ĐỀ NGHỊ CHO " + partnerUpper,
                    valRes.isValid() ? new Color(45, 165, 225) : new Color(95, 102, 115), valRes.isValid())));

            hotspots.add(new Hotspot("trade_close", mx + mw - 182, my + mh - 56, 160, 42, () -> {
                state.tradeAwaitingConfirm = false;
                state.subState = state.returnSubState;
                rebuildHotspots();
            }, (g, h) -> drawButton3D(g, h, "✕ ĐÓNG", new Color(165, 65, 65), true)));
        }

        private void buildTradeSideHotspots(int sx, int sy, boolean isSender, Player sidePlayer) {
            String tag = isSender ? "s_" : "r_";
            int maxCash = sidePlayer.getBalance();
            int maxTickets = sidePlayer.getOutOfJailTicket();

            int[] cashDeltas = {-50, 50, 200};
            String[] cashLabels = {"-$50", "+$50", "+$200"};
            int[] cashXs = {sx + 212, sx + 274, sx + 336};
            int[] cashWs = {56, 56, 64};
            for (int i = 0; i < cashDeltas.length; i++) {
                final int d = cashDeltas[i];
                final String lbl = cashLabels[i];
                hotspots.add(new Hotspot("trade_" + tag + "c_" + i, cashXs[i], sy + 48, cashWs[i], 30, () -> {
                    if (isSender) {
                        state.tradeOfferedCash = Math.max(0, Math.min(maxCash, state.tradeOfferedCash + d));
                    } else {
                        state.tradeRequestedCash = Math.max(0, Math.min(maxCash, state.tradeRequestedCash + d));
                    }
                    state.tradeFeedback = "";
                    rebuildHotspots();
                }, (g, h) -> drawButton3D(g, h, lbl, new Color(55, 105, 145), true)));
            }

            hotspots.add(new Hotspot("trade_" + tag + "c_input", sx + 406, sy + 48, 94, 30, () -> {
                int curCash = isSender ? state.tradeOfferedCash : state.tradeRequestedCash;
                String input = JOptionPane.showInputDialog(ownerFrame,
                        "Nhập số tiền mặt của " + sidePlayer.getName() + " (Tối đa $" + maxCash + "):",
                        String.valueOf(curCash));
                if (input != null) {
                    try {
                        int val = Integer.parseInt(input.trim());
                        if (val < 0 || val > maxCash) {
                            state.tradeFeedback = "❌ Số tiền phải nằm trong khoảng $0 – $" + maxCash + "!";
                        } else {
                            if (isSender) state.tradeOfferedCash = val;
                            else state.tradeRequestedCash = val;
                            state.tradeFeedback = "";
                        }
                    } catch (NumberFormatException ex) {
                        state.tradeFeedback = "❌ Vui lòng nhập số nguyên hợp lệ!";
                    }
                    rebuildHotspots();
                }
            }, (g, h) -> drawButton3D(g, h, "✎ Nhập $", new Color(75, 118, 165), true)));

            hotspots.add(new Hotspot("trade_" + tag + "t_minus", sx + 212, sy + 86, 48, 28, () -> {
                if (isSender) state.tradeOfferedTickets = Math.max(0, state.tradeOfferedTickets - 1);
                else state.tradeRequestedTickets = Math.max(0, state.tradeRequestedTickets - 1);
                state.tradeFeedback = "";
                rebuildHotspots();
            }, (g, h) -> drawButton3D(g, h, "-1", new Color(75, 85, 105), true)));

            hotspots.add(new Hotspot("trade_" + tag + "t_plus", sx + 266, sy + 86, 48, 28, () -> {
                if (isSender) state.tradeOfferedTickets = Math.min(maxTickets, state.tradeOfferedTickets + 1);
                else state.tradeRequestedTickets = Math.min(maxTickets, state.tradeRequestedTickets + 1);
                state.tradeFeedback = "";
                rebuildHotspots();
            }, (g, h) -> drawButton3D(g, h, "+1", new Color(55, 135, 95), maxTickets > 0)));

            List<AssetSquare> assetsList = sidePlayer.getOwnedAssets();
            int pageSize = 6;
            int totalPages = Math.max(1, (assetsList.size() + pageSize - 1) / pageSize);
            int curPage = isSender ? state.tradePageLeft : state.tradePageRight;
            if (curPage >= totalPages) curPage = totalPages - 1;
            if (curPage < 0) curPage = 0;
            if (isSender) state.tradePageLeft = curPage;
            else state.tradePageRight = curPage;

            int start = curPage * pageSize;
            int end = Math.min(assetsList.size(), start + pageSize);
            for (int i = start; i < end; i++) {
                final AssetSquare asset = assetsList.get(i);
                int idxOnPage = i - start;
                int col = idxOnPage % 2;
                int row = idxOnPage / 2;
                int ax = sx + 14 + col * 246;
                int ay = sy + 146 + row * 54;
                hotspots.add(new Hotspot("trade_" + tag + "a_" + i, ax, ay, 238, 46, () -> {
                    if (!TradeValidator.isAssetTradable(sidePlayer, asset)) {
                        state.tradeFeedback = "❌ \"" + asset.getName() + "\" thuộc nhóm màu đang có nhà nên chưa thể giao dịch.";
                        rebuildHotspots();
                        return;
                    }
                    Set<AssetSquare> set = isSender ? state.tradeOfferedAssets : state.tradeRequestedAssets;
                    if (set.contains(asset)) set.remove(asset);
                    else set.add(asset);
                    state.tradeFeedback = "";
                    rebuildHotspots();
                }, null));
            }

            if (totalPages > 1) {
                hotspots.add(new Hotspot("trade_" + tag + "prev", sx + 14, sy + 312, 96, 26, () -> {
                    if (isSender && state.tradePageLeft > 0) state.tradePageLeft--;
                    else if (!isSender && state.tradePageRight > 0) state.tradePageRight--;
                    rebuildHotspots();
                }, (g, h) -> drawButton3D(g, h, "◀ Trước", new Color(60, 76, 100), true)));

                hotspots.add(new Hotspot("trade_" + tag + "next", sx + 402, sy + 312, 96, 26, () -> {
                    if (isSender && state.tradePageLeft < totalPages - 1) state.tradePageLeft++;
                    else if (!isSender && state.tradePageRight < totalPages - 1) state.tradePageRight++;
                    rebuildHotspots();
                }, (g, h) -> drawButton3D(g, h, "Sau ▶", new Color(60, 76, 100), true)));
            }
        }

        // =====================================================================
        // MASTER PAINT
        // =====================================================================
        @Override
        protected void paintComponent(Graphics g) {
            super.paintComponent(g);
            Graphics2D g2 = (Graphics2D) g.create();
            renderScene(g2, getWidth(), getHeight());
            g2.dispose();
        }

        private void drawSharpImage(Graphics2D g, BufferedImage img, int x, int y, int w, int h) {
            if (img == null || w <= 0 || h <= 0) return;
            AffineTransform tx = g.getTransform();
            double sx = Math.hypot(tx.getScaleX(), tx.getShearY());
            double sy = Math.hypot(tx.getShearX(), tx.getScaleY());
            int pxW = Math.max(1, (int) Math.round(w * sx));
            int pxH = Math.max(1, (int) Math.round(h * sy));
            BufferedImage sharp = assets.getScaled(img, pxW, pxH);
            g.drawImage(sharp, x, y, w, h, null);
        }

        void renderScene(Graphics2D g2, int targetW, int targetH) {
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            g2.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
            g2.setRenderingHint(RenderingHints.KEY_FRACTIONALMETRICS, RenderingHints.VALUE_FRACTIONALMETRICS_ON);
            g2.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_BICUBIC);
            g2.setRenderingHint(RenderingHints.KEY_RENDERING, RenderingHints.VALUE_RENDER_QUALITY);
            g2.setRenderingHint(RenderingHints.KEY_STROKE_CONTROL, RenderingHints.VALUE_STROKE_PURE);
            g2.setRenderingHint(RenderingHints.KEY_ALPHA_INTERPOLATION, RenderingHints.VALUE_ALPHA_INTERPOLATION_QUALITY);

            g2.scale((double) targetW / LOGICAL_W, (double) targetH / LOGICAL_H);

            switch (state.phase) {
                case SELECT_PLAYERS -> paintSelectPlayersScene(g2);
                case ROLL_TURN_ORDER -> paintRollTurnOrderScene(g2);
                case BOARD_PLAY -> paintBoardPlayScene(g2);
            }
        }

        private void paintBackdrop(Graphics2D g) {
            g.setPaint(new GradientPaint(0, 0, new Color(16, 30, 48), 0, LOGICAL_H, new Color(10, 18, 30)));
            g.fillRect(0, 0, LOGICAL_W, LOGICAL_H);
            BufferedImage board = assets.get("board/assets/board.png");
            if (board != null) {
                Composite old = g.getComposite();
                g.setComposite(AlphaComposite.getInstance(AlphaComposite.SRC_OVER, 0.14f));
                drawSharpImage(g, board, (LOGICAL_W - 680) / 2, 20, 680, 680);
                g.setComposite(old);
            }
        }

        // ---------------------------------------------------------------------
        // PHASE 1 RENDER: SELECT PLAYERS
        // ---------------------------------------------------------------------
        private void paintSelectPlayersScene(Graphics2D g) {
            paintBackdrop(g);
            drawCenteredOutlinedText(g, "CỜ TỶ PHÚ VIỆT NAM — CHỌN SỐ NGƯỜI CHƠI",
                    0, 26, LOGICAL_W, 44, fBig, new Color(255, 222, 85), Color.BLACK);
            drawCenteredOutlinedText(g, "Chạm vào thẻ để đổi tên người chơi • Đổi màu quân cờ tùy thích",
                    0, 74, LOGICAL_W, 28, fMed, new Color(185, 225, 250), Color.BLACK);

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
                PlayerSlot p = state.slots.get(idx);
                Color col = DemoState.TOKEN_COLORS[p.tokenIdx];

                drawRoundedGlassPanel(g, x, y, w, fullH, 16, new Color(26, 36, 54, 235), col);

                g.setColor(col);
                g.fillRoundRect(x + 12, y + 12, 44, 34, 8, 8);
                drawCenteredOutlinedText(g, "P" + p.setupId, x + 12, y + 12, 44, 34, fMed, Color.WHITE, Color.BLACK);
                drawCenteredOutlinedText(g, p.name + " ✎", x + 60, y + 12, w - 72, 34, fTitle, Color.WHITE, Color.BLACK);

                BufferedImage tok = assets.get(DemoState.TOKEN_FILES[p.tokenIdx]);
                if (tok != null) {
                    int ts = Math.min(126, w - 34);
                    drawSharpImage(g, tok, x + (w - ts) / 2, y + 66, ts, ts);
                }

                drawCenteredOutlinedText(g, "Quân " + DemoState.TOKEN_NAMES[p.tokenIdx],
                        x, y + fullH - 86, w, 26, fSmall, new Color(210, 230, 250), Color.BLACK);
            });
        }

        // ---------------------------------------------------------------------
        // PHASE 2 RENDER: ROLL DICE FOR TURN ORDER + AUTO START COUNTDOWN
        // ---------------------------------------------------------------------
        private void paintRollTurnOrderScene(Graphics2D g) {
            paintBackdrop(g);
            drawCenteredOutlinedText(g, "TUNG XÚC XẮC PHÂN ĐỊNH NGƯỜI ĐI ĐẦU / ĐI SAU",
                    0, 24, LOGICAL_W, 42, fBig, new Color(255, 222, 85), Color.BLACK);

            String sub = state.turnOrderReady
                    ? "Đã phân lượt theo điểm xúc xắc! Tự động bắt đầu trò chơi..."
                    : "Bấm nút bên dưới để tung xúc xắc — sau khi tung hệ thống sẽ tự phân lượt và bắt đầu ngay!";
            drawCenteredOutlinedText(g, sub, 0, 72, LOGICAL_W, 30, fMed,
                    state.turnOrderReady ? new Color(115, 245, 165) : new Color(185, 225, 250), Color.BLACK);

            // Auto-start progress bar when turn order is ready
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
                        secsLeft, state.slots.get(0).name), bx, by, bw, bh, fSmall, Color.WHITE, Color.BLACK);
            }

            for (Hotspot h : hotspots) {
                if (h.renderer != null) h.renderer.draw(g, h);
            }
        }

        private void drawOrderPlayerCard(Graphics2D g, Hotspot h, int idx) {
            applyTransform(g, h, () -> {
                int x = (int) h.bounds.getX(), y = (int) h.bounds.getY();
                int w = (int) h.bounds.getWidth(), height = (int) h.bounds.getHeight();
                PlayerSlot p = state.slots.get(idx);
                Color col = DemoState.TOKEN_COLORS[p.tokenIdx];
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
                    String rankText = (idx == 0) ? "🥇 #1 ĐI ĐẦU" : ("#" + (idx + 1) + (idx == state.playerCount - 1 ? " (ĐI CUỐI)" : ""));
                    drawCenteredOutlinedText(g, rankText, x + 12, y + 10, w - 24, 36, fMed, Color.WHITE, Color.BLACK);
                } else {
                    g.setColor(col);
                    g.fillRoundRect(x + 12, y + 10, w - 24, 36, 10, 10);
                    drawCenteredOutlinedText(g, "Người chơi P" + p.setupId, x + 12, y + 10, w - 24, 36, fMed, Color.WHITE, Color.BLACK);
                }

                drawCenteredOutlinedText(g, p.name, x, y + 54, w, 30, fTitle, Color.WHITE, Color.BLACK);
                BufferedImage tok = assets.get(DemoState.TOKEN_FILES[p.tokenIdx]);
                if (tok != null) {
                    int ts = Math.min(104, w - 50);
                    drawSharpImage(g, tok, x + (w - ts) / 2, y + 92, ts, ts);
                }

                int dSize = Math.min(58, (w - 46) / 2);
                int dx1 = x + w / 2 - dSize - 6;
                int dx2 = x + w / 2 + 6;
                int dy = y + 216;
                BufferedImage d1 = assets.get("dice/assets/dice_" + p.orderDie1 + ".png");
                BufferedImage d2 = assets.get("dice/assets/dice_" + p.orderDie2 + ".png");
                if (p.orderRolled || p.orderRollingTicks > 0) {
                    if (d1 != null) drawSharpImage(g, d1, dx1, dy, dSize, dSize);
                    if (d2 != null) drawSharpImage(g, d2, dx2, dy, dSize, dSize);
                } else {
                    g.setColor(new Color(40, 52, 72));
                    g.fillRoundRect(dx1, dy, dSize, dSize, 10, 10);
                    g.fillRoundRect(dx2, dy, dSize, dSize, 10, 10);
                    drawCenteredOutlinedText(g, "?", dx1, dy, dSize, dSize, fTitle, Color.LIGHT_GRAY, Color.BLACK);
                    drawCenteredOutlinedText(g, "?", dx2, dy, dSize, dSize, fTitle, Color.LIGHT_GRAY, Color.BLACK);
                }

                String foot = (p.orderRollingTicks > 0) ? "Đang lắc..."
                        : (p.orderRolled ? (p.orderTotal() + " ĐIỂM") : "Chạm để tung");
                Color fCol = p.orderRolled ? new Color(255, 222, 75) : new Color(165, 200, 230);
                drawCenteredOutlinedText(g, foot, x, y + height - 54, w, 40,
                        p.orderRolled ? fBig : fMed, fCol, Color.BLACK);
            });
        }

        // ---------------------------------------------------------------------
        // PHASE 3 RENDER: BOARD GAMEPLAY (POWERED BY REAL BOARD/PLAYER/SQUARE)
        // ---------------------------------------------------------------------
        private void paintTabletopBackdrop(Graphics2D g) {
            g.setPaint(new GradientPaint(0, 0, new Color(34, 42, 54), 0, 120, new Color(56, 38, 28)));
            g.fillRect(0, 0, LOGICAL_W, LOGICAL_H);

            // Mặt bàn gỗ ấm giống phối cảnh game desktop
            g.setPaint(new GradientPaint(0, 72, new Color(92, 62, 42), 0, LOGICAL_H, new Color(46, 30, 20)));
            g.fillRect(0, 72, LOGICAL_W, LOGICAL_H - 72);

            g.setColor(new Color(32, 20, 12, 55));
            for (int y = 96; y < LOGICAL_H; y += 44) {
                g.drawLine(0, y, LOGICAL_W, y);
            }

            // Viền sáng nhẹ quanh vùng bàn cờ trung tâm
            g.setPaint(new RadialGradientPaint(
                    new Point2D.Float(LOGICAL_W / 2f, BOARD_Y + BOARD_SIZE / 2f), 460f,
                    new float[]{0f, 1f},
                    new Color[]{new Color(255, 225, 165, 28), new Color(0, 0, 0, 0)}));
            g.fillRect(0, 0, LOGICAL_W, LOGICAL_H);
        }

        private void paintBoardPlayScene(Graphics2D g) {
            paintTabletopBackdrop(g);

            BufferedImage boardImg = assets.get("board/assets/board.png");
            if (boardImg != null) {
                g.setColor(new Color(0, 0, 0, 150));
                g.fillRoundRect(BOARD_X + 8, BOARD_Y + 10, BOARD_SIZE, BOARD_SIZE, 12, 12);
                drawSharpImage(g, boardImg, BOARD_X, BOARD_Y, BOARD_SIZE, BOARD_SIZE);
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

            // Hiệu ứng nổi +$200 ngay trên ô GO (#0) khi người chơi đi qua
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

            paintTopPlayersBar(g);
            paintBottomControlDock(g);

            boolean onMainBoard = (state.subState == BoardSubState.WAIT_ROLL
                    || state.subState == BoardSubState.WAIT_END_TURN);
            if (onMainBoard) {
                for (Hotspot h : hotspots) {
                    if (h.renderer != null) h.renderer.draw(g, h);
                }
            } else {
                // Vẽ 4 nút thanh dock tĩnh để không bị nhấp nháy khi mở hiệu ứng hoặc modal
                drawStaticDockButtons(g);
            }

            if (state.boardNoticeTicks > 0 && state.boardNotice != null && !state.boardNotice.isEmpty() && onMainBoard) {
                boolean isGoBanner = state.boardNotice.contains("GO");
                g.setColor(isGoBanner ? new Color(18, 68, 42, 235) : new Color(14, 24, 38, 225));
                g.fillRoundRect(BOARD_X + 24, BOARD_Y + 76, BOARD_SIZE - 48, 34, 14, 14);
                g.setColor(isGoBanner ? new Color(85, 235, 135) : new Color(255, 215, 65));
                g.setStroke(new BasicStroke(1.8f));
                g.drawRoundRect(BOARD_X + 24, BOARD_Y + 76, BOARD_SIZE - 48, 34, 14, 14);
                drawCenteredOutlinedText(g, state.boardNotice, BOARD_X + 24, BOARD_Y + 76, BOARD_SIZE - 48, 34,
                        fSmall, isGoBanner ? new Color(165, 255, 195) : new Color(255, 235, 130), Color.BLACK);
            }

            boolean showingModal = false;
            if (state.subState == BoardSubState.ROLLING_DICE) {
                paintRollingDiceOverlay(g);
            } else if (state.subState == BoardSubState.SCORE_SPLASH) {
                paintScoreSplashOverlay(g);
            } else if (state.subState == BoardSubState.MODAL_BUY_PROPERTY) {
                paintBuyPropertyModal(g);
                drawModalHotspots(g);
                showingModal = true;
            } else if (state.subState == BoardSubState.MODAL_MANAGE_MY_ASSETS) {
                paintManageAssetsModal(g);
                drawModalHotspots(g);
                showingModal = true;
            } else if (state.subState == BoardSubState.MODAL_VIEW_ALL_ASSETS) {
                paintViewAllAssetsModal(g);
                drawModalHotspots(g);
                showingModal = true;
            } else if (state.subState == BoardSubState.MODAL_TRADE) {
                paintTradeModal(g);
                drawModalHotspots(g);
                showingModal = true;
            } else if (state.subState == BoardSubState.MODAL_EVENT) {
                paintEventModal(g);
                drawModalHotspots(g);
                showingModal = true;
            } else if (state.subState == BoardSubState.MODAL_GAME_OVER) {
                paintGameOverModal(g);
                drawModalHotspots(g);
                showingModal = true;
            }

            // Luôn giữ thanh người chơi phía trên sáng rõ ngay cả khi đang mở modal
            if (showingModal) {
                paintTopPlayersBar(g);
            }
        }

        private void drawModalHotspots(Graphics2D g) {
            for (Hotspot h : hotspots) {
                if (h.renderer != null) h.renderer.draw(g, h);
            }
        }

        private void paintBoardCenterDecor(Graphics2D g) {
            if (state.subState != BoardSubState.ROLLING_DICE && state.subState != BoardSubState.SCORE_SPLASH) {
                Player activeP = state.activePlayer();
                if (state.subState == BoardSubState.WAIT_ROLL && activeP != null && activeP.isInJail()) {
                    drawRoundedGlassPanel(g, BOARD_X + 80, BOARD_Y + 144, 364, 224, 16,
                            new Color(14, 22, 36, 245), new Color(235, 115, 45));
                    drawCenteredOutlinedText(g,
                            "🔒 ĐANG Ở TRONG TÙ — Lượt " + (activeP.getTurnsInJail() + 1) + "/3",
                            BOARD_X + 86, BOARD_Y + 148, 352, 28, fMed, new Color(255, 195, 85), Color.BLACK);
                    drawCenteredOutlinedText(g,
                            "Vẫn thu tiền thuê, xây/bán nhà, thế chấp & giao dịch",
                            BOARD_X + 86, BOARD_Y + 176, 352, 22, fTiny, new Color(175, 225, 255), Color.BLACK);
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
                            BOARD_X + 114, BOARD_Y + 298, 296, 22, fSmall, new Color(255, 228, 105), Color.BLACK);
                    drawCenteredOutlinedText(g, "Dùng 3 nút dưới hoặc bấm KẾT THÚC",
                            BOARD_X + 114, BOARD_Y + 318, 296, 20, fTiny, Color.WHITE, Color.BLACK);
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
            if (img != null) drawSharpImage(dg, img, -size / 2, -size / 2, size, size);
            dg.dispose();
        }

        private void paintTopPlayersBar(Graphics2D g) {
            Font fTotal = uiFont(Font.BOLD, 11);
            for (int i = 0; i < state.playerCount; i++) {
                Rectangle2D.Double r = getTopPillBounds(i);
                int x = (int) r.x, y = (int) r.y, w = (int) r.width, h = (int) r.height;
                PlayerSlot slot = state.slots.get(i);
                Player p = slot.domainPlayer;
                Color pCol = DemoState.TOKEN_COLORS[slot.tokenIdx];
                boolean isTurn = (i == state.currentTurnIndex);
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

                // Avatar quân cờ nổi bên trái thẻ
                int avSize = (w >= 180) ? 54 : 46;
                int avY = y + (h - avSize) / 2;
                g.setColor(new Color(14, 22, 34, 220));
                g.fillOval(x, avY, avSize, avSize);
                BufferedImage tok = assets.get(DemoState.TOKEN_FILES[slot.tokenIdx]);
                if (tok != null) {
                    drawSharpImage(g, tok, x + 2, avY + 2, avSize - 4, avSize - 4);
                }
                g.setColor(isTurn ? new Color(255, 230, 85) : Color.WHITE);
                g.setStroke(new BasicStroke(isTurn ? 2.4f : 1.6f));
                g.drawOval(x, avY, avSize, avSize);

                int tx = x + avSize + 4;
                String nameText = slot.name.toUpperCase() + ((p != null && p.isInJail()) ? " [TÙ]" : "");
                drawOutlinedText(g, nameText, tx, py + 16, fSmall, Color.WHITE, new Color(15, 20, 30));

                if (bankrupt) {
                    drawOutlinedText(g, "PHÁ SẢN", tx, py + 40, fMed, new Color(255, 130, 130), Color.BLACK);
                } else {
                    int cash = (p != null) ? p.getBalance() : 0;
                    int totalAsset = state.computeTotalAssetValue(p);
                    drawOutlinedText(g, "$" + cash, tx, py + 37,
                            (w >= 180) ? uiFont(Font.BOLD, 18) : fMed,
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

        private void paintBottomControlDock(Graphics2D g) {
            // Khay gỗ chứa 4 nút điều khiển ở đáy màn hình
            g.setColor(new Color(0, 0, 0, 120));
            g.fillRoundRect(318, 632, 650, 74, 14, 14);
            g.setPaint(new GradientPaint(315, 628, new Color(155, 114, 76), 315, 702, new Color(102, 70, 44)));
            g.fillRoundRect(315, 628, 650, 74, 14, 14);
            g.setColor(new Color(218, 178, 122, 185));
            g.setStroke(new BasicStroke(2f));
            g.drawRoundRect(315, 628, 650, 74, 14, 14);

            // Ghi chú lượt ở góc dưới phải như ảnh mẫu
            Player activeP = state.activePlayer();
            String turnLine1 = "Lượt " + state.turnNumber + " của";
            String turnLine2 = (activeP != null) ? activeP.getName() : "";

            Font fTurnTop = uiFont(Font.BOLD, 22);
            Font fTurnName = uiFont(Font.BOLD, 26);
            g.setFont(fTurnTop);
            FontMetrics fm1 = g.getFontMetrics();
            drawOutlinedText(g, turnLine1, 1254 - fm1.stringWidth(turnLine1), 658, fTurnTop, Color.WHITE, Color.BLACK);

            g.setFont(fTurnName);
            FontMetrics fm2 = g.getFontMetrics();
            drawOutlinedText(g, turnLine2, 1254 - fm2.stringWidth(turnLine2), 692, fTurnName,
                    DemoState.TOKEN_COLORS[state.activeSlot().tokenIdx].brighter(), Color.BLACK);
        }

        private void drawStaticDockButtons(Graphics2D g) {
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

            // Vẽ icon minh họa cho từng nút giống thanh nút trong ảnh mẫu
            int icx = x + w / 2;
            int icy = y + 29;
            if (kind == 1) {
                // Quản lý tài sản cá nhân: Ngôi nhà + bánh răng cài đặt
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
                // Xem tài sản tất cả: Sổ thẻ đất + kính lúp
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
                // Giao dịch (Trade): Tiền xanh + mũi tên trao đổi
                g.setColor(new Color(65, 195, 105));
                g.fillRoundRect(icx - 20, icy - 10, 24, 14, 4, 4);
                g.fillRoundRect(icx - 4, icy - 2, 24, 14, 4, 4);
                g.setColor(Color.WHITE);
                g.setStroke(new BasicStroke(2.4f));
                g.drawArc(icx - 18, icy - 16, 36, 32, 25, 130);
                g.drawArc(icx - 18, icy - 16, 36, 32, 205, 130);
            } else {
                // Kết thúc lượt (End Turn): Mũi tên xoay vòng + 2 xúc xắc đỏ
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
            drawCenteredOutlinedText(g, line2, x + 4, y + 66, w - 8, 16, fTiny, new Color(255, 232, 145), Color.BLACK);
        }

        private void paintBoardOwnershipAndBuildings(Graphics2D g) {
            for (int pos = 0; pos < 40; pos++) {
                Square sq = state.board.getSquare(pos);
                if (!(sq instanceof AssetSquare asset)) continue;
                if (asset.getOwner() == null) continue;

                PlayerSlot ownerSlot = state.findSlotByDomainPlayer(asset.getOwner());
                if (ownerSlot == null) continue;
                Color ownerCol = DemoState.TOKEN_COLORS[ownerSlot.tokenIdx];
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
                    drawSharpImage(g, bImg, bx - 8, by - 8, 16, 16);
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
            int[][] subOffsets = {{-10, 6}, {10, 6}, {-10, -6}, {10, -6}, {0, 10}, {0, -10}};
            for (int i = 0; i < state.playerCount; i++) {
                if (i == state.currentTurnIndex) continue;
                PlayerSlot slot = state.slots.get(i);
                Player p = slot.domainPlayer;
                if (p == null || p.isBankrupt()) continue;

                Point cp = getBoardCellCenter(p.getPosition());
                int cx = cp.x + subOffsets[i][0];
                int cy = cp.y + subOffsets[i][1];

                g.setColor(new Color(0, 0, 0, 105));
                g.fillOval(cx - 11, cy + 6, 22, 8);

                BufferedImage tok = assets.get(DemoState.TOKEN_FILES[slot.tokenIdx]);
                if (tok != null) drawSharpImage(g, tok, cx - 14, cy - 15, 28, 28);
            }

            // Vẽ người chơi ĐANG TỚI LƯỢT sau cùng (phóng to hơn + nổi trên ô + mũi tên trỏ xuống)
            PlayerSlot activeSlot = state.activeSlot();
            Player activeP = activeSlot.domainPlayer;
            if (activeP == null) return;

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
            BufferedImage activeTok = assets.get(DemoState.TOKEN_FILES[activeSlot.tokenIdx]);
            if (activeTok != null) {
                drawSharpImage(g, activeTok, tokX, tokY, tokSize, tokSize);
            } else {
                g.setColor(DemoState.TOKEN_COLORS[activeSlot.tokenIdx]);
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

        // ---------------------------------------------------------------------
        // REALISTIC DICE THROW + HUGE SCORE SPLASH
        // ---------------------------------------------------------------------
        private void paintRollingDiceOverlay(Graphics2D g) {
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
            if (img != null) drawSharpImage(dg, img, -size / 2, -size / 2, size, size);
            dg.dispose();
        }

        private void paintScoreSplashOverlay(Graphics2D g) {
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
                drawSharpImage(g1, d1, -36, -36, 72, 72);
                g1.dispose();
            }
            if (d2 != null) {
                Graphics2D g2 = (Graphics2D) sg.create();
                g2.translate(70, -80);
                g2.rotate(0.16);
                drawSharpImage(g2, d2, -36, -36, 72, 72);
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

            if (state.rolledDouble) {
                sg.setColor(new Color(0, 175, 225, 235));
                sg.fillRoundRect(-140, 114, 280, 36, 18, 18);
                sg.setColor(Color.WHITE);
                sg.setStroke(new BasicStroke(2.2f));
                sg.drawRoundRect(-140, 114, 280, 36, 18, 18);
                drawCenteredOutlinedText(sg, "⚡ ĐỔ ĐÔI! ĐI THÊM LƯỢT", -140, 114, 280, 36, fSmall, Color.WHITE, Color.BLACK);
            }

            sg.dispose();
            g.setClip(oldClip);
        }

        // ---------------------------------------------------------------------
        // BOTTOM DOCK MODALS: 1. MANAGE MY ASSETS, 2. VIEW ALL DEEDS, 3. TRADE
        // ---------------------------------------------------------------------
        private void paintManageAssetsModal(Graphics2D g) {
            g.setColor(new Color(4, 8, 16, 178));
            g.fillRect(0, 0, LOGICAL_W, LOGICAL_H);

            int mx = 150, my = 86, mw = 980, mh = 524;
            drawRoundedGlassPanel(g, mx, my, mw, mh, 20, new Color(18, 28, 44, 248), new Color(65, 195, 205));

            Player activeP = state.activePlayer();
            g.setPaint(new GradientPaint(mx + 14, my + 12, new Color(36, 115, 130), mx + mw - 14, my + 60, new Color(22, 68, 86)));
            g.fillRoundRect(mx + 14, my + 12, mw - 28, 48, 12, 12);
            drawOutlinedText(g, "QUẢN LÝ TÀI SẢN CÁ NHÂN — " + activeP.getName().toUpperCase(),
                    mx + 30, my + 43, fTitle, Color.WHITE, Color.BLACK);
            String balStr = "Tiền mặt: $" + activeP.getBalance() + "  •  Tổng TS: $" + state.computeTotalAssetValue(activeP);
            g.setFont(fMed);
            FontMetrics bfm = g.getFontMetrics();
            drawOutlinedText(g, balStr, mx + mw - 30 - bfm.stringWidth(balStr), my + 42, fMed, new Color(255, 228, 105), Color.BLACK);

            List<AssetSquare> owned = activeP.getOwnedAssets();
            if (owned.isEmpty()) {
                drawRoundedGlassPanel(g, mx + 24, my + 78, mw - 48, mh - 150, 14, new Color(24, 36, 54), new Color(70, 100, 135));
                drawCenteredOutlinedText(g, activeP.getName() + " hiện chưa sở hữu bất động sản nào!",
                        mx + 24, my + 180, mw - 48, 42, fTitle, new Color(255, 220, 105), Color.BLACK);
                drawCenteredOutlinedText(g, "Hãy đổ xúc xắc và dừng chân ở ô đất trống để mua & xây nhà, khách sạn.",
                        mx + 24, my + 230, mw - 48, 34, fMed, new Color(185, 220, 250), Color.BLACK);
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
                        ? DemoState.awtColorFor(prop.getColorGroup())
                        : new Color(95, 135, 185);

                drawRoundedGlassPanel(g, mx + 24, iy, 444, 46, 10,
                        selected ? new Color(46, 62, 86) : new Color(24, 34, 50),
                        selected ? new Color(255, 215, 65) : new Color(65, 90, 120));
                g.setColor(cgCol);
                g.fillRoundRect(mx + 32, iy + 8, 10, 30, 4, 4);

                drawOutlinedText(g, "#" + asset.getPosition() + " " + asset.getName(), mx + 52, iy + 28,
                        fMed, Color.WHITE, Color.BLACK);

                String rightTag = asset.isMortgaged() ? "[THẾ CHẤP]"
                        : (asset instanceof PropertySquare prop ? DemoState.formatPropertyLevelShort(prop) : "Đặc biệt");
                Color tagCol = asset.isMortgaged() ? new Color(255, 115, 115) : new Color(145, 235, 175);
                g.setFont(fSmall);
                FontMetrics fm = g.getFontMetrics();
                drawOutlinedText(g, rightTag, mx + 454 - fm.stringWidth(rightTag), iy + 28, fSmall, tagCol, Color.BLACK);
            }

            if (totalPages > 1) {
                drawCenteredOutlinedText(g, "Trang " + (state.managePage + 1) + "/" + totalPages,
                        mx + 140, my + 452, 210, 38, fSmall, Color.LIGHT_GRAY, Color.BLACK);
            }

            // Chi tiết tài sản đang chọn bên phải
            AssetSquare sel = owned.get(Math.min(state.manageSelectedIdx, owned.size() - 1));
            drawRoundedGlassPanel(g, mx + 486, my + 78, 466, 376, 14, new Color(24, 34, 52), new Color(80, 125, 175));

            BufferedImage cardImg = assets.get(DemoState.UPRIGHT_CARD_FILES[sel.getPosition()]);
            if (cardImg != null) {
                drawSharpImage(g, cardImg, mx + 502, my + 94, 142, 224);
                g.setColor(new Color(220, 195, 110));
                g.setStroke(new BasicStroke(2f));
                g.drawRoundRect(mx + 502, my + 94, 142, 224, 10, 10);
            }

            int infoX = mx + 662;
            drawOutlinedText(g, sel.getName().toUpperCase(), infoX, my + 120, fTitle, new Color(255, 225, 95), Color.BLACK);
            g.setFont(fSmall);
            g.setColor(new Color(195, 228, 255));
            g.drawString("Vị trí: Ô #" + sel.getPosition() + "   •   Giá gốc: $" + sel.getPrice(), infoX, my + 148);
            g.drawString("Tiền thuê thu được: " + DemoState.formatAssetRentLabel(sel, activeP), infoX, my + 174);
            g.drawString("Thế chấp nhận: +$" + sel.getMortgageValue() + "   •   Chuộc: -$" + sel.getUnmortgageCost(), infoX, my + 200);

            if (sel instanceof PropertySquare prop) {
                ColorGroup cg = prop.getColorGroup();
                int ownedInGroup = (cg != null) ? activeP.getOwnedPropertiesByColorGroup(cg).size() : 0;
                int totalInGroup = (cg != null) ? cg.getTotalProperties() : 0;
                String cgLabel = (cg != null) ? cg.getDisplayName() : "Không rõ";

                g.setColor(new Color(255, 215, 110));
                g.drawString("Hiện tại: " + DemoState.formatPropertyLevelFull(prop), infoX, my + 228);
                g.drawString("Chi phí nâng nhà: $" + prop.getHouseCost() + " / cấp", infoX, my + 252);
                g.setColor(activeP.hasFullColorGroup(cg) ? new Color(115, 235, 145) : new Color(255, 175, 120));
                drawSmartString(g, "Bộ màu " + cgLabel + ": " + ownedInGroup + "/" + totalInGroup
                        + (activeP.hasFullColorGroup(cg) ? " (Đủ bộ ✓)" : " (Chưa đủ bộ)"), infoX, my + 276, fSmall);

                if (prop.getHouseLevel() < 5 && !prop.canUpgrade(activeP)) {
                    String reason = DemoState.getUpgradeBlockReason(activeP, prop);
                    if (reason != null) {
                        g.setFont(fTiny);
                        g.setColor(new Color(255, 155, 110));
                        List<String> warnLines = CardArtGenerator.wrapText("⚠ " + reason, g.getFontMetrics(), 278);
                        for (int wi = 0; wi < Math.min(2, warnLines.size()); wi++) {
                            drawSmartString(g, warnLines.get(wi), infoX, my + 302 + wi * 16, fTiny);
                        }
                    }
                }
            } else {
                g.setColor(new Color(165, 225, 200));
                g.drawString("Loại: " + ((sel instanceof RailroadSquare) ? "Ga Tàu Hỏa" : "Công Ty Tiện Ích"), infoX, my + 230);
            }

            if (state.manageFeedback != null && !state.manageFeedback.isEmpty()) {
                drawCenteredOutlinedText(g, state.manageFeedback, mx + 24, my + mh - 52, mw - 230, 34,
                        fSmall, new Color(255, 230, 115), Color.BLACK);
            }
        }

        private void paintViewAllAssetsModal(Graphics2D g) {
            g.setColor(new Color(4, 8, 16, 178));
            g.fillRect(0, 0, LOGICAL_W, LOGICAL_H);

            int mx = 110, my = 78, mw = 1060, mh = 536;
            drawRoundedGlassPanel(g, mx, my, mw, mh, 20, new Color(18, 28, 44, 248), new Color(245, 185, 55));

            g.setPaint(new GradientPaint(mx + 14, my + 12, new Color(210, 145, 30), mx + mw - 14, my + 58, new Color(145, 95, 18)));
            g.fillRoundRect(mx + 14, my + 12, mw - 28, 46, 12, 12);
            drawCenteredOutlinedText(g, "XEM TÀI SẢN TOÀN BÀN CỜ & NGƯỜI CHƠI", mx + 14, my + 12, mw - 28, 46,
                    fTitle, Color.WHITE, Color.BLACK);

            // Dòng tóm tắt tài sản phía dưới thanh tab
            int sumY = my + 110;
            drawRoundedGlassPanel(g, mx + 22, sumY, mw - 44, 44, 10, new Color(14, 22, 36), new Color(65, 95, 130));
            if (state.viewFilterPlayerIdx >= 0 && state.viewFilterPlayerIdx < state.playerCount) {
                PlayerSlot s = state.slots.get(state.viewFilterPlayerIdx);
                Player p = s.domainPlayer;
                String detail = String.format("%s  •  Tiền mặt: $%d  •  Tổng giá trị tài sản: $%d  •  Tài sản thế chấp ròng (NetWorth): $%d  •  Sở hữu: %d ô  •  Vé ra tù: %d",
                        s.name.toUpperCase(), p.getBalance(), state.computeTotalAssetValue(p),
                        p.getNetWorth(), p.getOwnedAssets().size(), p.getOutOfJailTicket());
                drawCenteredOutlinedText(g, detail, mx + 26, sumY, mw - 52, 44, fSmall, new Color(255, 228, 120), Color.BLACK);
            } else {
                int slotW = (mw - 60) / state.playerCount;
                for (int i = 0; i < state.playerCount; i++) {
                    PlayerSlot s = state.slots.get(i);
                    Player p = s.domainPlayer;
                    String txt = s.name + ": $" + p.getBalance() + " | Tổng $" + state.computeTotalAssetValue(p) + " (" + p.getOwnedAssets().size() + " ô)";
                    drawCenteredOutlinedText(g, txt, mx + 30 + i * slotW, sumY, slotW, 44,
                            fTiny, DemoState.TOKEN_COLORS[s.tokenIdx].brighter(), Color.BLACK);
                }
            }

            List<AssetSquare> deeds = getFilteredDeedsForView();
            if (deeds.isEmpty()) {
                drawCenteredOutlinedText(g, "Người chơi này chưa sở hữu bất động sản nào.",
                        mx + 22, my + 240, mw - 44, 42, fTitle, new Color(200, 220, 245), Color.BLACK);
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
                PlayerSlot oSlot = state.findSlotByDomainPlayer(owner);
                Color border = (oSlot != null) ? DemoState.TOKEN_COLORS[oSlot.tokenIdx] : new Color(65, 82, 108);
                Color cgCol = (asset instanceof PropertySquare prop)
                        ? DemoState.awtColorFor(prop.getColorGroup())
                        : new Color(85, 130, 175);

                drawRoundedGlassPanel(g, dx, dy, 502, 66, 12, new Color(24, 35, 52), border);
                g.setColor(cgCol);
                g.fillRoundRect(dx + 10, dy + 10, 12, 46, 4, 4);

                drawOutlinedText(g, "#" + asset.getPosition() + " " + asset.getName(), dx + 32, dy + 28, fMed, Color.WHITE, Color.BLACK);
                String ownerStr = (owner == null)
                        ? ((asset instanceof PropertySquare) ? "Cấp 0 (Chưa sở hữu)" : "Chưa có chủ")
                        : ("Chủ: " + owner.getName());
                String extra = asset.isMortgaged() ? " • [ĐANG THẾ CHẤP]"
                        : ((owner != null && asset instanceof PropertySquare prop) ? (" • " + DemoState.formatPropertyLevelShort(prop)) : "");
                g.setFont(fSmall);
                g.setColor(owner == null ? Color.LIGHT_GRAY : new Color(185, 232, 255));
                g.drawString(ownerStr + extra, dx + 32, dy + 50);

                String priceTxt = "Giá $" + asset.getPrice() + " • Thuê " + DemoState.formatAssetRentLabel(asset, state.activePlayer());
                FontMetrics fm = g.getFontMetrics();
                drawOutlinedText(g, priceTxt, dx + 488 - fm.stringWidth(priceTxt), dy + 40, fSmall,
                        new Color(255, 222, 95), Color.BLACK);
            }

            if (totalPages > 1) {
                drawCenteredOutlinedText(g, "Trang " + (state.viewPage + 1) + "/" + totalPages,
                        mx + 158, my + mh - 54, 118, 40, fSmall, Color.WHITE, Color.BLACK);
            }
        }

        private void paintTradeModal(Graphics2D g) {
            g.setColor(new Color(4, 8, 16, 178));
            g.fillRect(0, 0, LOGICAL_W, LOGICAL_H);

            int mx = 90, my = 76, mw = 1100, mh = 544;
            drawRoundedGlassPanel(g, mx, my, mw, mh, 20, new Color(18, 28, 44, 248), new Color(235, 145, 45));

            Player sender = state.activePlayer();
            Player receiver = getSelectedTradePartner();

            if (state.tradeAwaitingConfirm && receiver != null) {
                TradeOffer offer = buildCurrentTradeOffer();
                g.setPaint(new GradientPaint(mx + 14, my + 12, new Color(45, 145, 195), mx + mw - 14, my + 56, new Color(25, 88, 138)));
                g.fillRoundRect(mx + 14, my + 12, mw - 28, 44, 12, 12);
                drawCenteredOutlinedText(g,
                        "🔔 LƯỢT PHẢN HỒI CỦA " + receiver.getName().toUpperCase() + " — XÁC NHẬN GIAO DỊCH",
                        mx + 14, my + 12, mw - 28, 44, fMed, Color.WHITE, Color.BLACK);

                int senderAfter = sender.getBalance() - offer.getOfferedCash() + offer.getRequestedCash();
                int receiverAfter = receiver.getBalance() - offer.getRequestedCash() + offer.getOfferedCash();

                paintTradeSummarySideCard(g, mx + 22, my + 74, 516, 344,
                        "👉 " + sender.getName().toUpperCase() + " ĐƯA RA:",
                        new Color(65, 185, 225),
                        offer.getOfferedCash(), offer.getOfferedJailCards(), offer.getOfferedProperties(),
                        sender.getBalance(), senderAfter,
                        "(Không đưa ra tài sản — Yêu cầu một chiều)");

                paintTradeSummarySideCard(g, mx + 562, my + 74, 516, 344,
                        "👈 " + receiver.getName().toUpperCase() + " CẦN ĐÁP ỨNG:",
                        new Color(245, 175, 55),
                        offer.getRequestedCash(), offer.getRequestedJailCards(), offer.getRequestedProperties(),
                        receiver.getBalance(), receiverAfter,
                        "(Không cần trả gì — Tặng quà một chiều)");

                drawRoundedGlassPanel(g, mx + 22, my + 428, mw - 44, 42, 10, new Color(12, 20, 32), new Color(85, 185, 225));
                drawCenteredOutlinedText(g,
                        receiver.getName() + ", bạn có đồng ý chấp thuận lời đề nghị giao dịch này từ " + sender.getName() + " không?",
                        mx + 28, my + 428, mw - 56, 42, fMed, new Color(255, 228, 120), Color.BLACK);
                return;
            }

            g.setPaint(new GradientPaint(mx + 14, my + 12, new Color(195, 108, 28), mx + 410, my + 56, new Color(135, 70, 18)));
            g.fillRoundRect(mx + 14, my + 12, 410, 44, 12, 12);
            drawOutlinedText(g, "GIAO DỊCH & THƯƠNG LƯỢNG (TRADE)", mx + 28, my + 41, fMed, Color.WHITE, Color.BLACK);

            paintTradeSidePanel(g, mx + 22, my + 74, true, sender,
                    state.tradeOfferedCash, state.tradeOfferedTickets, state.tradeOfferedAssets, state.tradePageLeft);

            if (receiver != null) {
                paintTradeSidePanel(g, mx + 562, my + 74, false, receiver,
                        state.tradeRequestedCash, state.tradeRequestedTickets, state.tradeRequestedAssets, state.tradePageRight);
            } else {
                drawRoundedGlassPanel(g, mx + 562, my + 74, 516, 344, 14, new Color(24, 34, 52), Color.GRAY);
                drawCenteredOutlinedText(g, "Không có đối tác hợp lệ để giao dịch.", mx + 562, my + 220, 516, 40, fMed, Color.LIGHT_GRAY, Color.BLACK);
            }

            TradeOffer offer = buildCurrentTradeOffer();
            TradeValidationResult valRes = (receiver != null)
                    ? TradeValidator.validate(offer)
                    : TradeValidationResult.fail("Không có đối tác hợp lệ.");

            String statusMsg = (state.tradeFeedback != null && !state.tradeFeedback.isEmpty())
                    ? state.tradeFeedback
                    : (valRes.isValid()
                            ? "✅ Đề nghị hợp lệ! Bấm GỬI ĐỀ NGHỊ để " + receiver.getName() + " xác nhận."
                            : "ℹ " + valRes.getErrorMessage());
            Color statusCol = (state.tradeFeedback != null && state.tradeFeedback.startsWith("❌"))
                    ? new Color(255, 120, 120)
                    : (valRes.isValid() ? new Color(120, 240, 165) : new Color(255, 215, 125));

            drawRoundedGlassPanel(g, mx + 22, my + 428, mw - 44, 42, 10, new Color(12, 20, 32), new Color(60, 88, 122));
            drawCenteredOutlinedText(g, statusMsg, mx + 28, my + 428, mw - 56, 42, fSmall, statusCol, Color.BLACK);
        }

        private void paintTradeSummarySideCard(Graphics2D g, int sx, int sy, int sw, int sh,
                                               String heading, Color accent,
                                               int cash, int jailCards, List<AssetSquare> props,
                                               int balanceBefore, int balanceAfter, String emptyNote) {
            drawRoundedGlassPanel(g, sx, sy, sw, sh, 14, new Color(22, 32, 48), accent);
            drawOutlinedText(g, heading, sx + 16, sy + 32, fTitle, accent, Color.BLACK);

            int y = sy + 64;
            g.setColor(new Color(195, 220, 245));
            drawSmartString(g, "Số dư hiện tại: $" + balanceBefore + "  ➔  Sau giao dịch: $" + balanceAfter, sx + 16, y, fSmall);
            y += 28;

            if (cash == 0 && jailCards == 0 && props.isEmpty()) {
                drawCenteredOutlinedText(g, emptyNote, sx + 16, sy + 140, sw - 32, 40, fMed, Color.LIGHT_GRAY, Color.BLACK);
                return;
            }

            if (cash > 0) {
                drawOutlinedText(g, "• Tiền mặt: $" + cash, sx + 16, y, fMed, new Color(135, 245, 165), Color.BLACK);
                y += 28;
            }
            if (jailCards > 0) {
                drawOutlinedText(g, "• Thẻ ra tù miễn phí: " + jailCards + " vé", sx + 16, y, fMed, new Color(255, 225, 110), Color.BLACK);
                y += 28;
            }
            if (!props.isEmpty()) {
                drawOutlinedText(g, "• Bất động sản (" + props.size() + " ô):", sx + 16, y, fMed, Color.WHITE, Color.BLACK);
                y += 24;
                int maxShow = Math.min(props.size(), 6);
                for (int i = 0; i < maxShow; i++) {
                    AssetSquare a = props.get(i);
                    Color cgCol = (a instanceof PropertySquare p)
                            ? DemoState.awtColorFor(p.getColorGroup())
                            : new Color(85, 130, 175);
                    g.setColor(cgCol);
                    g.fillRoundRect(sx + 24, y - 12, 10, 16, 3, 3);
                    String line = "#" + a.getPosition() + " " + a.getName()
                            + (a instanceof PropertySquare p && p.getColorGroup() != null ? " (" + p.getColorGroup().getDisplayName() + ")" : "")
                            + (a.isMortgaged() ? " [Đang thế chấp]" : "");
                    g.setFont(fSmall);
                    g.setColor(new Color(220, 238, 255));
                    g.drawString(line, sx + 40, y);
                    y += 24;
                }
                if (props.size() > maxShow) {
                    g.setFont(fTiny);
                    g.setColor(Color.LIGHT_GRAY);
                    g.drawString("... và " + (props.size() - maxShow) + " bất động sản khác", sx + 40, y);
                }
            }
        }

        private void paintTradeSidePanel(Graphics2D g, int sx, int sy, boolean isSender, Player sidePlayer,
                                         int cashAmt, int ticketAmt, Set<AssetSquare> selectedAssets, int curPage) {
            Color accent = isSender ? new Color(65, 185, 225) : new Color(245, 175, 55);
            drawRoundedGlassPanel(g, sx, sy, 516, 344, 14, new Color(22, 32, 48), accent);

            String title = (isSender ? "BÊN ĐỀ NGHỊ: " : "ĐỐI TÁC: ") + sidePlayer.getName().toUpperCase()
                    + " (Có $" + sidePlayer.getBalance() + ")";
            drawOutlinedText(g, title, sx + 14, sy + 28, fMed, accent, Color.BLACK);

            g.setFont(fSmall);
            g.setColor(Color.WHITE);
            g.drawString("Tiền trao đổi: $" + cashAmt, sx + 14, sy + 68);
            g.drawString("Vé ra tù: " + ticketAmt + " / " + sidePlayer.getOutOfJailTicket(), sx + 14, sy + 105);
            g.setColor(new Color(185, 220, 250));
            g.drawString("Chọn bất động sản (" + selectedAssets.size() + " đã chọn):", sx + 14, sy + 136);

            List<AssetSquare> assetsList = sidePlayer.getOwnedAssets();
            if (assetsList.isEmpty()) {
                drawCenteredOutlinedText(g, "(Chưa sở hữu tài sản nào)", sx + 14, sy + 195, 488, 36, fSmall, Color.GRAY, Color.BLACK);
                return;
            }

            int pageSize = 6;
            int totalPages = Math.max(1, (assetsList.size() + pageSize - 1) / pageSize);
            int start = curPage * pageSize;
            int end = Math.min(assetsList.size(), start + pageSize);

            for (int i = start; i < end; i++) {
                AssetSquare asset = assetsList.get(i);
                int idxOnPage = i - start;
                int col = idxOnPage % 2;
                int row = idxOnPage / 2;
                int ax = sx + 14 + col * 246;
                int ay = sy + 146 + row * 54;

                boolean tradable = TradeValidator.isAssetTradable(sidePlayer, asset);
                boolean chosen = selectedAssets.contains(asset);
                Color bg = chosen ? new Color(46, 86, 62) : (tradable ? new Color(30, 42, 62) : new Color(32, 34, 42));
                Color border = chosen ? new Color(85, 235, 130) : (tradable ? new Color(75, 105, 145) : new Color(115, 70, 70));

                drawRoundedGlassPanel(g, ax, ay, 238, 46, 8, bg, border);
                Color cgCol = (asset instanceof PropertySquare prop)
                        ? DemoState.awtColorFor(prop.getColorGroup())
                        : new Color(85, 130, 175);
                g.setColor(cgCol);
                g.fillRoundRect(ax + 6, ay + 8, 8, 30, 3, 3);

                drawOutlinedText(g, asset.getName(), ax + 20, ay + 21, fSmall, tradable ? Color.WHITE : Color.GRAY, Color.BLACK);
                String sub = !tradable ? "[Khóa] Nhóm màu đang có nhà"
                        : (chosen ? "✓ ĐÃ CHỌN ($" + asset.getPrice() + ")"
                                : (asset.isMortgaged() ? "[Thế chấp] $" + asset.getPrice() : "Giá $" + asset.getPrice()));
                g.setColor(chosen ? new Color(135, 245, 165) : (tradable ? Color.LIGHT_GRAY : new Color(235, 125, 125)));
                drawSmartString(g, sub, ax + 20, ay + 39, fTiny);
            }

            if (totalPages > 1) {
                drawCenteredOutlinedText(g, "Trang " + (curPage + 1) + "/" + totalPages,
                        sx + 180, sy + 312, 156, 26, fTiny, Color.LIGHT_GRAY, Color.BLACK);
            }
        }

        // ---------------------------------------------------------------------
        // BUY PROPERTY + 4 BUILDING LEVELS MODAL (READS REAL PROPERTYSQUARE)
        // ---------------------------------------------------------------------
        private void paintBuyPropertyModal(Graphics2D g) {
            g.setColor(new Color(4, 8, 16, 175));
            g.fillRect(0, 0, LOGICAL_W, LOGICAL_H);

            int mx = 220, my = 92, mw = 840, mh = 528;
            drawRoundedGlassPanel(g, mx, my, mw, mh, 20, new Color(20, 28, 42, 248), new Color(245, 195, 65));

            PlayerSlot activeSlot = state.activeSlot();
            Player activeP = activeSlot.domainPlayer;
            Square sq = state.board.getSquare(activeP.getPosition());
            AssetSquare asset = (AssetSquare) sq;

            Color headerCol = (sq instanceof PropertySquare prop)
                    ? DemoState.awtColorFor(prop.getColorGroup())
                    : new Color(75, 125, 175);

            g.setPaint(new GradientPaint(mx + 14, my + 12, headerCol, mx + mw - 14, my + 66, headerCol.darker()));
            g.fillRoundRect(mx + 14, my + 12, mw - 28, 56, 12, 12);
            String title = (asset.getOwner() == null ? "MUA BẤT ĐỘNG SẢN: " : "NÂNG CẤP NHÀ: ") + sq.getName().toUpperCase();
            drawCenteredOutlinedText(g, title, mx + 14, my + 12, mw - 28, 56, fTitle, Color.WHITE, Color.BLACK);

            BufferedImage sqCard = assets.get(DemoState.UPRIGHT_CARD_FILES[sq.getPosition()]);
            if (sqCard != null) {
                g.setColor(new Color(0, 0, 0, 120));
                g.fillRoundRect(mx + 42, my + 92, 202, 318, 12, 12);
                drawSharpImage(g, sqCard, mx + 36, my + 86, 202, 318);
                g.setColor(new Color(220, 195, 110));
                g.setStroke(new BasicStroke(2.5f));
                g.drawRoundRect(mx + 36, my + 86, 202, 318, 12, 12);
            }

            drawRoundedGlassPanel(g, mx + 36, my + 420, 202, 80, 12,
                    new Color(14, 22, 34), DemoState.TOKEN_COLORS[activeSlot.tokenIdx]);
            drawCenteredOutlinedText(g, activeP.getName(), mx + 36, my + 424, 202, 32, fMed, Color.WHITE, Color.BLACK);
            drawCenteredOutlinedText(g, "Số dư: $" + activeP.getBalance(), mx + 36, my + 458, 202, 34, fTitle,
                    new Color(255, 220, 75), Color.BLACK);

            if (sq instanceof PropertySquare prop) {
                String headHint = (prop.getOwner() == null)
                        ? "BƯỚC ĐẦU: CHỈ MUA ĐẤT NỀN CẤP 0 (Nâng nhà từ lượt quay lại sau khi đủ bộ màu):"
                        : "NÂNG CẤP TỪNG BƯỚC (Hiện tại: Cấp " + prop.getHouseLevel()
                                + " ➔ Kế tiếp: " + (prop.getHouseLevel() + 1 == 5 ? "Khách Sạn" : "Cấp " + (prop.getHouseLevel() + 1)) + "):";
                drawOutlinedText(g, headHint,
                        mx + 252, my + 94, uiFont(Font.BOLD, 12), new Color(255, 225, 110), Color.BLACK);

                if (prop.getOwner() == activeP && !prop.canUpgrade(activeP)) {
                    String reason = DemoState.getUpgradeBlockReason(activeP, prop);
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
                drawOutlinedText(g, "THÔNG TIN Ô ĐẶC BIỆT:", mx + 252, my + 104, fMed,
                        new Color(255, 225, 110), Color.BLACK);
                drawRoundedGlassPanel(g, mx + 252, my + 130, 548, 280, 14, new Color(28, 38, 56), new Color(95, 155, 215));
                drawCenteredOutlinedText(g, sq.getName(), mx + 252, my + 180, 548, 44, fBig, Color.WHITE, Color.BLACK);
                drawCenteredOutlinedText(g, "Giá mua: $" + asset.getPrice() + "  •  Loại: "
                        + ((sq instanceof RailroadSquare) ? "Ga Tàu Hỏa" : "Công Ty Tiện Ích"),
                        mx + 252, my + 245, 548, 36, fMed, new Color(175, 230, 255), Color.BLACK);
                String rentRule = (sq instanceof RailroadSquare)
                        ? "Tiền thuê theo số ga: $25 / $50 / $100 / $200"
                        : "Tiền thuê: 4× xúc xắc (1 công ty) • 10× xúc xắc (2 công ty)";
                drawCenteredOutlinedText(g, rentRule,
                        mx + 252, my + 292, 548, 32, fSmall, new Color(255, 220, 120), Color.BLACK);
            }

            if (state.passedGoThisTurn && state.passGoRewardThisTurn > 0) {
                g.setColor(new Color(22, 132, 62, 235));
                g.fillRoundRect(mx + 252, 507, 548, 24, 10, 10);
                g.setColor(new Color(125, 245, 165));
                g.setStroke(new BasicStroke(1.5f));
                g.drawRoundRect(mx + 252, 507, 548, 24, 10, 10);
                drawCenteredOutlinedText(g,
                        "★ ĐÃ CỘNG +$" + state.passGoRewardThisTurn + " LƯƠNG KHI ĐI QUA Ô BẮT ĐẦU (GO)!",
                        mx + 252, 507, 548, 24, fTiny, Color.WHITE, Color.BLACK);
            }
        }

        private void drawBuildingLevelCard(Graphics2D g, Hotspot h, PropertySquare prop, int level, int allowedLevel) {
            applyTransform(g, h, () -> {
                int x = (int) h.bounds.getX(), y = (int) h.bounds.getY();
                int w = (int) h.bounds.getWidth(), height = (int) h.bounds.getHeight();
                Player activeP = state.activePlayer();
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
                drawCenteredOutlinedText(g, capNames[level], x + 6, y + 6, w - 12, 22, fSmall, titleCol, Color.BLACK);

                // Vẽ biểu tượng trực quan: Cấp 0 = đất nền, Cấp 1..4 = 1..4 nhà xanh, Cấp 5 = khách sạn đỏ
                if (level == 0) {
                    BufferedImage landImg = assets.get("square/assets/cap_1_dat_nen.png");
                    if (landImg != null) {
                        drawSharpImage(g, landImg, x + (w - 44) / 2, y + 32, 44, 44);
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
                            drawSharpImage(g, houseImg, hx + k * (hSz + hGap), hy, hSz, hSz);
                        }
                    }
                } else {
                    BufferedImage hotelImg = assets.get("square/assets/hotel.png");
                    if (hotelImg != null) {
                        drawSharpImage(g, hotelImg, x + (w - 46) / 2, y + 32, 46, 46);
                    }
                }

                if (alreadyBuilt) {
                    drawCenteredOutlinedText(g, "✓ Đã đạt cấp này", x + 6, y + 86, w - 12, 26,
                            fSmall, new Color(115, 235, 145), Color.BLACK);
                } else if (isLocked) {
                    String lockText = unowned ? "🔒 Mua Cấp 0 trước" : ("🔒 Lên Cấp " + allowedLevel + " trước");
                    drawCenteredOutlinedText(g, lockText, x + 6, y + 84, w - 12, 20,
                            fTiny, new Color(185, 195, 210), Color.BLACK);
                    drawCenteredOutlinedText(g,
                            "Thuê dự kiến: $" + DemoState.propertyRentAtLevel(prop, level),
                            x + 6, y + 106, w - 12, 20, fTiny,
                            new Color(165, 185, 205), Color.BLACK);
                } else {
                    String costText = unowned
                            ? (activeP.getBalance() >= stepCost ? ("Giá đất: $" + stepCost) : ("Cần $" + stepCost + " (Thiếu)"))
                            : (canAct ? ("Nâng cấp: $" + stepCost) : (activeP.getBalance() < stepCost ? "Thiếu $" + stepCost : "Chưa đủ ĐK nâng"));
                    drawCenteredOutlinedText(g, costText, x + 6, y + 84, w - 12, 20, fTiny,
                            canAct ? new Color(175, 230, 255) : new Color(255, 145, 125), Color.BLACK);
                    drawCenteredOutlinedText(g,
                            "Tiền thuê: $" + DemoState.propertyRentAtLevel(prop, level),
                            x + 6, y + 106, w - 12, 20, fSmall,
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

        private void paintEventModal(Graphics2D g) {
            g.setColor(new Color(4, 8, 16, 170));
            g.fillRect(0, 0, LOGICAL_W, LOGICAL_H);

            int mx = 290, my = 114, mw = 700, mh = 474;
            drawRoundedGlassPanel(g, mx, my, mw, mh, 20, new Color(22, 32, 48, 246), state.eventAccent);

            g.setColor(state.eventAccent);
            g.fillRoundRect(mx + 14, my + 14, mw - 28, 52, 12, 12);
            drawCenteredOutlinedText(g, state.eventTitle, mx + 14, my + 14, mw - 28, 52, fTitle, Color.WHITE, Color.BLACK);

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
                drawSharpImage(g, img, ix, iy, iw, ih);
            }

            drawCenteredOutlinedText(g, state.eventSubtitle, mx + 24, my + 310, mw - 48, 28, fMed,
                    new Color(255, 225, 110), Color.BLACK);

            if (state.eventDetail != null && !state.eventDetail.isEmpty()) {
                g.setFont(fSmall);
                List<String> lines = CardArtGenerator.wrapText(state.eventDetail, g.getFontMetrics(), mw - 64);
                int maxLines = Math.min(2, lines.size());
                int lineH = 18;
                int startY = my + 340;
                for (int i = 0; i < maxLines; i++) {
                    String line = lines.get(i);
                    if (i == 1 && lines.size() > 2) line = line + "...";
                    drawCenteredOutlinedText(g, line, mx + 24, startY + i * lineH, mw - 48, lineH, fSmall,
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
                        mx + 90, my + 378, mw - 180, 24, fTiny, Color.WHITE, Color.BLACK);
            }
        }

        private void paintGameOverModal(Graphics2D g) {
            g.setColor(new Color(4, 8, 16, 195));
            g.fillRect(0, 0, LOGICAL_W, LOGICAL_H);

            int mx = 340, my = 150, mw = 600, mh = 410;
            drawRoundedGlassPanel(g, mx, my, mw, mh, 22, new Color(26, 36, 52, 248), new Color(255, 215, 55));

            Player winner = state.activePlayer();
            for (PlayerSlot s : state.slots) {
                if (s.domainPlayer != null && !s.domainPlayer.isBankrupt()) {
                    winner = s.domainPlayer;
                    break;
                }
            }
            drawCenteredOutlinedText(g, "🏆 CHIẾN THẮNG CHUNG CUỘC!", mx, my + 26, mw, 50, fBig,
                    new Color(255, 220, 75), Color.BLACK);
            drawCenteredOutlinedText(g, winner.getName() + " là Tỷ Phú Độc Tôn!", mx, my + 120, mw, 44, fTitle,
                    Color.WHITE, Color.BLACK);
            drawCenteredOutlinedText(g, "Tiền mặt: $" + winner.getBalance() + "  •  Tài sản: "
                    + winner.getOwnedAssets().size() + " ô", mx, my + 190, mw, 36, fMed,
                    new Color(145, 235, 175), Color.BLACK);
        }

        // ---------------------------------------------------------------------
        // BOARD COORDINATES + 3D DRAWING HELPERS
        // ---------------------------------------------------------------------
        private Point getBoardCellCenter(int pos) {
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

        private void applyTransform(Graphics2D g, Hotspot h, Runnable action) {
            Graphics2D g2 = (Graphics2D) g.create();
            double cx = h.bounds.getCenterX();
            double cy = h.bounds.getCenterY();
            g2.translate(cx, cy);
            g2.scale(h.scale, h.scale);
            g2.translate(-cx, -cy);
            action.run();
            if (h.hover > 0.05f) {
                g2.setColor(new Color(255, 255, 255, (int) (45 * h.hover)));
                g2.setStroke(new BasicStroke(2.5f));
                g2.drawRoundRect((int) h.bounds.getX(), (int) h.bounds.getY(),
                        (int) h.bounds.getWidth(), (int) h.bounds.getHeight(), 16, 16);
            }
            g2.dispose();
        }

        private void drawButton3D(Graphics2D g, Hotspot h, String text, Color baseColor, boolean brightBorder) {
            applyTransform(g, h, () -> {
                int x = (int) h.bounds.getX(), y = (int) h.bounds.getY();
                int w = (int) h.bounds.getWidth(), height = (int) h.bounds.getHeight();
                g.setColor(new Color(0, 0, 0, 105));
                g.fillRoundRect(x + 2, y + 5, w - 4, height - 4, 16, 16);
                g.setPaint(new GradientPaint(x, y, baseColor.brighter(), x, y + height - 4, baseColor.darker()));
                g.fillRoundRect(x, y, w, height - 4, 16, 16);
                g.setColor(brightBorder ? new Color(255, 240, 165, 220) : new Color(130, 150, 175, 160));
                g.setStroke(new BasicStroke(brightBorder ? 2.2f : 1.5f));
                g.drawRoundRect(x, y, w, height - 4, 16, 16);
                Font f = (height >= 64) ? fTitle : (height >= 44 ? fMed : fSmall);
                while (f.getSize() > 12 && measureSmartWidth(g, f, text) > w - 18) {
                    f = uiFont(f.getStyle(), f.getSize() - 1);
                }
                drawCenteredOutlinedText(g, text, x, y, w, height - 4, f, Color.WHITE, Color.BLACK);
            });
        }

        private void drawRoundedGlassPanel(Graphics2D g, int x, int y, int w, int h, int arc, Color bg, Color border) {
            g.setColor(bg);
            g.fillRoundRect(x, y, w, h, arc, arc);
            g.setColor(border);
            g.setStroke(new BasicStroke(2f));
            g.drawRoundRect(x, y, w, h, arc, arc);
        }

        private void drawOutlinedText(Graphics2D g, String text, int x, int y, Font font, Color fill, Color stroke) {
            if (text == null) return;
            g.setFont(font);
            if (font.getSize() < 22) {
                Color shadow = new Color(stroke.getRed(), stroke.getGreen(), stroke.getBlue(), 200);
                g.setColor(shadow);
                drawSmartString(g, text, x + 1, y + 1, font);
                drawSmartString(g, text, x, y + 1, font);
            } else {
                g.setColor(stroke);
                drawSmartString(g, text, x - 1, y, font);
                drawSmartString(g, text, x + 1, y, font);
                drawSmartString(g, text, x, y - 1, font);
                drawSmartString(g, text, x, y + 1, font);
                g.setColor(new Color(0, 0, 0, 150));
                drawSmartString(g, text, x + 1, y + 2, font);
            }
            g.setColor(fill);
            drawSmartString(g, text, x, y, font);
        }

        private void drawCenteredOutlinedText(Graphics2D g, String text, int x, int y, int w, int h, Font font, Color fill, Color stroke) {
            if (text == null) return;
            g.setFont(font);
            FontMetrics fm = g.getFontMetrics();
            int tx = x + (w - measureSmartWidth(g, font, text)) / 2;
            int ty = y + (h - fm.getHeight()) / 2 + fm.getAscent();
            drawOutlinedText(g, text, tx, ty, font, fill, stroke);
        }
    }

    // =========================================================================
    // PROCEDURAL CLASSIC ILLUSTRATED CARD GENERATOR (32 CHANCE & CHEST CARDS)
    // =========================================================================
    static class CardArtGenerator {
        private static final int CARD_W = 360;
        private static final int CARD_H = 500;
        private static final Color CREAM_MINT = new Color(226, 242, 229);
        private static final Color INNER_CARD = new Color(246, 252, 247);
        private static final Color INK = new Color(22, 26, 30);

        static void ensureCardAssetsGenerated(File projectRoot, boolean force) {
            File cardsDir = new File(projectRoot, "card/assets");
            if (!cardsDir.exists()) cardsDir.mkdirs();

            if (!force && new File(cardsDir, "CH_09.png").exists() && new File(cardsDir, "CC_16.png").exists()) {
                return;
            }

            List<Card> allCards = new ArrayList<>();
            allCards.addAll(CardDeck.createChanceDeck().getInitialCards());
            allCards.addAll(CardDeck.createCommunityChestDeck().getInitialCards());

            for (Card card : allCards) {
                BufferedImage img = renderCardImage(card);
                savePng(img, new File(cardsDir, card.getId() + ".png"));
            }

            savePng(renderFallbackTemplate(CardType.CHANCE), new File(cardsDir, "card_template_chance.png"));
            savePng(renderFallbackTemplate(CardType.COMMUNITY_CHEST), new File(cardsDir, "card_template_chest.png"));
        }

        private static void savePng(BufferedImage img, File outFile) {
            try {
                ImageIO.write(img, "PNG", outFile);
            } catch (IOException e) {
                System.err.println("Card generation warning for " + outFile.getName() + ": " + e.getMessage());
            }
        }

        private static Graphics2D createHiResGraphics(BufferedImage img) {
            Graphics2D g = img.createGraphics();
            g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            g.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
            g.setRenderingHint(RenderingHints.KEY_FRACTIONALMETRICS, RenderingHints.VALUE_FRACTIONALMETRICS_ON);
            g.setRenderingHint(RenderingHints.KEY_RENDERING, RenderingHints.VALUE_RENDER_QUALITY);
            g.setRenderingHint(RenderingHints.KEY_STROKE_CONTROL, RenderingHints.VALUE_STROKE_PURE);
            return g;
        }

        private static BufferedImage renderCardImage(Card card) {
            BufferedImage img = new BufferedImage(CARD_W, CARD_H, BufferedImage.TYPE_INT_ARGB);
            Graphics2D g = createHiResGraphics(img);

            paintCardBaseFrame(g, card.getCardType(), card.getId(), card.getTitle());

            // Khu minh họa trung tâm (y = 138..328)
            g.setColor(INNER_CARD);
            g.fillRoundRect(20, 134, CARD_W - 40, 198, 16, 16);
            g.setColor(new Color(188, 212, 194));
            g.setStroke(new BasicStroke(2f));
            g.drawRoundRect(20, 134, CARD_W - 40, 198, 16, 16);

            drawCardIllustration(g, card.getId());

            // Hộp mô tả bên dưới (y = 342..452)
            g.setColor(new Color(252, 254, 250));
            g.fillRoundRect(20, 342, CARD_W - 40, 108, 14, 14);
            g.setColor(INK);
            g.setStroke(new BasicStroke(2.2f));
            g.drawRoundRect(20, 342, CARD_W - 40, 108, 14, 14);

            Font descFont = uiFont(Font.BOLD, 13);
            g.setFont(descFont);
            FontMetrics fm = g.getFontMetrics();
            List<String> lines = wrapText(card.getDescription(), fm, CARD_W - 64);
            int lineH = 19;
            int totalTextH = lines.size() * lineH;
            int startY = 342 + (108 - totalTextH) / 2 + fm.getAscent();
            g.setColor(INK);
            for (int i = 0; i < lines.size(); i++) {
                String line = lines.get(i);
                int lx = (CARD_W - fm.stringWidth(line)) / 2;
                g.drawString(line, lx, startY + i * lineH);
            }

            // Footer badge
            String footer = card.isKeptByPlayer() ? "GIỮ THẺ ĐẾN KHI CẦN" : "CỜ TỶ PHÚ VIỆT NAM";
            Color footCol = card.isKeptByPlayer() ? new Color(36, 135, 68) : new Color(92, 108, 96);
            Font footFont = uiFont(Font.BOLD, 11);
            g.setFont(footFont);
            FontMetrics ffm = g.getFontMetrics();
            g.setColor(footCol);
            g.drawString(footer, (CARD_W - ffm.stringWidth(footer)) / 2, 474);

            g.dispose();
            return img;
        }

        private static BufferedImage renderFallbackTemplate(CardType type) {
            BufferedImage img = new BufferedImage(CARD_W, CARD_H, BufferedImage.TYPE_INT_ARGB);
            Graphics2D g = createHiResGraphics(img);
            boolean chance = (type == CardType.CHANCE);
            paintCardBaseFrame(g, type, "", chance ? "RÚT THẺ CƠ HỘI" : "RÚT THẺ KHÍ VẬN");

            g.setColor(INNER_CARD);
            g.fillRoundRect(20, 134, CARD_W - 40, 316, 16, 16);
            g.setColor(new Color(188, 212, 194));
            g.setStroke(new BasicStroke(2f));
            g.drawRoundRect(20, 134, CARD_W - 40, 316, 16, 16);

            if (chance) {
                drawChanceQuestionMark(g, CARD_W / 2, 290);
            } else {
                drawChestIcon(g, CARD_W / 2, 290);
            }
            g.dispose();
            return img;
        }

        private static void paintCardBaseFrame(Graphics2D g, CardType type, String code, String title) {
            boolean isChance = (type == CardType.CHANCE);

            // Thân thẻ kem-xanh bạc hà cổ điển
            g.setColor(CREAM_MINT);
            g.fillRoundRect(4, 4, CARD_W - 8, CARD_H - 8, 28, 28);

            // Clip phần đầu header bo tròn phía trên
            Shape oldClip = g.getClip();
            g.setClip(new RoundRectangle2D.Double(4, 4, CARD_W - 8, CARD_H - 8, 28, 28));
            g.setPaint(isChance
                    ? new GradientPaint(0, 4, new Color(246, 136, 36), 0, 82, new Color(214, 96, 18))
                    : new GradientPaint(0, 4, new Color(248, 204, 42), 0, 82, new Color(218, 162, 18)));
            g.fillRect(4, 4, CARD_W - 8, 78);
            g.setClip(oldClip);

            // Đường phân cách & viền đen đậm ngoài thẻ
            g.setColor(INK);
            g.setStroke(new BasicStroke(4f));
            g.drawRoundRect(4, 4, CARD_W - 8, CARD_H - 8, 28, 28);
            g.drawLine(4, 82, CARD_W - 4, 82);

            // Tiêu đề loại thẻ (CƠ HỘI / KHÍ VẬN)
            String headerMain = isChance ? "CƠ HỘI" : "KHÍ VẬN";
            String headerSub = isChance ? "CHANCE" : "COMMUNITY CHEST";
            Color headFg = isChance ? Color.WHITE : INK;

            Font fMain = uiFont(Font.BOLD, 28);
            g.setFont(fMain);
            FontMetrics fmMain = g.getFontMetrics();
            int hx = (CARD_W - fmMain.stringWidth(headerMain)) / 2;
            if (isChance) {
                g.setColor(new Color(115, 42, 4));
                g.drawString(headerMain, hx + 1, 43);
            }
            g.setColor(headFg);
            g.drawString(headerMain, hx, 41);

            Font fSub = uiFont(Font.BOLD, 12);
            g.setFont(fSub);
            FontMetrics fmSub = g.getFontMetrics();
            g.setColor(isChance ? new Color(255, 238, 215) : new Color(65, 50, 12));
            g.drawString(headerSub, (CARD_W - fmSub.stringWidth(headerSub)) / 2, 63);

            if (code != null && !code.isEmpty()) {
                g.setColor(isChance ? new Color(150, 58, 8, 200) : new Color(145, 102, 8, 200));
                g.fillRoundRect(CARD_W - 72, 14, 54, 22, 10, 10);
                g.setFont(uiFont(Font.BOLD, 11));
                FontMetrics cfm = g.getFontMetrics();
                g.setColor(Color.WHITE);
                g.drawString(code, CARD_W - 72 + (54 - cfm.stringWidth(code)) / 2, 29);
            }

            // Tiêu đề thẻ tự co chữ cho vừa chiều ngang
            String titleUpper = (title != null ? title : "").toUpperCase();
            int fontSize = 18;
            Font tf = uiFont(Font.BOLD, fontSize);
            g.setFont(tf);
            while (g.getFontMetrics().stringWidth(titleUpper) > CARD_W - 36 && fontSize > 13) {
                fontSize--;
                tf = uiFont(Font.BOLD, fontSize);
                g.setFont(tf);
            }
            FontMetrics tfm = g.getFontMetrics();
            g.setColor(INK);
            g.drawString(titleUpper, (CARD_W - tfm.stringWidth(titleUpper)) / 2, 116);
        }

        static List<String> wrapText(String text, FontMetrics fm, int maxWidth) {
            List<String> lines = new ArrayList<>();
            if (text == null || text.isEmpty()) return lines;
            String[] words = text.split("\\s+");
            StringBuilder cur = new StringBuilder();
            for (String w : words) {
                if (cur.length() == 0) {
                    cur.append(w);
                } else if (fm.stringWidth(cur + " " + w) <= maxWidth) {
                    cur.append(' ').append(w);
                } else {
                    lines.add(cur.toString());
                    cur = new StringBuilder(w);
                }
            }
            if (cur.length() > 0) lines.add(cur.toString());
            return lines;
        }

        private static void drawCardIllustration(Graphics2D g, String id) {
            int cx = CARD_W / 2;
            int cy = 226;
            switch (id) {
                case "CH_01", "CC_01" -> drawGoBannerAndCash(g, cx, cy);
                case "CH_02" -> drawPropertyDeedMini(g, cx, cy, new Color(220, 40, 40), "#24", "NHA TRANG", false);
                case "CH_03" -> drawPropertyDeedMini(g, cx, cy, new Color(219, 60, 145), "#11", "HẢI PHÒNG", false);
                case "CH_04" -> drawUtilityPair(g, cx, cy);
                case "CH_05", "CH_06" -> drawSteamTrain(g, cx, cy, "2× TIỀN THUÊ");
                case "CH_07" -> drawSteamTrain(g, cx, cy, "GA LÀO CAI #5");
                case "CH_08" -> drawPropertyDeedMini(g, cx, cy, new Color(25, 95, 195), "#39", "HÀ NỘI", true);
                case "CH_09" -> drawBackStepsIllustration(g, cx, cy);
                case "CH_10", "CC_06" -> drawJailScene(g, cx, cy, false);
                case "CH_11", "CC_05" -> drawJailScene(g, cx, cy, true);
                case "CH_12" -> drawRepairBuildings(g, cx, cy, "$25", "$100");
                case "CH_13" -> drawTrafficFine(g, cx, cy);
                case "CH_14" -> drawBankBuilding(g, cx, cy, "+$50 CỔ TỨC", new Color(42, 168, 86));
                case "CH_15" -> drawLoanCoins(g, cx, cy, "+$150 ĐÁO HẠN");
                case "CH_16" -> drawChairmanGavel(g, cx, cy);
                case "CC_02" -> drawBankBuilding(g, cx, cy, "+$200 CHUYỂN NHẦM", new Color(42, 168, 86));
                case "CC_03" -> drawMedicalCross(g, cx, cy, "-$50 VIỆN PHÍ");
                case "CC_04" -> drawStockChart(g, cx, cy, "+$50 CỔ PHIẾU");
                case "CC_07" -> drawSavingsJar(g, cx, cy, "+$100 TIẾT KIỆM");
                case "CC_08" -> drawDocumentSeal(g, cx, cy, "+$20 HOÀN THUẾ", new Color(46, 165, 95));
                case "CC_09" -> drawBirthdayCake(g, cx, cy);
                case "CC_10" -> drawInsuranceShield(g, cx, cy, "+$100 BẢO HIỂM");
                case "CC_11" -> drawMedicalCross(g, cx, cy, "-$100 BỆNH VIỆN");
                case "CC_12" -> drawGraduationCap(g, cx, cy);
                case "CC_13" -> drawBriefcase(g, cx, cy, "+$25 TƯ VẤN");
                case "CC_14" -> drawRepairBuildings(g, cx, cy, "$40", "$115");
                case "CC_15" -> drawTrophyCup(g, cx, cy);
                case "CC_16" -> drawChestWithCoins(g, cx, cy, "+$100 THỪA KẾ");
                default -> drawChanceQuestionMark(g, cx, cy);
            }
        }

        private static void drawAmountTag(Graphics2D g, int cx, int y, String text, Color bg) {
            Font f = uiFont(Font.BOLD, 14);
            g.setFont(f);
            FontMetrics fm = g.getFontMetrics();
            int bw = Math.max(120, fm.stringWidth(text) + 32);
            int bh = 28;
            int bx = cx - bw / 2;
            g.setColor(bg);
            g.fillRoundRect(bx, y, bw, bh, 14, 14);
            g.setColor(INK);
            g.setStroke(new BasicStroke(2.4f));
            g.drawRoundRect(bx, y, bw, bh, 14, 14);
            g.setColor(Color.WHITE);
            g.drawString(text, cx - fm.stringWidth(text) / 2, y + 19);
        }

        private static void drawChanceQuestionMark(Graphics2D g, int cx, int cy) {
            g.setColor(new Color(245, 130, 35, 45));
            g.fillOval(cx - 64, cy - 64, 128, 128);
            Font f = uiFont(Font.BOLD, 108);
            g.setFont(f);
            FontMetrics fm = g.getFontMetrics();
            g.setColor(INK);
            g.drawString("?", cx - fm.stringWidth("?") / 2 + 3, cy + 38);
            g.setColor(new Color(225, 45, 35));
            g.drawString("?", cx - fm.stringWidth("?") / 2, cy + 35);
        }

        private static void drawChestIcon(Graphics2D g, int cx, int cy) {
            g.setColor(new Color(45, 110, 195));
            g.fillRoundRect(cx - 56, cy - 28, 112, 66, 12, 12);
            g.setColor(new Color(65, 145, 235));
            g.fillArc(cx - 56, cy - 58, 112, 62, 0, 180);
            g.setColor(INK);
            g.setStroke(new BasicStroke(3.2f));
            g.drawRoundRect(cx - 56, cy - 28, 112, 66, 12, 12);
            g.drawArc(cx - 56, cy - 58, 112, 62, 0, 180);
            g.setColor(new Color(248, 206, 48));
            g.fillRect(cx - 14, cy - 12, 28, 28);
            g.setColor(INK);
            g.drawRect(cx - 14, cy - 12, 28, 28);
            g.fillOval(cx - 4, cy - 3, 8, 10);
        }

        private static void drawGoBannerAndCash(Graphics2D g, int cx, int cy) {
            // Mũi tên GO đỏ cổ điển
            Polygon arrow = new Polygon();
            arrow.addPoint(cx - 88, cy - 24);
            arrow.addPoint(cx + 38, cy - 24);
            arrow.addPoint(cx + 38, cy - 42);
            arrow.addPoint(cx + 88, cy - 10);
            arrow.addPoint(cx + 38, cy + 22);
            arrow.addPoint(cx + 38, cy + 4);
            arrow.addPoint(cx - 88, cy + 4);
            g.setColor(new Color(220, 42, 36));
            g.fillPolygon(arrow);
            g.setColor(INK);
            g.setStroke(new BasicStroke(3f));
            g.drawPolygon(arrow);

            Font fg = uiFont(Font.BOLD, 24);
            g.setFont(fg);
            g.setColor(Color.WHITE);
            g.drawString("GO", cx - 44, cy - 1);

            drawAmountTag(g, cx, cy + 48, "+$200 LƯƠNG", new Color(36, 165, 78));
        }

        private static void drawPropertyDeedMini(Graphics2D g, int cx, int cy, Color headerCol, String code, String name, boolean crown) {
            int w = 110, h = 112;
            int x = cx - w / 2 - 14, y = cy - h / 2 - 10;

            g.setColor(Color.WHITE);
            g.fillRoundRect(x, y, w, h, 10, 10);
            g.setColor(headerCol);
            g.fillRect(x + 2, y + 2, w - 4, 28);
            g.setColor(INK);
            g.setStroke(new BasicStroke(2.8f));
            g.drawRoundRect(x, y, w, h, 10, 10);
            g.drawLine(x, y + 30, x + w, y + 30);

            g.setFont(uiFont(Font.BOLD, 12));
            FontMetrics fm = g.getFontMetrics();
            g.setColor(Color.WHITE);
            g.drawString(code, x + (w - fm.stringWidth(code)) / 2, y + 20);

            g.setFont(uiFont(Font.BOLD, 13));
            fm = g.getFontMetrics();
            g.setColor(INK);
            g.drawString(name, x + (w - fm.stringWidth(name)) / 2, y + 66);

            // Mũi tên tiến bên phải thẻ đất
            Polygon arr = new Polygon(
                    new int[]{x + w + 10, x + w + 32, x + w + 32, x + w + 54, x + w + 32, x + w + 32, x + w + 10},
                    new int[]{cy - 18, cy - 18, cy - 28, cy - 10, cy + 8, cy - 2, cy - 2}, 7);
            g.setColor(new Color(45, 175, 85));
            g.fillPolygon(arr);
            g.setColor(INK);
            g.drawPolygon(arr);

            if (crown) {
                g.setColor(new Color(248, 198, 34));
                Polygon cr = new Polygon(
                        new int[]{x + w / 2 - 22, x + w / 2 - 16, x + w / 2, x + w / 2 + 16, x + w / 2 + 22},
                        new int[]{y - 6, y - 22, y - 10, y - 22, y - 6}, 5);
                g.fillPolygon(cr);
                g.setColor(INK);
                g.drawPolygon(cr);
            }
            drawAmountTag(g, cx, cy + 56, "ĐI THẲNG TỚI " + code, new Color(46, 135, 205));
        }

        private static void drawUtilityPair(Graphics2D g, int cx, int cy) {
            // Bóng đèn điện trái
            g.setColor(new Color(252, 224, 65));
            g.fillOval(cx - 84, cy - 64, 58, 58);
            g.setColor(INK);
            g.setStroke(new BasicStroke(2.8f));
            g.drawOval(cx - 84, cy - 64, 58, 58);
            g.setColor(new Color(175, 185, 195));
            g.fillRect(cx - 67, cy - 8, 24, 14);
            g.setColor(INK);
            g.drawRect(cx - 67, cy - 8, 24, 14);

            // Giọt nước xanh phải
            Polygon drop = new Polygon(
                    new int[]{cx + 54, cx + 26, cx + 38, cx + 54, cx + 70, cx + 82},
                    new int[]{cy - 66, cy - 18, cy + 8, cy + 14, cy + 8, cy - 18}, 6);
            g.setColor(new Color(55, 168, 235));
            g.fillPolygon(drop);
            g.setColor(INK);
            g.drawPolygon(drop);

            drawAmountTag(g, cx, cy + 44, "ĐIỆN / NƯỚC • 10×", new Color(225, 135, 32));
        }

        private static void drawSteamTrain(Graphics2D g, int cx, int cy, String badge) {
            // Đường ray
            g.setColor(new Color(95, 82, 72));
            g.fillRect(cx - 105, cy + 20, 210, 8);
            // Đầu tàu hơi nước cổ điển
            g.setColor(new Color(40, 44, 52));
            g.fillRoundRect(cx - 72, cy - 34, 128, 46, 10, 10);
            g.fillRect(cx + 16, cy - 60, 42, 32);
            g.fillRect(cx - 56, cy - 58, 18, 26);
            // Khói tàu
            g.setColor(new Color(205, 218, 225));
            g.fillOval(cx - 66, cy - 82, 26, 20);
            g.fillOval(cx - 44, cy - 88, 28, 22);
            // Bánh xe
            g.setColor(new Color(215, 58, 46));
            for (int wx : new int[]{cx - 52, cx - 16, cx + 24, cx + 50}) {
                g.fillOval(wx - 12, cy + 2, 24, 24);
                g.setColor(INK);
                g.setStroke(new BasicStroke(2.4f));
                g.drawOval(wx - 12, cy + 2, 24, 24);
                g.setColor(new Color(215, 58, 46));
            }
            g.setColor(INK);
            g.drawRoundRect(cx - 72, cy - 34, 128, 46, 10, 10);

            drawAmountTag(g, cx, cy + 46, badge, new Color(55, 95, 155));
        }

        private static void drawBackStepsIllustration(Graphics2D g, int cx, int cy) {
            // 3 ô bàn cờ bậc thang ở bên dưới
            for (int i = 0; i < 3; i++) {
                int rx = cx - 96 + i * 68;
                int ry = cy - 4;
                g.setColor(new Color(235, 242, 236));
                g.fillRoundRect(rx, ry, 56, 40, 8, 8);
                g.setColor(INK);
                g.setStroke(new BasicStroke(2.6f));
                g.drawRoundRect(rx, ry, 56, 40, 8, 8);
                g.setFont(uiFont(Font.BOLD, 14));
                String step = "-" + (3 - i);
                FontMetrics fm = g.getFontMetrics();
                g.drawString(step, rx + (56 - fm.stringWidth(step)) / 2, ry + 26);
            }

            // Mũi tên lớn hướng sang trái (Đi lùi 3 ô)
            Polygon backArr = new Polygon(
                    new int[]{cx + 82, cx - 22, cx - 22, cx - 78, cx - 22, cx - 22, cx + 82},
                    new int[]{cy - 36, cy - 36, cy - 52, cy - 24, cy + 4, cy - 12, cy - 12}, 7);
            g.setColor(new Color(235, 88, 28));
            g.fillPolygon(backArr);
            g.setColor(INK);
            g.setStroke(new BasicStroke(2.8f));
            g.drawPolygon(backArr);

            drawAmountTag(g, cx, cy + 50, "<< LÙI 3 Ô <<", new Color(215, 72, 24));
        }

        private static void drawJailScene(Graphics2D g, int cx, int cy, boolean isFreeCard) {
            if (!isFreeCard) {
                g.setColor(new Color(215, 220, 226));
                g.fillRoundRect(cx - 66, cy - 62, 132, 92, 10, 10);
                g.setColor(new Color(75, 82, 92));
                for (int x = cx - 44; x <= cx + 44; x += 22) {
                    g.fillRect(x - 4, cy - 62, 8, 92);
                }
                g.setColor(INK);
                g.setStroke(new BasicStroke(3f));
                g.drawRoundRect(cx - 66, cy - 62, 132, 92, 10, 10);
                drawAmountTag(g, cx, cy + 46, "VÀO TÙ #10", new Color(215, 52, 46));
            } else {
                // Chìa khóa vàng mở cửa tự do
                g.setColor(new Color(248, 202, 42));
                g.fillOval(cx - 72, cy - 42, 46, 46);
                g.fillRect(cx - 28, cy - 26, 94, 16);
                g.fillRect(cx + 34, cy - 10, 12, 20);
                g.fillRect(cx + 54, cy - 10, 12, 26);
                g.setColor(INK);
                g.setStroke(new BasicStroke(2.8f));
                g.drawOval(cx - 72, cy - 42, 46, 46);
                g.drawRect(cx - 28, cy - 26, 94, 16);
                g.setColor(INNER_CARD);
                g.fillOval(cx - 57, cy - 27, 16, 16);
                drawAmountTag(g, cx, cy + 44, "RA TÙ MIỄN PHÍ", new Color(38, 165, 82));
            }
        }

        private static void drawRepairBuildings(Graphics2D g, int cx, int cy, String hFee, String ksFee) {
            // Nhà xanh bên trái + Khách sạn đỏ bên phải
            g.setColor(new Color(38, 168, 72));
            g.fillRect(cx - 86, cy - 26, 56, 44);
            Polygon roofH = new Polygon(new int[]{cx - 94, cx - 58, cx - 22}, new int[]{cy - 26, cy - 58, cy - 26}, 3);
            g.fillPolygon(roofH);
            g.setColor(INK);
            g.setStroke(new BasicStroke(2.6f));
            g.drawRect(cx - 86, cy - 26, 56, 44);
            g.drawPolygon(roofH);

            g.setColor(new Color(218, 46, 42));
            g.fillRect(cx + 24, cy - 36, 62, 54);
            Polygon roofK = new Polygon(new int[]{cx + 18, cx + 55, cx + 92}, new int[]{cy - 36, cy - 66, cy - 36}, 3);
            g.fillPolygon(roofK);
            g.setColor(INK);
            g.drawRect(cx + 24, cy - 36, 62, 54);
            g.drawPolygon(roofK);

            drawAmountTag(g, cx, cy + 42, "NHÀ -" + hFee + " • KS -" + ksFee, new Color(205, 82, 42));
        }

        private static void drawTrafficFine(Graphics2D g, int cx, int cy) {
            g.setColor(new Color(45, 50, 58));
            g.fillRoundRect(cx - 28, cy - 66, 56, 102, 14, 14);
            g.setColor(INK);
            g.drawRoundRect(cx - 28, cy - 66, 56, 102, 14, 14);
            g.setColor(new Color(235, 48, 42));
            g.fillOval(cx - 12, cy - 56, 24, 24);
            g.setColor(new Color(245, 195, 38));
            g.fillOval(cx - 12, cy - 26, 24, 24);
            g.setColor(new Color(48, 185, 82));
            g.fillOval(cx - 12, cy + 4, 24, 24);

            drawAmountTag(g, cx, cy + 48, "-$15 PHẠT TỐC ĐỘ", new Color(210, 52, 46));
        }

        private static void drawBankBuilding(Graphics2D g, int cx, int cy, String label, Color tagCol) {
            Polygon ped = new Polygon(new int[]{cx - 80, cx, cx + 80}, new int[]{cy - 34, cy - 72, cy - 34}, 3);
            g.setColor(new Color(238, 222, 178));
            g.fillPolygon(ped);
            g.fillRect(cx - 72, cy - 34, 144, 58);
            g.setColor(INK);
            g.setStroke(new BasicStroke(2.6f));
            g.drawPolygon(ped);
            g.drawRect(cx - 72, cy - 34, 144, 58);
            g.setColor(new Color(45, 128, 72));
            g.setFont(uiFont(Font.BOLD, 24));
            g.drawString("$", cx - 7, cy + 4);
            drawAmountTag(g, cx, cy + 44, label, tagCol);
        }

        private static void drawLoanCoins(Graphics2D g, int cx, int cy, String label) {
            for (int i = 0; i < 3; i++) {
                int dx = cx - 42 + i * 38;
                g.setColor(new Color(248, 198, 40));
                g.fillOval(dx - 24, cy - 34 - i * 8, 48, 48);
                g.setColor(INK);
                g.setStroke(new BasicStroke(2.6f));
                g.drawOval(dx - 24, cy - 34 - i * 8, 48, 48);
                g.setFont(uiFont(Font.BOLD, 22));
                g.drawString("$", dx - 6, cy - 2 - i * 8);
            }
            drawAmountTag(g, cx, cy + 44, label, new Color(42, 168, 86));
        }

        private static void drawChairmanGavel(Graphics2D g, int cx, int cy) {
            Graphics2D cg = (Graphics2D) g.create();
            cg.translate(cx, cy - 22);
            cg.rotate(-0.45);
            cg.setColor(new Color(148, 88, 42));
            cg.fillRoundRect(-48, -32, 64, 34, 10, 10);
            cg.fillRoundRect(-22, 0, 14, 72, 6, 6);
            cg.setColor(INK);
            cg.setStroke(new BasicStroke(2.6f));
            cg.drawRoundRect(-48, -32, 64, 34, 10, 10);
            cg.drawRoundRect(-22, 0, 14, 72, 6, 6);
            cg.dispose();
            drawAmountTag(g, cx, cy + 46, "TRẢ $50 / NGƯỜI", new Color(210, 78, 42));
        }

        private static void drawMedicalCross(Graphics2D g, int cx, int cy, String label) {
            g.setColor(Color.WHITE);
            g.fillRoundRect(cx - 56, cy - 58, 112, 86, 16, 16);
            g.setColor(INK);
            g.setStroke(new BasicStroke(2.8f));
            g.drawRoundRect(cx - 56, cy - 58, 112, 86, 16, 16);
            g.setColor(new Color(222, 42, 42));
            g.fillRect(cx - 12, cy - 42, 24, 54);
            g.fillRect(cx - 27, cy - 27, 54, 24);
            drawAmountTag(g, cx, cy + 44, label, new Color(210, 52, 46));
        }

        private static void drawStockChart(Graphics2D g, int cx, int cy, String label) {
            g.setColor(Color.WHITE);
            g.fillRoundRect(cx - 82, cy - 58, 164, 88, 12, 12);
            g.setColor(INK);
            g.setStroke(new BasicStroke(2.6f));
            g.drawRoundRect(cx - 82, cy - 58, 164, 88, 12, 12);
            g.setColor(new Color(38, 175, 82));
            g.setStroke(new BasicStroke(4.5f));
            g.drawPolyline(
                    new int[]{cx - 64, cx - 26, cx + 6, cx + 62},
                    new int[]{cy + 14, cy - 12, cy + 2, cy - 42}, 4);
            drawAmountTag(g, cx, cy + 44, label, new Color(38, 168, 82));
        }

        private static void drawSavingsJar(Graphics2D g, int cx, int cy, String label) {
            g.setColor(new Color(248, 198, 42));
            g.fillRoundRect(cx - 46, cy - 46, 92, 76, 22, 22);
            g.setColor(new Color(218, 52, 46));
            g.fillRect(cx - 46, cy - 16, 92, 16);
            g.setColor(INK);
            g.setStroke(new BasicStroke(2.8f));
            g.drawRoundRect(cx - 46, cy - 46, 92, 76, 22, 22);
            drawAmountTag(g, cx, cy + 44, label, new Color(42, 168, 86));
        }

        private static void drawDocumentSeal(Graphics2D g, int cx, int cy, String label, Color tagCol) {
            g.setColor(Color.WHITE);
            g.fillRoundRect(cx - 52, cy - 60, 104, 92, 10, 10);
            g.setColor(INK);
            g.drawRoundRect(cx - 52, cy - 60, 104, 92, 10, 10);
            g.setColor(new Color(45, 165, 88));
            g.fillOval(cx - 20, cy - 32, 40, 40);
            g.setColor(Color.WHITE);
            drawSmartString(g, "✓", cx - 7, cy - 5, uiFont(Font.BOLD, 20));
            drawAmountTag(g, cx, cy + 44, label, tagCol);
        }

        private static void drawBirthdayCake(Graphics2D g, int cx, int cy) {
            g.setColor(new Color(255, 192, 203));
            g.fillRoundRect(cx - 62, cy - 8, 124, 38, 10, 10);
            g.fillRoundRect(cx - 42, cy - 36, 84, 30, 8, 8);
            g.setColor(INK);
            g.drawRoundRect(cx - 62, cy - 8, 124, 38, 10, 10);
            g.drawRoundRect(cx - 42, cy - 36, 84, 30, 8, 8);
            for (int kx : new int[]{cx - 22, cx, cx + 22}) {
                g.setColor(new Color(65, 165, 235));
                g.fillRect(kx - 3, cy - 56, 6, 20);
                g.setColor(new Color(255, 185, 28));
                g.fillOval(kx - 5, cy - 68, 10, 14);
            }
            drawAmountTag(g, cx, cy + 44, "THU $10 / NGƯỜI", new Color(42, 168, 86));
        }

        private static void drawInsuranceShield(Graphics2D g, int cx, int cy, String label) {
            Polygon shield = new Polygon(
                    new int[]{cx - 52, cx + 52, cx + 44, cx, cx - 44},
                    new int[]{cy - 58, cy - 58, cy - 4, cy + 32, cy - 4}, 5);
            g.setColor(new Color(55, 145, 225));
            g.fillPolygon(shield);
            g.setColor(INK);
            g.drawPolygon(shield);
            g.setColor(Color.WHITE);
            g.setFont(uiFont(Font.BOLD, 30));
            g.drawString("$", cx - 9, cy - 6);
            drawAmountTag(g, cx, cy + 44, label, new Color(42, 168, 86));
        }

        private static void drawGraduationCap(Graphics2D g, int cx, int cy) {
            Polygon top = new Polygon(new int[]{cx, cx + 68, cx, cx - 68}, new int[]{cy - 64, cy - 38, cy - 12, cy - 38}, 4);
            g.setColor(new Color(42, 52, 74));
            g.fillPolygon(top);
            g.fillRect(cx - 34, cy - 26, 68, 28);
            g.setColor(new Color(248, 198, 40));
            g.drawLine(cx + 52, cy - 34, cx + 52, cy + 6);
            drawAmountTag(g, cx, cy + 44, "-$50 HỌC PHÍ", new Color(210, 52, 46));
        }

        private static void drawBriefcase(Graphics2D g, int cx, int cy, String label) {
            g.setColor(new Color(148, 92, 44));
            g.fillRoundRect(cx - 58, cy - 38, 116, 68, 12, 12);
            g.setColor(INK);
            g.drawRoundRect(cx - 58, cy - 38, 116, 68, 12, 12);
            g.drawRect(cx - 22, cy - 54, 44, 16);
            g.setColor(new Color(248, 205, 50));
            g.fillRect(cx - 10, cy - 12, 20, 14);
            drawAmountTag(g, cx, cy + 44, label, new Color(42, 168, 86));
        }

        private static void drawTrophyCup(Graphics2D g, int cx, int cy) {
            g.setColor(new Color(248, 198, 36));
            g.fillRoundRect(cx - 38, cy - 58, 76, 52, 18, 18);
            g.fillRect(cx - 10, cy - 8, 20, 22);
            g.fillRoundRect(cx - 32, cy + 12, 64, 14, 6, 6);
            g.setColor(INK);
            g.drawRoundRect(cx - 38, cy - 58, 76, 52, 18, 18);
            g.setFont(uiFont(Font.BOLD, 22));
            g.drawString("#2", cx - 13, cy - 24);
            drawAmountTag(g, cx, cy + 44, "+$10 GIẢI NHÌ", new Color(42, 168, 86));
        }

        private static void drawChestWithCoins(Graphics2D g, int cx, int cy, String label) {
            drawChestIcon(g, cx, cy - 8);
            drawAmountTag(g, cx, cy + 46, label, new Color(42, 168, 86));
        }
    }
}
