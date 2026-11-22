package ProjectOop.ui;

import ProjectOop.GameController;
import ProjectOop.player.Player;
import ProjectOop.ui.UIViewState.BoardSubState;
import ProjectOop.ui.UIViewState.Phase;
import ProjectOop.ui.UIViewState.PlayerProfile;

import javax.swing.JOptionPane;
import java.awt.Component;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

/**
 * Điều phối Giai đoạn 1 (Chọn người chơi) và Giai đoạn 2 (Tung xúc xắc phân định lượt đi).
 */
public final class SetupController {

    private static final String[] DEFAULT_NAMES = {"Minh", "Hương", "Tuấn", "Lan", "Hoàng", "Ngọc"};

    private final UIViewState state;
    private final Runnable notifyHotspots;

    public SetupController(UIViewState state, Runnable notifyHotspots) {
        this.state = state;
        this.notifyHotspots = notifyHotspots;
    }

    public void resetSetupPlayers(int count) {
        state.playerCount = count;
        state.profiles.clear();
        for (int i = 0; i < count; i++) {
            state.profiles.add(new PlayerProfile(i + 1, DEFAULT_NAMES[i], i));
        }
        state.turnOrderReady = false;
        state.autoStartCountdownTicks = 0;
        state.setGameController(null);
        state.logs.clear();
        notifyHotspots.run();
    }

    public void renamePlayer(int idx, Component parent) {
        if (idx < 0 || idx >= state.profiles.size()) return;
        PlayerProfile p = state.profiles.get(idx);
        String name = JOptionPane.showInputDialog(parent, "Nhập tên Người chơi " + p.setupId + ":", p.name);
        if (name != null && !name.trim().isEmpty()) {
            p.name = name.trim();
        }
    }

    public void cyclePlayerToken(int idx) {
        if (idx < 0 || idx >= state.profiles.size()) return;
        PlayerProfile p = state.profiles.get(idx);
        p.tokenIdx = (p.tokenIdx + 1) % AssetLoader.TOKEN_FILES.length;
    }

    public void cycleActivePlayerToken() {
        PlayerProfile active = state.getActiveProfile();
        if (active != null) {
            active.tokenIdx = (active.tokenIdx + 1) % AssetLoader.TOKEN_FILES.length;
        }
    }

    public void goToRollTurnOrder() {
        for (PlayerProfile p : state.profiles) {
            p.orderRolled = false;
            p.orderRollingTicks = 0;
        }
        state.turnOrderReady = false;
        state.autoStartCountdownTicks = 0;
        state.phase = Phase.ROLL_TURN_ORDER;
        notifyHotspots.run();
    }

    public void backToSelectPlayers() {
        state.phase = Phase.SELECT_PLAYERS;
        notifyHotspots.run();
    }

    public void rollOrderForSlot(int idx) {
        if (idx < 0 || idx >= state.profiles.size()) return;
        PlayerProfile p = state.profiles.get(idx);
        if (!state.turnOrderReady && !p.orderRolled && p.orderRollingTicks == 0) {
            p.orderRollingTicks = 34;
        }
    }

    public boolean allPlayersRolledOrder() {
        for (PlayerProfile slot : state.profiles) {
            if (!slot.orderRolled || slot.orderRollingTicks > 0) return false;
        }
        return true;
    }

    public void sortProfilesByRollOrder() {
        state.profiles.sort((a, b) -> {
            int cmp = Integer.compare(b.orderTotal(), a.orderTotal());
            if (cmp != 0) return cmp;
            return Integer.compare(b.orderDie1, a.orderDie1);
        });
    }

    private void ensureUniqueOrderRoll(PlayerProfile rolledSlot) {
        Set<Integer> used = new HashSet<>();
        for (PlayerProfile other : state.profiles) {
            if (other != rolledSlot && other.orderRolled) {
                used.add(other.orderTotal());
            }
        }
        int safety = 0;
        while (used.contains(rolledSlot.orderTotal()) && safety++ < 40) {
            int[] rolled = GameController.rollTurnOrderDice();
            rolledSlot.orderDie1 = rolled[0];
            rolledSlot.orderDie2 = rolled[1];
        }
    }

    public void triggerTurnOrderRollAll() {
        if (allPlayersRolledOrder()) {
            if (!state.turnOrderReady) {
                sortProfilesByRollOrder();
                state.turnOrderReady = true;
            }
            enterBoardWithRealGame();
            return;
        }
        for (int i = 0; i < state.profiles.size(); i++) {
            PlayerProfile slot = state.profiles.get(i);
            if (!slot.orderRolled && slot.orderRollingTicks == 0) {
                slot.orderRollingTicks = 34 + i * 7;
            }
        }
    }

    public void tickTurnOrderPhase() {
        for (PlayerProfile slot : state.profiles) {
            if (slot.orderRollingTicks > 0) {
                slot.orderRollingTicks--;
                if (slot.orderRollingTicks % 3 == 0) {
                    int[] rolled = GameController.rollTurnOrderDice();
                    slot.orderDie1 = rolled[0];
                    slot.orderDie2 = rolled[1];
                }
                if (slot.orderRollingTicks == 0) {
                    slot.orderRolled = true;
                    ensureUniqueOrderRoll(slot);
                }
            }
        }
        if (!state.turnOrderReady && allPlayersRolledOrder()) {
            sortProfilesByRollOrder();
            state.turnOrderReady = true;
            state.autoStartCountdownTicks = state.autoStartMaxTicks;
            notifyHotspots.run();
        }
        if (state.turnOrderReady && state.autoStartCountdownTicks > 0) {
            state.autoStartCountdownTicks--;
            if (state.autoStartCountdownTicks == 0) {
                enterBoardWithRealGame();
            }
        }
    }

    /**
     * Khởi tạo {@link GameController} duy nhất của ván chơi theo đúng thứ tự người chơi đã phân định.
     */
    public void initRealGameController() {
        List<String> orderedNames = new ArrayList<>();
        for (PlayerProfile prof : state.profiles) {
            orderedNames.add(prof.name);
        }
        GameController gc = new GameController(orderedNames, false);
        List<Player> domainPlayers = gc.getPlayers();
        for (int i = 0; i < state.profiles.size() && i < domainPlayers.size(); i++) {
            state.profiles.get(i).player = domainPlayers.get(i);
        }
        state.setGameController(gc);

        state.subState = BoardSubState.WAIT_ROLL;
        state.returnSubState = BoardSubState.WAIT_ROLL;
        state.showExtraTurnSplash = false;
        state.pendingPostModalRedirect = false;
        state.autoEndTurnAfterModal = false;
        state.tradeAwaitingConfirm = false;
        state.boardNotice = "";
        state.boardNoticeTicks = 0;
        state.passedGoThisTurn = false;
        state.passGoRewardThisTurn = 0;
        state.passGoFlashTicks = 0;
        state.logs.clear();
        state.addLog("Khởi tạo Board (40 ô) & " + state.profiles.size() + " Player ($" + GameController.STARTING_BALANCE + ")");
        if (!state.profiles.isEmpty()) {
            state.addLog("Đi đầu theo xúc xắc: #1 " + state.profiles.get(0).name);
        }
    }

    public void enterBoardWithRealGame() {
        initRealGameController();
        state.phase = Phase.BOARD_PLAY;
        notifyHotspots.run();
    }
}
