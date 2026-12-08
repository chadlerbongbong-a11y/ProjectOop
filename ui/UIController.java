package ProjectOop.ui;

import ProjectOop.GameController;
import ProjectOop.GameController.ActionResult;
import ProjectOop.GameController.DiceRollPreview;
import ProjectOop.GameController.RollOutcome;
import ProjectOop.GameController.SquareOutcome;
import ProjectOop.player.Player;
import ProjectOop.square.AssetSquare;
import ProjectOop.square.JailSquare;
import ProjectOop.square.PropertySquare;
import ProjectOop.square.Square;
import ProjectOop.trade.TradeOffer;
import ProjectOop.trade.TradeValidationResult;
import ProjectOop.ui.UIViewState.BoardSubState;
import ProjectOop.ui.UIViewState.Phase;

import java.awt.Component;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.ThreadLocalRandom;

/**
 * Cầu nối điều phối tầng UI (MVC UI-Controller): tiếp nhận thao tác từ View,
 * chạy animation hiển thị và ủy quyền toàn bộ luật chơi sang {@link GameController}.
 */
public final class UIController {

    private final UIViewState state;
    private final SetupController setupController;
    private final OutcomePresenter outcomePresenter;
    private Runnable onHotspotsDirty;

    public UIController(UIViewState state, AssetLoader assets, Runnable onHotspotsDirty) {
        this.state = state;
        this.onHotspotsDirty = onHotspotsDirty;
        this.outcomePresenter = new OutcomePresenter(state, assets);
        this.setupController = new SetupController(state, this::notifyHotspotsChanged);
        this.setupController.resetSetupPlayers(4);
        this.setupController.initRealGameController();
    }

    public void setOnHotspotsDirty(Runnable onHotspotsDirty) {
        this.onHotspotsDirty = onHotspotsDirty;
    }

    private void notifyHotspotsChanged() {
        if (onHotspotsDirty != null) {
            onHotspotsDirty.run();
        }
    }

    public UIViewState getState() {
        return state;
    }

    // =========================================================================
    // PHASE 1 & 2 DELEGATES (SETUP & PHÂN LƯỢT)
    // =========================================================================

    public void resetSetupPlayers(int count)            { setupController.resetSetupPlayers(count); }
    public void renamePlayer(int idx, Component parent) { setupController.renamePlayer(idx, parent); }
    public void cyclePlayerToken(int idx)               { setupController.cyclePlayerToken(idx); }
    public void cycleActivePlayerToken()                { setupController.cycleActivePlayerToken(); }
    public void goToRollTurnOrder()                     { setupController.goToRollTurnOrder(); }
    public void backToSelectPlayers()                   { setupController.backToSelectPlayers(); }
    public void rollOrderForSlot(int idx)               { setupController.rollOrderForSlot(idx); }
    public boolean allPlayersRolledOrder()              { return setupController.allPlayersRolledOrder(); }
    public void sortProfilesByRollOrder()               { setupController.sortProfilesByRollOrder(); }
    public void triggerTurnOrderRollAll()               { setupController.triggerTurnOrderRollAll(); }
    public void initRealGameController()                { setupController.initRealGameController(); }
    public void enterBoardWithRealGame()                { setupController.enterBoardWithRealGame(); }

    // =========================================================================
    // 60 FPS ANIMATION TICK
    // =========================================================================

    public void tickAnimations() {
        state.tick++;
        if (state.landedFlashTicks > 0) state.landedFlashTicks--;
        if (state.passGoFlashTicks > 0) state.passGoFlashTicks--;
        if (state.boardNoticeTicks > 0
                && (state.subState == BoardSubState.WAIT_ROLL || state.subState == BoardSubState.WAIT_END_TURN)) {
            state.boardNoticeTicks--;
        }

        if (state.phase == Phase.ROLL_TURN_ORDER) {
            setupController.tickTurnOrderPhase();
        } else if (state.phase == Phase.BOARD_PLAY) {
            tickBoardPlayPhase();
        }
    }

    private void tickBoardPlayPhase() {
        if (state.subState == BoardSubState.ROLLING_DICE) {
            state.rollTicks++;
            if (state.rollTicks < state.rollTotalTicks - 8) {
                int freq = (state.rollTicks < 22) ? 3 : 6;
                if (state.rollTicks % freq == 0) {
                    state.animDie1 = ThreadLocalRandom.current().nextInt(1, 7);
                    state.animDie2 = ThreadLocalRandom.current().nextInt(1, 7);
                }
            } else {
                state.animDie1 = state.lastDie1;
                state.animDie2 = state.lastDie2;
            }
            if (state.rollTicks >= state.rollTotalTicks) {
                state.subState = BoardSubState.SCORE_SPLASH;
                state.splashTicks = 0;
                notifyHotspotsChanged();
            }
        } else if (state.subState == BoardSubState.SCORE_SPLASH) {
            state.splashTicks++;
            if (state.splashTicks >= state.splashTotalTicks) {
                onScoreSplashFinished();
            }
        } else if (state.subState == BoardSubState.HOPPING) {
            state.hopProgressTicks++;
            if (state.hopProgressTicks >= state.hopTicksPerStep) {
                GameController gc = state.getGameController();
                boolean passedGo = gc.advanceCurrentPlayerOneStep();
                Player activeP = gc.getCurrentPlayer();
                state.landedFlashPos = activeP.getPosition();
                state.landedFlashTicks = 14;

                if (passedGo) {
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
                    resolveLandedSquare();
                }
            }
        }
    }

    // =========================================================================
    // BOARD GAMEPLAY ACTIONS -> ỦY QUYỀN HOÀN TOÀN SANG GAMECONTROLLER
    // =========================================================================

    public void onPayJailBail() {
        if (state.subState != BoardSubState.WAIT_ROLL) return;
        GameController gc = state.getGameController();
        if (gc == null || gc.isGameOver()) return;
        Player activeP = gc.getCurrentPlayer();
        if (activeP == null || activeP.isBankrupt()) return;
        ActionResult res = gc.payJailBail();
        if (res.success()) {
            state.addLog("💸 " + activeP.getName() + " nộp $" + JailSquare.BAIL_AMOUNT + " ra tù trước khi tung.");
            state.showBoardNotice("💸 " + activeP.getName() + " nộp $" + JailSquare.BAIL_AMOUNT + " ra tù & tung xúc xắc!");
            onRollDiceClicked();
        } else {
            state.showBoardNotice("❌ " + res.message());
        }
    }

    public void onUseJailCard() {
        if (state.subState != BoardSubState.WAIT_ROLL) return;
        GameController gc = state.getGameController();
        if (gc == null || gc.isGameOver()) return;
        Player activeP = gc.getCurrentPlayer();
        if (activeP == null || activeP.isBankrupt()) return;
        ActionResult res = gc.useJailFreeCard();
        if (res.success()) {
            state.addLog("★ " + activeP.getName() + " dùng Thẻ Ra Tù miễn phí trước khi tung.");
            state.showBoardNotice("★ " + activeP.getName() + " dùng Thẻ Ra Tù & tung xúc xắc!");
            onRollDiceClicked();
        } else {
            state.showBoardNotice("❌ " + res.message());
        }
    }

    public void onRollDiceClicked() {
        if (state.subState != BoardSubState.WAIT_ROLL) return;
        GameController gc = state.getGameController();
        if (gc == null || gc.isGameOver()) return;
        Player activeP = gc.getCurrentPlayer();
        if (activeP == null || activeP.isBankrupt()) return;
        state.autoEndTurnAfterModal = false;
        state.passedGoThisTurn = false;
        state.passGoRewardThisTurn = 0;

        DiceRollPreview preview = gc.rollDiceForTurn();
        state.lastDie1 = preview.die1();
        state.lastDie2 = preview.die2();
        state.showExtraTurnSplash = preview.showExtraTurnBadge();
        state.rollTicks = 0;
        state.subState = BoardSubState.ROLLING_DICE;
        notifyHotspotsChanged();
    }

    public void onScoreSplashFinished() {
        RollOutcome out = state.getGameController().resolveRolledDice();
        boolean shouldHop = outcomePresenter.presentRollOutcome(out);
        if (shouldHop) {
            startHopping(out.player().getPosition(), out.steps());
        } else {
            notifyHotspotsChanged();
        }
    }

    private void startHopping(int startPos, int steps) {
        state.hopStepsRemaining = steps;
        state.hopFromPos = startPos;
        state.hopToPos = (startPos + 1) % 40;
        state.hopProgressTicks = 0;
        state.subState = BoardSubState.HOPPING;
        notifyHotspotsChanged();
    }

    public void resolveLandedSquare() {
        SquareOutcome out = state.getGameController().resolveCurrentSquare();
        outcomePresenter.presentSquareOutcome(out);
        notifyHotspotsChanged();
    }

    public void onConfirmBuyOrUpgrade() {
        GameController gc = state.getGameController();
        Player activeP = gc.getCurrentPlayer();
        Square sq = gc.getBoard().getSquare(activeP.getPosition());
        if (!(sq instanceof AssetSquare asset)) {
            return;
        }

        if (asset.getOwner() == null) {
            ActionResult res = gc.buyAsset(asset);
            if (!res.success()) {
                state.showBoardNotice("❌ " + res.message());
                return;
            }
            String icon = (asset instanceof PropertySquare) ? "🏠 " : "🏢 ";
            state.addLog(icon + res.message());
            state.showBoardNotice(icon + res.message());
        } else if (sq instanceof PropertySquare prop && prop.getOwner() == activeP) {
            ActionResult res = gc.upgradeProperty(prop);
            if (!res.success()) {
                state.showBoardNotice("⚠️ " + res.message());
                return;
            }
            String msg = "🏗️ " + activeP.getName() + " nâng " + prop.getName() + " -> " + UIRenderer.formatPropertyLevelShort(prop);
            state.addLog(msg);
            state.showBoardNotice(msg);
        }
        onFinishModal();
    }

    public void onFinishModal() {
        GameController gc = state.getGameController();
        if (gc != null && gc.checkWinCondition()) {
            state.pendingPostModalRedirect = false;
            state.autoEndTurnAfterModal = false;
            state.subState = BoardSubState.MODAL_GAME_OVER;
            notifyHotspotsChanged();
            return;
        }

        if (state.pendingPostModalRedirect) {
            state.pendingPostModalRedirect = false;
            resolveLandedSquare();
            return;
        }

        if (gc == null) return;
        Player activeP = gc.getCurrentPlayer();
        if (activeP == null || activeP.isBankrupt() || state.autoEndTurnAfterModal) {
            state.autoEndTurnAfterModal = false;
            onEndTurn();
            return;
        }

        if (gc.canRollAgain()) {
            state.subState = BoardSubState.WAIT_ROLL;
            state.showBoardNotice("⚡ " + activeP.getName() + " ĐỔ ĐÔI! Bạn được tung xúc xắc thêm 1 lần nữa!");
            notifyHotspotsChanged();
            return;
        }

        state.subState = BoardSubState.WAIT_END_TURN;
        notifyHotspotsChanged();
    }

    public boolean canEndTurn() {
        GameController gc = state.getGameController();
        return state.subState == BoardSubState.WAIT_END_TURN && gc != null && gc.hasCompletedRollThisTurn();
    }

    public void onEndTurn() {
        GameController gc = state.getGameController();
        gc.endTurn();
        if (gc.isGameOver()) {
            state.subState = BoardSubState.MODAL_GAME_OVER;
            notifyHotspotsChanged();
            return;
        }
        state.showExtraTurnSplash = false;
        state.autoEndTurnAfterModal = false;
        state.pendingPostModalRedirect = false;
        state.tradeAwaitingConfirm = false;
        state.boardNotice = "";
        state.boardNoticeTicks = 0;
        state.passedGoThisTurn = false;
        state.passGoRewardThisTurn = 0;
        state.passGoFlashTicks = 0;
        state.subState = BoardSubState.WAIT_ROLL;
        notifyHotspotsChanged();
    }

    // =========================================================================
    // DOCK MODALS: QUẢN LÝ TÀI SẢN, XEM TÀI SẢN, GIAO DỊCH (TRADE)
    // =========================================================================

    public void openManageAssetsModal() {
        state.returnSubState = state.subState;
        state.manageSelectedIdx = 0;
        state.managePage = 0;
        state.manageFeedback = "";
        state.subState = BoardSubState.MODAL_MANAGE_MY_ASSETS;
        notifyHotspotsChanged();
    }

    public void onManageUpgrade(PropertySquare prop) {
        ActionResult res = state.getGameController().upgradeProperty(prop);
        if (res.success()) {
            state.manageFeedback = "✅ Nâng \"" + prop.getName() + "\" lên "
                    + UIRenderer.formatPropertyLevelFull(prop) + " (-$" + prop.getHouseCost() + ")";
            state.addLog("🏗️ " + state.getCurrentPlayer().getName() + " nâng " + prop.getName()
                    + " -> " + UIRenderer.formatPropertyLevelShort(prop));
        } else {
            state.manageFeedback = "❌ " + res.message();
        }
        notifyHotspotsChanged();
    }

    public void onManageSellHouse(PropertySquare prop) {
        ActionResult res = state.getGameController().sellHouse(prop);
        if (res.success()) {
            state.manageFeedback = "▼ Bán bớt nhà tại \"" + prop.getName() + "\" -> "
                    + UIRenderer.formatPropertyLevelShort(prop) + " (+$" + prop.getSellHouseRefund() + ")";
        } else {
            state.manageFeedback = "❌ " + res.message();
        }
        notifyHotspotsChanged();
    }

    public void onManageToggleMortgage(AssetSquare asset) {
        GameController gc = state.getGameController();
        if (asset.isMortgaged()) {
            ActionResult res = gc.unmortgageAsset(asset);
            state.manageFeedback = (res.success() ? "✅ " : "❌ ") + res.message();
        } else {
            ActionResult res = gc.mortgageAsset(asset);
            state.manageFeedback = (res.success() ? "◆ " : "❌ ") + res.message();
        }
        notifyHotspotsChanged();
    }

    public void openViewAllAssetsModal(int playerIdx) {
        state.returnSubState = state.subState;
        state.viewFilterPlayerIdx = playerIdx;
        state.viewPage = 0;
        state.subState = BoardSubState.MODAL_VIEW_ALL_ASSETS;
        notifyHotspotsChanged();
    }

    public List<AssetSquare> getFilteredDeedsForView() {
        if (state.viewFilterPlayerIdx >= 0 && state.viewFilterPlayerIdx < state.playerCount) {
            Player target = state.profiles.get(state.viewFilterPlayerIdx).player;
            return target != null ? new ArrayList<>(target.getOwnedAssets()) : new ArrayList<>();
        }
        List<AssetSquare> owned = new ArrayList<>();
        List<AssetSquare> unowned = new ArrayList<>();
        for (int pos = 0; pos < 40; pos++) {
            Square sq = state.getBoard().getSquare(pos);
            if (sq instanceof AssetSquare asset) {
                if (asset.getOwner() != null) owned.add(asset);
                else unowned.add(asset);
            }
        }
        owned.addAll(unowned);
        return owned;
    }

    public void openTradeModal() {
        state.returnSubState = state.subState;
        resetTradeDraft();
        state.subState = BoardSubState.MODAL_TRADE;
        notifyHotspotsChanged();
    }

    public void resetTradeDraft() {
        state.tradeOfferedCash = 0;
        state.tradeRequestedCash = 0;
        state.tradeOfferedTickets = 0;
        state.tradeRequestedTickets = 0;
        state.tradeOfferedAssets.clear();
        state.tradeRequestedAssets.clear();
        state.tradeFeedback = "";
        state.tradePageLeft = 0;
        state.tradePageRight = 0;
        state.tradeAwaitingConfirm = false;
        state.tradePartnerSlotIdx = -1;
        int activeIdx = state.getActiveProfileIndex();
        for (int i = 0; i < state.profiles.size(); i++) {
            Player p = state.profiles.get(i).player;
            if (i != activeIdx && p != null && !p.isBankrupt()) {
                state.tradePartnerSlotIdx = i;
                break;
            }
        }
    }

    public Player getSelectedTradePartner() {
        int activeIdx = state.getActiveProfileIndex();
        if (state.tradePartnerSlotIdx < 0 || state.tradePartnerSlotIdx >= state.profiles.size()
                || state.tradePartnerSlotIdx == activeIdx) {
            return null;
        }
        Player p = state.profiles.get(state.tradePartnerSlotIdx).player;
        return (p != null && !p.isBankrupt()) ? p : null;
    }

    public boolean isAssetTradable(Player owner, AssetSquare asset) {
        return state.getGameController().isAssetTradable(owner, asset);
    }

    public TradeOffer buildCurrentTradeOffer() {
        return new TradeOffer(
                state.getCurrentPlayer(),
                getSelectedTradePartner(),
                state.tradeOfferedCash,
                new ArrayList<>(state.tradeOfferedAssets),
                state.tradeOfferedTickets,
                state.tradeRequestedCash,
                new ArrayList<>(state.tradeRequestedAssets),
                state.tradeRequestedTickets
        );
    }

    public TradeValidationResult validateCurrentTrade() {
        Player receiver = getSelectedTradePartner();
        if (receiver == null) {
            return TradeValidationResult.fail("Chưa có đối tác hợp lệ để giao dịch.");
        }
        return state.getGameController().validateTrade(buildCurrentTradeOffer());
    }

    public void onSendTradeOffer() {
        TradeValidationResult res = validateCurrentTrade();
        if (!res.isValid()) {
            state.tradeFeedback = "❌ " + res.getErrorMessage();
            notifyHotspotsChanged();
            return;
        }
        state.tradeFeedback = "";
        state.tradeAwaitingConfirm = true;
        notifyHotspotsChanged();
    }

    public void onAcceptTradeOffer() {
        TradeOffer finalOffer = buildCurrentTradeOffer();
        ActionResult res = state.getGameController().executeTrade(finalOffer);
        if (res.success()) {
            String msg = "🎉 " + res.message();
            state.addLog(msg);
            state.showBoardNotice(msg);
            state.tradeAwaitingConfirm = false;
            state.subState = state.returnSubState;
        } else {
            state.tradeAwaitingConfirm = false;
            state.tradeFeedback = "❌ " + res.message();
        }
        notifyHotspotsChanged();
    }

    public void onDeclineTradeOffer() {
        Player sender = state.getCurrentPlayer();
        Player receiver = getSelectedTradePartner();
        String msg = "👋 " + (receiver != null ? receiver.getName() : "Đối tác")
                + " đã từ chối lời đề nghị giao dịch của " + sender.getName() + ".";
        state.addLog(msg);
        state.showBoardNotice(msg);
        state.tradeAwaitingConfirm = false;
        state.subState = state.returnSubState;
        notifyHotspotsChanged();
    }

    public void closeCurrentDockModal() {
        state.tradeAwaitingConfirm = false;
        state.subState = state.returnSubState;
        notifyHotspotsChanged();
    }
}
