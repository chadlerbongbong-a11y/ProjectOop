package ProjectOop.ui;

import ProjectOop.GameController;
import ProjectOop.board.Board;
import ProjectOop.player.Player;
import ProjectOop.square.AssetSquare;

import java.awt.Color;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

/**
 * Trạng thái hiển thị thuần túy (ViewModel) cho tầng UI Swing.
 * Mọi trạng thái luật chơi thật được đọc trực tiếp từ {@link GameController}.
 */
public class UIViewState {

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

    /**
     * Thông tin hiển thị (tên, màu quân, kết quả lắc phân lượt) ánh xạ 1-1 tới {@link Player} của Core.
     */
    public static class PlayerProfile {
        public final int setupId;
        public String name;
        public int tokenIdx;

        public int orderDie1 = 1;
        public int orderDie2 = 1;
        public boolean orderRolled = false;
        public int orderRollingTicks = 0;

        public Player player;

        public PlayerProfile(int setupId, String name, int tokenIdx) {
            this.setupId = setupId;
            this.name = name;
            this.tokenIdx = tokenIdx;
        }

        public int orderTotal() {
            return orderDie1 + orderDie2;
        }
    }

    public Phase phase = Phase.SELECT_PLAYERS;
    public BoardSubState subState = BoardSubState.WAIT_ROLL;

    public int playerCount = 4;
    public final List<PlayerProfile> profiles = new ArrayList<>();
    public boolean turnOrderReady = false;
    public int autoStartCountdownTicks = 0;
    public final int autoStartMaxTicks = 105;

    private GameController gameController;
    public long tick = 0;

    // Hiệu ứng ném xúc xắc trên bàn cờ
    public int rollTicks = 0;
    public final int rollTotalTicks = 48;
    public int animDie1 = 1;
    public int animDie2 = 1;
    public int lastDie1 = 4;
    public int lastDie2 = 3;
    public boolean showExtraTurnSplash = false;

    // Hiệu ứng hiện điểm lớn
    public int splashTicks = 0;
    public final int splashTotalTicks = 56;

    // Hiệu ứng quân cờ nhảy từng ô
    public int hopStepsRemaining = 0;
    public int hopFromPos = 0;
    public int hopToPos = 0;
    public int hopProgressTicks = 0;
    public final int hopTicksPerStep = 12;
    public int landedFlashPos = -1;
    public int landedFlashTicks = 0;

    // Modal & Banner thông báo
    public BoardSubState returnSubState = BoardSubState.WAIT_ROLL;
    public int selectedBuildLevel = 0;
    public String eventTitle = "";
    public String eventSubtitle = "";
    public String eventDetail = "";
    public String eventImage = null;
    public Color eventAccent = new Color(245, 185, 55);
    public boolean pendingPostModalRedirect = false;
    public boolean autoEndTurnAfterModal = false;

    // Modal Quản lý tài sản cá nhân
    public int manageSelectedIdx = 0;
    public int managePage = 0;
    public String manageFeedback = "";

    // Modal Xem tất cả tài sản
    public int viewFilterPlayerIdx = -1;
    public int viewPage = 0;

    // Modal Giao dịch (Draft)
    public int tradePartnerSlotIdx = -1;
    public int tradeOfferedCash = 0;
    public int tradeRequestedCash = 0;
    public int tradeOfferedTickets = 0;
    public int tradeRequestedTickets = 0;
    public final Set<AssetSquare> tradeOfferedAssets = new HashSet<>();
    public final Set<AssetSquare> tradeRequestedAssets = new HashSet<>();
    public int tradePageLeft = 0;
    public int tradePageRight = 0;
    public boolean tradeAwaitingConfirm = false;
    public String tradeFeedback = "";

    public String boardNotice = "";
    public int boardNoticeTicks = 0;
    public boolean passedGoThisTurn = false;
    public int passGoRewardThisTurn = 0;
    public int passGoFlashTicks = 0;

    public final List<String> logs = new ArrayList<>();

    public GameController getGameController() {
        return gameController;
    }

    public void setGameController(GameController gameController) {
        this.gameController = gameController;
    }

    public Board getBoard() {
        return gameController != null ? gameController.getBoard() : null;
    }

    public Player getCurrentPlayer() {
        return gameController != null ? gameController.getCurrentPlayer() : null;
    }

    public int getTurnNumber() {
        return gameController != null ? gameController.getTurnNumber() : 1;
    }

    public Player getWinner() {
        return gameController != null ? gameController.getWinner() : null;
    }

    public int getActivePlayerCount() {
        return gameController != null ? gameController.getActivePlayers().size() : 0;
    }

    public PlayerProfile getActiveProfile() {
        Player current = getCurrentPlayer();
        PlayerProfile matched = findProfile(current);
        if (matched != null) return matched;
        return profiles.isEmpty() ? null : profiles.get(0);
    }

    public int getActiveProfileIndex() {
        PlayerProfile active = getActiveProfile();
        return active != null ? profiles.indexOf(active) : -1;
    }

    public PlayerProfile findProfile(Player p) {
        if (p == null) return null;
        for (PlayerProfile prof : profiles) {
            if (prof.player == p) return prof;
        }
        return null;
    }

    public void showBoardNotice(String msg) {
        this.boardNotice = msg;
        this.boardNoticeTicks = 180;
    }

    public void addLog(String msg) {
        logs.add(0, msg);
        if (logs.size() > 7) logs.remove(logs.size() - 1);
    }
}
