package ProjectOop;

import ProjectOop.board.Board;
import ProjectOop.card.Card;
import ProjectOop.card.CardDeck;
import ProjectOop.dice.Dice;
import ProjectOop.player.Player;
import ProjectOop.square.*;
import ProjectOop.trade.*;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Scanner;

/**
 * Trung tâm điều phối toàn bộ trò chơi Cờ Tỷ Phú (Monopoly).
 *
 * <h3>NGUYÊN TẮC THIẾT KẾ</h3>
 * <ul>
 *   <li>Lớp DUY NHẤT được phép chứa Scanner / System.out.</li>
 *   <li>Không tự tính tiền thuê, không tự đổ xúc xắc —
 *       chỉ ĐIỀU PHỐI: gọi đúng hàm, đúng thứ tự, trên đúng đối tượng.</li>
 *   <li>{@code setBankrupt(true)} CHỈ được gọi duy nhất từ {@link #declareBankruptcy}.</li>
 * </ul>
 *
 * <h3>QUY TRÌNH GAME LOOP</h3>
 * {@code startGame()} → vòng {@code while (!gameOver && activePlayers.size() > 1)}
 * → {@code playTurn()} → {@code handleNormalTurn()} / {@code handleJailTurn()}
 * → {@code applySquareEffect()} → {@code resolveDebtShortage()} nếu thiếu tiền
 * → {@code checkWinCondition()} → {@code nextPlayer()}
 *
 * @see docs/ GameController.md
 * @see docs/ Quy ước chung về phá sản (bankruptcy).md
 */
public class GameController {

    // =========================================================================
    // HẰNG SỐ
    // =========================================================================
    public static final int STARTING_BALANCE = 1500;
    public static final int MAX_PLAYERS      = 6;
    public static final int MIN_PLAYERS      = 2;

    // =========================================================================
    // FIELDS
    // =========================================================================
    private final Board         board;
    private final Dice          dice;
    private final List<Player>  players;        // Toàn bộ người chơi ban đầu
    private final List<Player>  activePlayers;  // Người chơi chưa bị loại
    private final Scanner       scanner;

    private int     currentPlayerIndex;
    private boolean gameOver;

    // =========================================================================
    // CONSTRUCTOR
    // =========================================================================

    /**
     * Khởi tạo game với danh sách tên người chơi và tùy chọn bốc thăm thứ tự lượt đi.
     * Board tự khởi tạo 40 ô + xáo 2 bộ bài bên trong constructor của nó.
     *
     * @param playerNames danh sách tên, từ 2 đến 6 người
     * @param randomizeTurnOrder true nếu muốn ngẫu nhiên hóa thứ tự lượt đi (bốc thăm)
     */
    public GameController(List<String> playerNames, boolean randomizeTurnOrder) {
        this.board          = new Board();
        this.dice           = new Dice();
        this.players        = new ArrayList<>();
        this.activePlayers  = new ArrayList<>();
        this.scanner        = new Scanner(System.in);

        for (String name : playerNames) {
            Player p = new Player(name, STARTING_BALANCE);
            players.add(p);
            activePlayers.add(p);
        }

        if (randomizeTurnOrder && activePlayers.size() > 1) {
            Collections.shuffle(activePlayers);
            System.out.println("🎲 Đã bốc thăm ngẫu nhiên thứ tự lượt chơi!");
        }

        this.currentPlayerIndex = 0;
        this.gameOver           = false;
    }

    /**
     * Khởi tạo game giữ nguyên thứ tự danh sách truyền vào (dùng cho UI hoặc test).
     */
    public GameController(List<String> playerNames) {
        this(playerNames, false);
    }

    // =========================================================================
    // ENTRY POINT & SETUP CONSOLE (BƯỚC 2.0)
    // =========================================================================

    /**
     * Khởi tạo bàn cờ tương tác từ Console:
     * Hỗ trợ chọn chế độ Chơi nhanh hoặc Tự chọn số người, đặt tên và bốc thăm thứ tự.
     */
    public static GameController setupGameFromConsole() {
        Scanner sc = new Scanner(System.in);
        System.out.println("╔══════════════════════════════════════════════════╗");
        System.out.println("║          CỜ TỶ PHÚ — MONOPOLY CORE ENGINE        ║");
        System.out.println("╚══════════════════════════════════════════════════╝");
        System.out.println("Chọn chế độ khởi tạo bàn cờ:");
        System.out.println("  [1] Chơi nhanh (Mặc định: Nam & Bình, $" + STARTING_BALANCE + ")");
        System.out.println("  [2] Tùy chỉnh (Chọn số người 2-6, đặt tên, bốc thăm thứ tự)");
        System.out.print("👉 Nhập lựa chọn (1 hoặc 2, mặc định 1): ");

        String mode = sc.hasNextLine() ? sc.nextLine().trim() : "1";

        if ("2".equals(mode)) {
            int numPlayers = 2;
            while (true) {
                System.out.print("👥 Nhập số lượng người chơi (" + MIN_PLAYERS + " - " + MAX_PLAYERS + "): ");
                if (sc.hasNextLine()) {
                    String line = sc.nextLine().trim();
                    try {
                        numPlayers = Integer.parseInt(line);
                        if (numPlayers >= MIN_PLAYERS && numPlayers <= MAX_PLAYERS) {
                            break;
                        }
                    } catch (NumberFormatException ignored) {}
                }
                System.out.println("⚠️ Số người chơi phải từ " + MIN_PLAYERS + " đến " + MAX_PLAYERS + ". Vui lòng nhập lại!");
            }

            List<String> customNames = new ArrayList<>();
            for (int i = 1; i <= numPlayers; i++) {
                while (true) {
                    System.out.print("  • Nhập tên người chơi " + i + ": ");
                    String name = sc.hasNextLine() ? sc.nextLine().trim() : "";
                    if (name.isEmpty()) {
                        name = "Người chơi " + i;
                    }
                    if (!customNames.contains(name)) {
                        customNames.add(name);
                        break;
                    } else {
                        System.out.println("⚠️ Tên bị trùng với người chơi khác! Vui lòng đặt tên khác.");
                    }
                }
            }

            System.out.print("🎲 Bốc thăm ngẫu nhiên thứ tự lượt đi? (y/n, mặc định y): ");
            String shuffleChoice = sc.hasNextLine() ? sc.nextLine().trim().toLowerCase() : "y";
            boolean randomize = !shuffleChoice.equals("n") && !shuffleChoice.equals("no");

            return new GameController(customNames, randomize);
        } else {
            System.out.println("⚡ Khởi động chế độ Chơi nhanh với Nam & Bình ($" + STARTING_BALANCE + ")...");
            return new GameController(List.of("Nam", "Bình"), false);
        }
    }

    /**
     * Điểm vào chính: khởi chạy game từ console.
     */
    public static void main(String[] args) {
        GameController game = setupGameFromConsole();
        game.startGame();
    }

    // =========================================================================
    // §3  VÒNG LẶP CHÍNH (GAME LOOP — BƯỚC 2.1)
    // =========================================================================

    /**
     * Vòng lặp chính: chạy cho đến khi chỉ còn 1 người chơi chưa phá sản.
     */
    public void startGame() {
        System.out.println("\n🎲 Bắt đầu ván chơi với " + activePlayers.size() + " người chơi!");
        printAllStatus();

        while (!gameOver && activePlayers.size() > 1) {
            Player current = activePlayers.get(currentPlayerIndex);
            playTurn(current);
            checkWinCondition();

            if (!gameOver) {
                // Nếu người chơi hiện tại bị loại (phá sản), activePlayers đã dồn index lại,
                // do đó không cần tăng index. Chỉ tăng index khi người chơi vẫn còn trong game.
                if (activePlayers.contains(current)) {
                    nextPlayer();
                } else {
                    if (currentPlayerIndex >= activePlayers.size()) {
                        currentPlayerIndex = 0;
                    }
                }
            }
        }

        announceWinner();
    }

    /** Chuyển lượt sang người chơi tiếp theo theo vòng tròn. */
    private void nextPlayer() {
        if (!activePlayers.isEmpty()) {
            currentPlayerIndex = (currentPlayerIndex + 1) % activePlayers.size();
        }
    }

    // =========================================================================
    // §4  LUỒNG MỘT LƯỢT CHƠI (PLAY TURN)
    // =========================================================================

    /**
     * Điều phối 1 lượt của {@code player}: phân nhánh ở tù hay bình thường.
     */
    private void playTurn(Player player) {
        dice.resetConsecutiveDoubles(); // Reset xúc xắc đầu lượt của mỗi người chơi

        System.out.println("\n══════════════════════════════════════════════════");
        System.out.println("🎯 LƯỢT CỦA: " + player.getName()
                + "  |  💰 $" + player.getBalance()
                + "  |  📍 Ô " + player.getPosition()
                + " (" + board.getSquare(player.getPosition()).getName() + ")");
        System.out.println("══════════════════════════════════════════════════");

        if (player.isInJail()) {
            handleJailTurn(player);
        } else {
            handleNormalTurn(player);
        }

        // --- BƯỚC 5: MENU HÀNH ĐỘNG CHỦ ĐỘNG CUỐI LƯỢT ---
        // Cho phép nâng cấp nhà, thế chấp/chuộc đất trước khi kết thúc lượt
        if (!player.isBankrupt() && !player.isInJail()) {
            handleActiveActionsMenu(player);
        }

        // Tổng kết trạng thái sau lượt
        if (!player.isBankrupt()) {
            printTurnSummary(player);
        }
    }

    // -------------------------------------------------------------------------
    // §4.1  Lượt bình thường
    // -------------------------------------------------------------------------

    /**
     * Lượt đi khi người chơi KHÔNG ở tù.
     * Cho phép đổ thêm lượt nếu ra đôi (trừ khi vi phạm tốc độ 3 lần đôi liên tiếp).
     */
    private void handleNormalTurn(Player player) {
        // --- BƯỚC 1: XÚC XẮC ---
        dice.roll();
        System.out.println("🎲 " + player.getName() + " đổ được: "
                + dice.getDie1() + " + " + dice.getDie2()
                + " = " + dice.getTotal()
                + (dice.isDouble() ? "  [ĐÔI!]" : ""));

        boolean sentToJail = player.handleDiceRoll(dice);
        if (sentToJail) {
            // Speeding: đổ đôi 3 lần liên tiếp → bị tống vào tù ngay, kết thúc lượt
            System.out.println("🚔 " + player.getName()
                    + " vi phạm tốc độ (đổ đôi 3 lần liên tiếp)! → Bị tống vào tù!");
            return;
        }

        // --- BƯỚC 2: DI CHUYỂN ---
        int steps = dice.getTotal();
        player.move(steps); // player.move() đã tự kiểm tra vượt qua ô GO để +$200
        Square currentSquare = board.getSquare(player.getPosition());
        System.out.println("📍 " + player.getName()
                + " di chuyển " + steps + " bước → Ô " + player.getPosition()
                + ": \"" + currentSquare.getName() + "\"");

        // --- BƯỚC 3: TƯƠNG TÁC Ô CỜ ---
        applySquareEffect(player, currentSquare);

        // --- BƯỚC 4: LUẬT ĐỔ ĐÔI ĐI TIẾP ---
        // Nếu đổ đôi và chưa vào tù, chưa phá sản → được đi tiếp 1 lượt nữa
        if (dice.isDouble() && !player.isInJail() && !player.isBankrupt()) {
            System.out.println("\n✨ " + player.getName() + " đổ đôi — được đi thêm 1 lượt nữa!");
            handleNormalTurn(player); // Đệ quy lượt thêm
        }
    }

    // -------------------------------------------------------------------------
    // §4.2  Lượt ở tù
    // -------------------------------------------------------------------------

    /**
     * Lượt đi khi người chơi ĐANG ở tù.
     * 3 lựa chọn: (1) Trả bảo lãnh $50, (2) Dùng thẻ ra tù, (3) Thử đổ đôi.
     * Sau 3 lượt không đổ được đôi bắt buộc nộp $50 và ra tù.
     */
    private void handleJailTurn(Player player) {
        System.out.println("🔒 " + player.getName()
                + " đang ở tù (lượt thứ " + (player.getTurnsInJail() + 1) + "/3)");

        // Hiển thị menu lựa chọn
        System.out.println("  Chọn hành động:");
        if (player.getBalance() >= JailSquare.BAIL_AMOUNT) {
            System.out.println("  [1] Nộp bảo lãnh $" + JailSquare.BAIL_AMOUNT);
        }
        if (player.getOutOfJailTicket() > 0) {
            System.out.println("  [2] Dùng thẻ ra tù miễn phí ("
                    + player.getOutOfJailTicket() + " thẻ đang có)");
        }
        System.out.println("  [3] Thử đổ đôi để ra tù (mặc định)");

        JailSquare jailSquare = (JailSquare) board.getSquare(JailSquare.JAIL_POSITION);
        int choice = readIntChoice(1, 3);

        switch (choice) {
            case 1 -> {
                // Lựa chọn 1: Nộp tiền bảo lãnh $50
                if (jailSquare.payBail(player)) {
                    System.out.println("💸 " + player.getName()
                            + " đã nộp $" + JailSquare.BAIL_AMOUNT + " tiền bảo lãnh và được tự do!");
                    handleNormalTurn(player);
                } else {
                    System.out.println("❌ Không đủ tiền bảo lãnh. Chuyển sang thử đổ đôi...");
                    tryRollForJail(player, jailSquare);
                }
            }
            case 2 -> {
                // Lựa chọn 2: Dùng thẻ miễn phí ra tù
                if (jailSquare.useTicketToFree(player)) {
                    System.out.println("🎫 " + player.getName()
                            + " đã dùng thẻ ra tù miễn phí và được tự do!");
                    // Hoàn trả 1 thẻ Get Out Of Jail Free về đáy bộ bài
                    board.getChanceDeck().returnCard(new ProjectOop.card.ActionCard(
                            "JAIL_FREE", ProjectOop.card.CardType.CHANCE, "Thẻ ra tù", "Đã dùng", (p, a, b) -> {}));
                    handleNormalTurn(player);
                } else {
                    System.out.println("❌ Không có thẻ ra tù. Chuyển sang thử đổ đôi...");
                    tryRollForJail(player, jailSquare);
                }
            }
            default -> tryRollForJail(player, jailSquare);
        }
    }

    /**
     * Thử lắc xúc xắc để ra tù.
     * Ra đôi → thả tự do ngay, di chuyển theo điểm xúc xắc nhưng KHÔNG được đi thêm lượt.
     * Sau 3 lượt không ra đôi → bắt buộc nộp $50 rồi di chuyển.
     */
    private void tryRollForJail(Player player, JailSquare jailSquare) {
        dice.roll();
        player.setTurnsInJail(player.getTurnsInJail() + 1);

        System.out.println("🎲 " + player.getName() + " đổ được: "
                + dice.getDie1() + " + " + dice.getDie2()
                + " = " + dice.getTotal()
                + (dice.isDouble() ? "  [ĐÔI! → Ra tù thành công!]" : ""));

        if (dice.isDouble()) {
            // Thoát tù nhờ đổ đôi: di chuyển nhưng KHÔNG được đổ tiếp lượt nữa
            player.releaseFromJail();
            int steps = dice.getTotal();
            player.move(steps);
            Square sq = board.getSquare(player.getPosition());
            System.out.println("🔓 " + player.getName()
                    + " ra tù thành công! Di chuyển " + steps + " bước → Ô "
                    + player.getPosition() + ": \"" + sq.getName() + "\"");
            applySquareEffect(player, sq);

        } else if (player.getTurnsInJail() >= 3) {
            // Hết hạn 3 lượt: bắt buộc nộp $50
            System.out.println("⌛ " + player.getName()
                    + " đã ở tù đủ 3 lượt! Bắt buộc nộp $" + JailSquare.BAIL_AMOUNT + " để ra tù.");

            int balanceBefore = player.getBalance();
            if (!jailSquare.payBail(player)) {
                // Không đủ tiền mặt nộp bảo lãnh: chuyển toàn bộ tiền còn lại và giải quyết nợ với Ngân hàng
                int paid = balanceBefore;
                player.deductMoney(player.getBalance());
                int shortage = JailSquare.BAIL_AMOUNT - paid;
                resolveDebtShortage(player, shortage, null);
            }

            if (!player.isBankrupt()) {
                player.releaseFromJail();
                int steps = dice.getTotal();
                player.move(steps);
                Square sq = board.getSquare(player.getPosition());
                System.out.println("📍 " + player.getName()
                        + " ra tù và di chuyển " + steps + " bước → Ô "
                        + player.getPosition() + ": \"" + sq.getName() + "\"");
                applySquareEffect(player, sq);
            }

        } else {
            System.out.println("🔒 " + player.getName()
                    + " không đổ được đôi. Tiếp tục ở tù lượt " + player.getTurnsInJail() + "/3.");
        }
    }

    // =========================================================================
    // §5  XỬ LÝ HIỆU ỨNG Ô (INTERACTION PHASE — BƯỚC 2.2)
    // =========================================================================

    /**
     * Phân loại ô và điều phối tương tác sau khi người chơi đáp xuống.
     * Tận dụng tính đa hình của {@link Square#applyEffect(Player)}.
     */
    private void applySquareEffect(Player player, Square sq) {
        if (sq instanceof AssetSquare asset) {
            handleAssetSquare(player, asset);

        } else if (sq instanceof CardSquare cardSq) {
            handleCardSquare(player, cardSq);

        } else if (sq instanceof TaxSquare taxSq) {
            handleTaxSquare(player, taxSq);

        } else {
            // GoSquare, FreeParkingSquare, JailSquare (ô 30 GoToJail)
            sq.applyEffect(player);
            printSquareMessage(player, sq);
        }
    }

    // -------------------------------------------------------------------------
    // §5.1  AssetSquare (Đất, Ga tàu, Tiện ích)
    // -------------------------------------------------------------------------

    private void handleAssetSquare(Player player, AssetSquare asset) {
        if (asset.getOwner() == null) {
            // Ô chưa có chủ → hỏi người chơi có muốn mua không
            handleUnownedAsset(player, asset);

        } else if (asset.getOwner() == player) {
            // Ô thuộc sở hữu của chính người chơi → an toàn, cho phép nâng cấp nếu là PropertySquare
            System.out.println("🏠 Ô \"" + asset.getName() + "\" thuộc quyền sở hữu của chính "
                    + player.getName() + " (an toàn).");
            if (asset instanceof PropertySquare prop) {
                handleUpgradeOffer(player, prop);
            }

        } else {
            // Ô thuộc sở hữu của người khác → tính tiền thuê & trừ tiền
            Player owner = asset.getOwner();
            int rent = asset.calculateRent(player);

            if (asset.isMortgaged()) {
                System.out.println("🏚️ Ô \"" + asset.getName() + "\" đang bị thế chấp — không phải trả tiền thuê!");
                return;
            }

            int balanceBefore = player.getBalance();
            asset.applyEffect(player); // Tự động deduct và cộng cho owner
            int rentPaid = balanceBefore - player.getBalance();

            System.out.println("💸 " + player.getName() + " phải trả $" + rent + " tiền thuê cho "
                    + owner.getName() + " tại \"" + asset.getName() + "\"");

            // Kiểm tra xem đã thanh toán đủ tiền thuê chưa
            if (rentPaid < rent) {
                int shortage = rent - rentPaid; // Phần tiền thuê còn nợ
                System.out.println("⚠️ " + player.getName() + " không đủ tiền mặt! Đã trả $"
                        + rentPaid + ", còn nợ $" + shortage);
                resolveDebtShortage(player, shortage, owner);
            }
        }
    }

    // -------------------------------------------------------------------------
    // §5.2  Mua tài sản
    // -------------------------------------------------------------------------

    private void handleUnownedAsset(Player player, AssetSquare asset) {
        System.out.println("🏷️ Ô \"" + asset.getName() + "\" chưa có chủ. Giá niêm yết: $" + asset.getPrice());

        if (!asset.canBuy(player)) {
            System.out.println("❌ " + player.getName() + " không đủ tiền mua (cần $"
                    + asset.getPrice() + ", hiện có $" + player.getBalance() + ").");
            return;
        }

        System.out.print("👉 " + player.getName() + " có muốn mua ô này với giá $"
                + asset.getPrice() + "? (y/n): ");
        String choice = readLine().trim().toLowerCase();

        if (choice.equals("y") || choice.equals("yes") || choice.equals("có")) {
            if (asset.buyAsset(player)) {
                System.out.println("✅ " + player.getName() + " đã mua thành công ô \""
                        + asset.getName() + "\" với giá $" + asset.getPrice() + "!");
                System.out.println("💰 Số dư còn lại: $" + player.getBalance());
            }
        } else {
            System.out.println("⏭️ " + player.getName() + " từ chối mua ô này.");
            // Phase sau: mở phiên đấu giá cho các người chơi còn lại
        }
    }

    // -------------------------------------------------------------------------
    // §5.3  Ô Thuế (TaxSquare)
    // -------------------------------------------------------------------------

    private void handleTaxSquare(Player player, TaxSquare taxSq) {
        int tax = taxSq.getTaxAmount();
        int balanceBefore = player.getBalance();

        taxSq.applyEffect(player); // deduct tối đa số dư hiện có
        int taxPaid = balanceBefore - player.getBalance();

        System.out.println("🏛️ " + player.getName() + " nộp thuế $" + taxPaid + " cho Ngân hàng.");

        if (taxPaid < tax) {
            int shortage = tax - taxPaid;
            System.out.println("⚠️ " + player.getName() + " không đủ tiền mặt nộp thuế! Còn thiếu $" + shortage);
            resolveDebtShortage(player, shortage, null); // nợ Ngân hàng (creditor = null)
        }
    }

    // -------------------------------------------------------------------------
    // §5.4  Ô Thẻ bài (CardSquare: Cơ Hội / Khí Vận)
    // -------------------------------------------------------------------------

    private void handleCardSquare(Player player, CardSquare cardSq) {
        int balanceBefore = player.getBalance();
        int posBefore = player.getPosition();

        Card drawnCard = cardSq.applyEffect(player, activePlayers, board);

        if (drawnCard == null) {
            System.out.println("⚠️ Không có thẻ bài nào trong bộ bài!");
            return;
        }

        System.out.println("🃏 " + player.getName() + " đã rút lá bài: \"" + drawnCard.getTitle() + "\"");
        System.out.println("   📄 Chi tiết: " + drawnCard.getDescription());

        if (drawnCard.isKeptByPlayer()) {
            System.out.println("   🎫 " + player.getName() + " đã giữ lại lá bài này trong túi đồ!");
        }

        // BƯỚC 1: XỬ LÝ NỢ / PHÁ SẢN NẾU THẺ BÀI YÊU CẦU NỘP TIỀN HOẶC TRỪ TIỀN
        handleCardFinancialShortage(player, drawnCard, balanceBefore);

        // Nếu người chơi bị phá sản do hiệu ứng thẻ bài, dừng lượt ngay lập tức
        if (player.isBankrupt()) {
            return;
        }

        // BƯỚC 2: XỬ LÝ DI CHUYỂN NẾU THẺ BÀI LÀM THAY ĐỔI VỊ TRÍ
        Square newSquare = board.getSquare(player.getPosition());
        if (player.getPosition() != posBefore && !player.isInJail()) {
            System.out.println("📍 " + player.getName() + " được di chuyển tới: \""
                    + newSquare.getName() + "\" (Ô " + player.getPosition() + ")");

            // Đối với CH_04, CH_05, CH_06: nếu ô dừng chân là tài sản đã có chủ khác, tiền thuê đặc biệt đã được xử lý xong
            boolean specialRentHandled = isSpecialRentHandled(drawnCard, newSquare, player);
            if (!specialRentHandled) {
                // Kích hoạt hiệu ứng ô mới nếu dừng chân tại đó
                applySquareEffect(player, newSquare);
            }
        }
    }

    /**
     * Kiểm tra xem lá bài có phải là thẻ di chuyển kèm tiền thuê đặc biệt (CH_04, CH_05, CH_06)
     * và ô dừng chân đã có chủ sở hữu khác hay không (tiền thuê đã được khấu trừ trong thẻ bài).
     */
    private boolean isSpecialRentHandled(Card card, Square square, Player player) {
        if (card == null || square == null) return false;
        String id = card.getId();
        if ("CH_04".equals(id) || "CH_05".equals(id) || "CH_06".equals(id)) {
            if (square instanceof AssetSquare asset) {
                Player owner = asset.getOwner();
                return owner != null && owner != player && !asset.isMortgaged();
            }
        }
        return false;
    }

    /**
     * Kiểm tra và kích hoạt quy trình giải quyết nợ / phá sản (resolveDebtShortage)
     * khi người chơi rút trúng các thẻ bài phạt tiền hoặc thanh toán tiền thuê/chi phí.
     */
    private void handleCardFinancialShortage(Player player, Card card, int balanceBefore) {
        if (card == null || player.isBankrupt()) {
            return;
        }

        String id = card.getId();

        // Nhóm 1: Thẻ nộp phạt / chi phí cho Ngân hàng (creditor = null)
        int bankCost = 0;
        String costReason = "";

        switch (id) {
            case "CH_13" -> {
                bankCost = 15;
                costReason = "Phạt vi phạm giao thông";
            }
            case "CC_03" -> {
                bankCost = 50;
                costReason = "Viện phí bác sĩ";
            }
            case "CC_11" -> {
                bankCost = 100;
                costReason = "Viện phí bệnh viện";
            }
            case "CC_12" -> {
                bankCost = 50;
                costReason = "Nộp học phí";
            }
            case "CH_12" -> {
                bankCost = CardDeck.calculateRepairCost(player, 25, 100);
                costReason = "Sửa chữa bất động sản";
            }
            case "CC_14" -> {
                bankCost = CardDeck.calculateRepairCost(player, 40, 115);
                costReason = "Thuế bảo trì đường phố";
            }
            default -> {}
        }

        if (bankCost > 0) {
            int paid = balanceBefore - player.getBalance();
            if (paid < bankCost) {
                // Tiền mặt chưa thanh toán đủ: khấu trừ nốt toàn bộ số dư còn lại (nếu có)
                int remainingCash = player.getBalance();
                player.deductMoney(remainingCash);
                paid += remainingCash;
                int shortage = bankCost - paid;

                System.out.println("🏛️ " + player.getName() + " nộp phạt $" + paid
                        + " cho Ngân hàng (" + costReason + ").");
                if (shortage > 0) {
                    System.out.println("⚠️ " + player.getName() + " không đủ tiền mặt! Còn thiếu $" + shortage);
                    resolveDebtShortage(player, shortage, null);
                }
            } else {
                System.out.println("🏛️ " + player.getName() + " đã nộp $" + paid
                        + " cho Ngân hàng (" + costReason + ").");
            }
            return;
        }

        // Nhóm 2: Thẻ CH_16 (Chủ tịch HĐQT: Trả mỗi người chơi khác $50)
        if ("CH_16".equals(id)) {
            handleChairmanPayout(player, balanceBefore);
            return;
        }

        // Nhóm 3: Thẻ di chuyển có tiền thuê đặc biệt (CH_04, CH_05, CH_06) khi ô đã có chủ
        if ("CH_04".equals(id) || "CH_05".equals(id) || "CH_06".equals(id)) {
            Square targetSq = board.getSquare(player.getPosition());
            if (targetSq instanceof AssetSquare asset) {
                Player owner = asset.getOwner();
                if (owner != null && owner != player && !asset.isMortgaged()) {
                    int expectedRent;
                    if ("CH_04".equals(id)) {
                        int roll = player.getLastDiceRoll() > 0 ? player.getLastDiceRoll() : 7;
                        expectedRent = roll * 10;
                    } else if (asset instanceof RailroadSquare rr) {
                        expectedRent = rr.calculateRent(player) * 2;
                    } else {
                        expectedRent = asset.calculateRent(player);
                    }

                    int paid = balanceBefore - player.getBalance();
                    System.out.println("💸 " + player.getName() + " phải trả $" + expectedRent
                            + " tiền thuê đặc biệt cho " + owner.getName() + " tại \"" + asset.getName() + "\"");

                    if (paid < expectedRent) {
                        int shortage = expectedRent - paid;
                        System.out.println("⚠️ " + player.getName() + " không đủ tiền mặt! Đã trả $"
                                + paid + ", còn thiếu $" + shortage);
                        resolveDebtShortage(player, shortage, owner);
                    }
                }
            }
        }
    }

    /**
     * Xử lý thanh toán cho thẻ CH_16 (Chủ tịch HĐQT: Trả mỗi người chơi khác $50).
     * Kiểm tra từng người nhận, nếu thiếu tiền kích hoạt resolveDebtShortage với chủ nợ tương ứng.
     */
    private void handleChairmanPayout(Player player, int balanceBefore) {
        final int AMOUNT_PER_PERSON = 50;
        List<Player> others = new ArrayList<>();
        for (Player p : activePlayers) {
            if (p != player && !p.isBankrupt()) {
                others.add(p);
            }
        }

        if (others.isEmpty()) {
            return;
        }

        // Số tiền đã được trừ trong lambda (nếu có người chơi đã được trả đủ $50)
        int alreadyPaid = balanceBefore - player.getBalance();
        int fullyPaidRecipients = alreadyPaid / AMOUNT_PER_PERSON;

        for (int i = 0; i < others.size(); i++) {
            if (player.isBankrupt()) {
                break;
            }

            Player recipient = others.get(i);
            if (i < fullyPaidRecipients) {
                System.out.println("💸 " + player.getName() + " đã trả $" + AMOUNT_PER_PERSON
                        + " cho " + recipient.getName() + " (Chủ tịch HĐQT).");
            } else {
                // Người nhận này chưa được thanh toán đủ:
                int currentBalance = player.getBalance();
                int cashToPay = Math.min(currentBalance, AMOUNT_PER_PERSON);
                if (cashToPay > 0) {
                    player.deductMoney(cashToPay);
                    recipient.addMoney(cashToPay);
                }
                int shortage = AMOUNT_PER_PERSON - cashToPay;
                if (shortage > 0) {
                    System.out.println("⚠️ " + player.getName() + " không đủ tiền mặt trả $" + AMOUNT_PER_PERSON
                            + " cho " + recipient.getName() + "! Đã trả $" + cashToPay + ", còn thiếu $" + shortage);
                    resolveDebtShortage(player, shortage, recipient);
                } else {
                    System.out.println("💸 " + player.getName() + " đã trả $" + AMOUNT_PER_PERSON
                            + " cho " + recipient.getName() + " (Chủ tịch HĐQT).");
                }
            }
        }
    }

    // -------------------------------------------------------------------------
    // §5.5  Nâng cấp nhà (PropertySquare)
    // -------------------------------------------------------------------------

    private void handleUpgradeOffer(Player player, PropertySquare prop) {
        if (!prop.canUpgrade(player)) {
            return; // Chưa đủ điều kiện (chưa trọn bộ màu, chưa đều tay, hoặc không đủ tiền)
        }

        System.out.println("🏗️ Ô \"" + prop.getName() + "\" (Cấp hiện tại: "
                + prop.getHouseLevel() + "/5). Chi phí nâng cấp: $" + prop.getHouseCost());
        System.out.print("👉 " + player.getName() + " có muốn nâng cấp nhà? (y/n): ");
        String choice = readLine().trim().toLowerCase();

        if (choice.equals("y") || choice.equals("yes") || choice.equals("có")) {
            if (prop.upgrade(player)) {
                System.out.println("✅ Nâng cấp thành công! \"" + prop.getName()
                        + "\" đạt Cấp " + prop.getHouseLevel()
                        + "  💰 Số dư còn lại: $" + player.getBalance());
            }
        }
    }

    // -------------------------------------------------------------------------
    // Thông báo các ô sự kiện đặc biệt
    // -------------------------------------------------------------------------

    private void printSquareMessage(Player player, Square sq) {
        if (sq instanceof JailSquare jailSq) {
            if (jailSq.isGoToJail()) {
                System.out.println("🚔 " + player.getName() + " bị bắt vào tù! Dịch chuyển về Ô 10.");
            } else {
                System.out.println("👀 " + player.getName() + " ghé thăm tù nhân — an toàn.");
            }
        } else if (sq instanceof GoSquare) {
            System.out.println("⭐ " + player.getName() + " dừng chân tại ô GO!");
        } else if (sq instanceof FreeParkingSquare) {
            System.out.println("🅿️ " + player.getName() + " đỗ xe miễn phí — nghỉ ngơi thoải mái!");
        }
    }

    // =========================================================================
    // §5.6  MENU HÀNH ĐỘNG CHỦ ĐỘNG GIỮA LƯỢT / CUỐI LƯỢT
    // =========================================================================

    /**
     * Menu hành động chủ động cuối lượt:
     * [1] Kết thúc lượt.
     * [2] Nâng cấp nhà (chọn ô đất đủ điều kiện).
     * [3] Thế chấp / Chuộc lại đất chủ động.
     * [4] Thương lượng & Giao dịch (Trade).
     */
    private void handleActiveActionsMenu(Player player) {
        boolean endingTurn = false;
        while (!endingTurn && !player.isBankrupt() && !gameOver) {
            System.out.println("\n🛠️  --- MENU HÀNH ĐỘNG (" + player.getName() + " | 💰 $" + player.getBalance() + ") ---");
            System.out.println("  [1] Kết thúc lượt");
            System.out.println("  [2] Nâng cấp nhà (Xây nhà / Khách sạn)");
            System.out.println("  [3] Quản lý Thế chấp / Chuộc lại đất");
            System.out.println("  [4] Thương lượng & Giao dịch (Trade)");

            int choice = readIntChoice(1, 4);
            switch (choice) {
                case 2 -> handleActiveUpgrade(player);
                case 3 -> handleActiveMortgageMenu(player);
                case 4 -> handleTradeMenu(player);
                default -> {
                    System.out.println("👋 " + player.getName() + " đã hoàn tất hành động và kết thúc lượt đi.");
                    endingTurn = true;
                }
            }
        }
    }

    /**
     * Nâng cấp nhà chủ động: Lọc tất cả PropertySquare mà người chơi sở hữu và đủ điều kiện nâng cấp.
     */
    private void handleActiveUpgrade(Player player) {
        List<PropertySquare> upgradableProps = new ArrayList<>();
        for (AssetSquare asset : player.getOwnedAssets()) {
            if (asset instanceof PropertySquare prop && prop.canUpgrade(player)) {
                upgradableProps.add(prop);
            }
        }

        if (upgradableProps.isEmpty()) {
            System.out.println("ℹ️ Không có ô đất nào đủ điều kiện nâng cấp!");
            System.out.println("   (Điều kiện: Sở hữu trọn bộ màu, các ô cùng màu không bị thế chấp, xây đều tay, chưa đạt cấp 5 và đủ tiền xây).");
            return;
        }

        System.out.println("\n🏗️  DANH SÁCH Ô ĐẤT CÓ THỂ NÂNG CẤP:");
        for (int i = 0; i < upgradableProps.size(); i++) {
            PropertySquare prop = upgradableProps.get(i);
            String nextLevelStr = prop.getHouseLevel() == 4 ? "Khách sạn (Cấp 5)" : "Nhà cấp " + (prop.getHouseLevel() + 1);
            System.out.println("  [" + (i + 1) + "] " + prop.getName()
                    + " (" + prop.getColorGroup().getDisplayName() + ")"
                    + " — Hiện tại: Cấp " + prop.getHouseLevel()
                    + " ➔ Lên: " + nextLevelStr
                    + " | Chi phí: $" + prop.getHouseCost());
        }
        System.out.println("  [0] Quay lại menu trước");

        int selection = readIntChoice(0, upgradableProps.size());
        if (selection > 0) {
            PropertySquare chosen = upgradableProps.get(selection - 1);
            if (chosen.upgrade(player)) {
                System.out.println("✅ Nâng cấp thành công! \"" + chosen.getName()
                        + "\" đã đạt Cấp " + chosen.getHouseLevel()
                        + " | 💰 Số dư còn lại: $" + player.getBalance());
            } else {
                System.out.println("❌ Nâng cấp thất bại!");
            }
        }
    }

    /**
     * Menu con quản lý Thế chấp / Chuộc lại đất.
     */
    private void handleActiveMortgageMenu(Player player) {
        System.out.println("\n🏦  --- QUẢN LÝ THẾ CHẤP & CHUỘC LẠI ĐẤT ---");
        System.out.println("  [1] Thế chấp tài sản (Vay 50% giá mua từ Ngân hàng)");
        System.out.println("  [2] Chuộc lại tài sản (Trả tiền thế chấp + 10% phí chuộc)");
        System.out.println("  [0] Quay lại menu chính");

        int choice = readIntChoice(0, 2);
        switch (choice) {
            case 1 -> handleMortgageAsset(player);
            case 2 -> handleUnmortgageAsset(player);
            default -> {}
        }
    }

    /**
     * Thế chấp tài sản chủ động để lấy tiền mặt.
     */
    private void handleMortgageAsset(Player player) {
        List<AssetSquare> mortgageable = new ArrayList<>();
        for (AssetSquare asset : player.getOwnedAssets()) {
            if (asset.canMortgage(player)) {
                mortgageable.add(asset);
            }
        }

        if (mortgageable.isEmpty()) {
            System.out.println("ℹ️ Bạn không có tài sản nào có thể thế chấp!");
            System.out.println("   (Lưu ý: Ô đất có nhà hoặc nhóm màu đang có nhà thì không thể thế chấp).");
            return;
        }

        System.out.println("\n📄 DANH SÁCH TÀI SẢN CÓ THỂ THẾ CHẤP:");
        for (int i = 0; i < mortgageable.size(); i++) {
            AssetSquare asset = mortgageable.get(i);
            System.out.println("  [" + (i + 1) + "] " + asset.getName()
                    + " — Giá mua: $" + asset.getPrice()
                    + " ➔ Nhận về: $" + asset.getMortgageValue());
        }
        System.out.println("  [0] Quay lại");

        int selection = readIntChoice(0, mortgageable.size());
        if (selection > 0) {
            AssetSquare chosen = mortgageable.get(selection - 1);
            if (chosen.mortgage(player)) {
                System.out.println("✅ Thế chấp thành công \"" + chosen.getName()
                        + "\"! Nhận được $" + chosen.getMortgageValue()
                        + " từ Ngân hàng. (💰 Số dư hiện tại: $" + player.getBalance() + ")");
            } else {
                System.out.println("❌ Thế chấp thất bại!");
            }
        }
    }

    /**
     * Chuộc lại tài sản đang thế chấp để tiếp tục thu tiền thuê.
     */
    private void handleUnmortgageAsset(Player player) {
        List<AssetSquare> unmortgageable = new ArrayList<>();
        for (AssetSquare asset : player.getOwnedAssets()) {
            if (asset.isMortgaged()) {
                unmortgageable.add(asset);
            }
        }

        if (unmortgageable.isEmpty()) {
            System.out.println("ℹ️ Bạn không có tài sản nào đang bị thế chấp!");
            return;
        }

        System.out.println("\n🏚️ DANH SÁCH TÀI SẢN ĐANG THẾ CHẤP:");
        for (int i = 0; i < unmortgageable.size(); i++) {
            AssetSquare asset = unmortgageable.get(i);
            int cost = asset.getUnmortgageCost();
            boolean canAfford = player.getBalance() >= cost;
            System.out.println("  [" + (i + 1) + "] " + asset.getName()
                    + " — Phí chuộc: $" + cost
                    + (canAfford ? " (Đủ tiền)" : " ❌ (Thiếu tiền, số dư: $" + player.getBalance() + ")"));
        }
        System.out.println("  [0] Quay lại");

        int selection = readIntChoice(0, unmortgageable.size());
        if (selection > 0) {
            AssetSquare chosen = unmortgageable.get(selection - 1);
            if (!chosen.canUnmortgage(player)) {
                System.out.println("❌ Không đủ $" + chosen.getUnmortgageCost() + " để chuộc lại tài sản này!");
            } else if (chosen.unmortgage(player)) {
                System.out.println("✅ Chuộc lại thành công \"" + chosen.getName()
                        + "\"! Ô đất đã gỡ thế chấp và có thể thu tiền thuê lại bình thường."
                        + " | 💰 Số dư còn lại: $" + player.getBalance());
            } else {
                System.out.println("❌ Chuộc tài sản thất bại!");
            }
        }
    }

    // =========================================================================
    // §5.5  TƯƠNG TÁC THƯƠNG LƯỢNG & GIAO DỊCH (TRADE)
    // =========================================================================

    /**
     * Menu điều phối tính năng Giao dịch / Thương lượng (Trade) giữa 2 người chơi.
     */
    public void handleTradeMenu(Player player) {
        List<Player> eligiblePartners = new ArrayList<>();
        for (Player p : activePlayers) {
            if (p != player && !p.isBankrupt()) {
                eligiblePartners.add(p);
            }
        }

        if (eligiblePartners.isEmpty()) {
            System.out.println("ℹ️ Không có người chơi nào khác trên bàn cờ để giao dịch!");
            return;
        }

        System.out.println("\n🤝 --- THƯƠNG LƯỢNG & GIAO DỊCH (TRADE) ---");
        System.out.println("Chọn đối tác bạn muốn giao dịch:");
        for (int i = 0; i < eligiblePartners.size(); i++) {
            Player p = eligiblePartners.get(i);
            System.out.println("  [" + (i + 1) + "] " + p.getName()
                    + " (💰 $" + p.getBalance()
                    + " | 🏠 " + p.getOwnedAssets().size() + " tài sản"
                    + " | 🎫 " + p.getOutOfJailTicket() + " thẻ tù)");
        }
        System.out.println("  [0] Quay lại menu trước");

        int partnerChoice = readIntChoice(0, eligiblePartners.size());
        if (partnerChoice == 0) {
            return;
        }

        Player partner = eligiblePartners.get(partnerChoice - 1);

        // --- BƯỚC 1: TÀI SẢN SENDER ĐƯA RA ---
        System.out.println("\n--- [BƯỚC 1: TÀI SẢN BẠN ĐƯA RA (" + player.getName().toUpperCase() + ")] ---");
        int offeredCash = 0;
        if (player.getBalance() > 0) {
            offeredCash = readIntAmount("Nhập số tiền mặt muốn đưa ra (Tối đa $" + player.getBalance() + ", 0 nếu không đưa): ", player.getBalance());
        } else {
            System.out.println("  (Bạn không có tiền mặt)");
        }

        List<AssetSquare> offeredProperties = selectPropertiesForTrade(player, "chọn ô đất của bạn muốn đem trao đổi");

        int offeredJailCards = 0;
        if (player.getOutOfJailTicket() > 0) {
            offeredJailCards = readIntAmount("Nhập số thẻ ra tù muốn đưa kèm (Tối đa " + player.getOutOfJailTicket() + ", 0 nếu không kèm): ", player.getOutOfJailTicket());
        }

        // --- BƯỚC 2: TÀI SẢN YÊU CẦU TỪ PARTNER ---
        System.out.println("\n--- [BƯỚC 2: TÀI SẢN BẠN YÊU CẦU TỪ " + partner.getName().toUpperCase() + "] ---");
        int requestedCash = 0;
        if (partner.getBalance() > 0) {
            requestedCash = readIntAmount("Nhập số tiền mặt yêu cầu " + partner.getName() + " trả (Tối đa $" + partner.getBalance() + ", 0 nếu không yêu cầu): ", partner.getBalance());
        } else {
            System.out.println("  (" + partner.getName() + " không có tiền mặt)");
        }

        List<AssetSquare> requestedProperties = selectPropertiesForTrade(partner, "chọn ô đất bạn muốn nhận từ " + partner.getName());

        int requestedJailCards = 0;
        if (partner.getOutOfJailTicket() > 0) {
            requestedJailCards = readIntAmount("Nhập số thẻ ra tù yêu cầu " + partner.getName() + " đưa (Tối đa " + partner.getOutOfJailTicket() + ", 0 nếu không yêu cầu): ", partner.getOutOfJailTicket());
        }

        TradeOffer offer = new TradeOffer(player, partner,
                offeredCash, offeredProperties, offeredJailCards,
                requestedCash, requestedProperties, requestedJailCards);

        // Kiểm tra tính hợp lệ sơ bộ
        TradeValidationResult validation = TradeValidator.validate(offer);
        if (!validation.isValid()) {
            System.out.println("\n❌ ĐỀ NGHỊ GIAO DỊCH KHÔNG HỢP LỆ:");
            System.out.println("   👉 " + validation.getErrorMessage());
            return;
        }

        // Hiển thị tóm tắt đề nghị
        printTradeOfferSummary(offer);

        // Hỏi đối tác (Receiver)
        System.out.println("\n--------------------------------------------------");
        System.out.println("🔔 [LƯỢT PHẢN HỒI CỦA " + partner.getName().toUpperCase() + "]");
        System.out.println(player.getName() + " gửi cho bạn lời đề nghị giao dịch trên!");
        System.out.println("Bạn có chấp thuận lời đề nghị này không?");
        System.out.println("  [1] Đồng ý (Accept)");
        System.out.println("  [2] Từ chối (Decline)");

        int response = readIntChoice(1, 2);
        if (response == 1) {
            boolean success = TradeExecutor.executeTrade(offer);
            if (success) {
                System.out.println("\n🎉 GIAO DỊCH THÀNH CÔNG RỰC RỠ!");
                System.out.println("  • " + player.getName() + " số dư mới: $" + player.getBalance()
                        + " | Tổng tài sản: " + player.getOwnedAssets().size());
                System.out.println("  • " + partner.getName() + " số dư mới: $" + partner.getBalance()
                        + " | Tổng tài sản: " + partner.getOwnedAssets().size());
            } else {
                System.out.println("\n❌ Giao dịch thất bại trong quá trình thực thi!");
            }
        } else {
            System.out.println("\n👋 " + partner.getName() + " đã từ chối lời đề nghị giao dịch của " + player.getName() + ".");
        }
    }

    /**
     * Cho phép người chơi chọn danh sách bất động sản để đưa vào gói giao dịch.
     */
    private List<AssetSquare> selectPropertiesForTrade(Player owner, String contextMsg) {
        List<AssetSquare> selected = new ArrayList<>();
        List<AssetSquare> tradableAssets = new ArrayList<>();

        for (AssetSquare asset : owner.getOwnedAssets()) {
            if (TradeValidator.isAssetTradable(owner, asset)) {
                tradableAssets.add(asset);
            }
        }

        if (tradableAssets.isEmpty()) {
            System.out.println("  (Không có tài sản nào khả dụng để " + contextMsg + ")");
            return selected;
        }

        System.out.println("Danh sách tài sản khả dụng (" + contextMsg + "):");
        for (int i = 0; i < tradableAssets.size(); i++) {
            AssetSquare a = tradableAssets.get(i);
            String extra = a.isMortgaged() ? " [ĐANG THẾ CHẤP]" : "";
            if (a instanceof PropertySquare p && p.getColorGroup() != null) {
                extra += " (" + p.getColorGroup().getDisplayName() + ")";
            }
            System.out.println("  [" + (i + 1) + "] " + a.getName() + extra);
        }
        System.out.println("  [0] Không chọn tài sản nào");
        System.out.print("Nhập các số thứ tự cách nhau bởi dấu phẩy (vd: 1,3 hoặc 0 để bỏ qua): ");
        String line = readLine().trim();
        if (line.isEmpty() || line.equals("0")) {
            return selected;
        }

        String[] parts = line.split("[,\\s]+");
        for (String part : parts) {
            try {
                int idx = Integer.parseInt(part.trim());
                if (idx >= 1 && idx <= tradableAssets.size()) {
                    AssetSquare chosen = tradableAssets.get(idx - 1);
                    if (!selected.contains(chosen)) {
                        selected.add(chosen);
                    }
                }
            } catch (NumberFormatException ignored) {
                // bỏ qua chuỗi không phải số
            }
        }
        return selected;
    }

    /**
     * Hiển thị bảng tóm tắt chi tiết gói đề nghị giao dịch.
     */
    private void printTradeOfferSummary(TradeOffer offer) {
        System.out.println("\n📋 --- TÓM TẮT ĐỀ NGHỊ GIAO DỊCH ---");
        System.out.println("👉 " + offer.getSender().getName() + " ĐƯA RA:");
        if (offer.getOfferedCash() > 0) {
            System.out.println("   • Tiền mặt: $" + offer.getOfferedCash());
        }
        if (offer.getOfferedJailCards() > 0) {
            System.out.println("   • Thẻ ra tù miễn phí: " + offer.getOfferedJailCards() + " vé");
        }
        if (!offer.getOfferedProperties().isEmpty()) {
            System.out.print("   • Bất động sản (" + offer.getOfferedProperties().size() + " ô): ");
            List<String> names = new ArrayList<>();
            for (AssetSquare a : offer.getOfferedProperties()) {
                names.add(a.getName() + (a.isMortgaged() ? " [Thế chấp]" : ""));
            }
            System.out.println(String.join(", ", names));
        }
        if (offer.getOfferedCash() == 0 && offer.getOfferedJailCards() == 0 && offer.getOfferedProperties().isEmpty()) {
            System.out.println("   • Không đưa ra gì (Yêu cầu tài sản một chiều)");
        }

        System.out.println("👈 " + offer.getReceiver().getName() + " CẦN ĐÁP ỨNG:");
        if (offer.getRequestedCash() > 0) {
            System.out.println("   • Tiền mặt: $" + offer.getRequestedCash());
        }
        if (offer.getRequestedJailCards() > 0) {
            System.out.println("   • Thẻ ra tù miễn phí: " + offer.getRequestedJailCards() + " vé");
        }
        if (!offer.getRequestedProperties().isEmpty()) {
            System.out.print("   • Bất động sản (" + offer.getRequestedProperties().size() + " ô): ");
            List<String> names = new ArrayList<>();
            for (AssetSquare a : offer.getRequestedProperties()) {
                names.add(a.getName() + (a.isMortgaged() ? " [Thế chấp]" : ""));
            }
            System.out.println(String.join(", ", names));
        }
        if (offer.getRequestedCash() == 0 && offer.getRequestedJailCards() == 0 && offer.getRequestedProperties().isEmpty()) {
            System.out.println("   • Không cần trả gì (Tặng quà một chiều)");
        }
        System.out.println("--------------------------------------------------");
    }

    private int readIntAmount(String prompt, int max) {
        System.out.print(prompt);
        String line = readLine().trim();
        if (line.isEmpty()) return 0;
        try {
            int val = Integer.parseInt(line);
            if (val >= 0 && val <= max) {
                return val;
            }
        } catch (NumberFormatException ignored) {}
        System.out.println("⚠️ Giá trị không hợp lệ. Mặc định là 0.");
        return 0;
    }

    // =========================================================================
    // §6  CƠ CHẾ GIẢI QUYẾT PHÁ SẢN (BANKRUPTCY — BƯỚC 2.3)
    // =========================================================================

    /**
     * Giải quyết khoản nợ còn thiếu (shortage) sau khi người chơi đã dùng hết tiền mặt.
     * <ol>
     *   <li>Tiến hành thế chấp cưỡng chế các tài sản chưa thế chấp.</li>
     *   <li>Nếu gom đủ tiền trả nợ → thanh toán nốt cho chủ nợ và thoát phá sản.</li>
     *   <li>Nếu gom hết tài sản mà vẫn không đủ → tuyên bố PHÁ SẢN.</li>
     * </ol>
     *
     * @param debtor   người chơi mắc nợ
     * @param shortage số tiền còn thiếu
     * @param creditor chủ nợ (người chơi khác hoặc null nếu là Ngân hàng)
     * @return true nếu người chơi bị loại do phá sản, false nếu thoát nợ thành công
     */
    public boolean resolveDebtShortage(Player debtor, int shortage, Player creditor) {
        if (shortage <= 0) {
            return false;
        }

        System.out.println("\n🆘 [HUY ĐỘNG TÀI SẢN] " + debtor.getName()
                + " cần gom $" + shortage + " để thanh toán khoản nợ!");

        // Bước 1: Tự động thế chấp các tài sản chưa thế chấp
        forceMortgageToPayDebt(debtor, shortage);

        // Bước 2: Kiểm tra lại khả năng thanh toán sau thế chấp
        if (debtor.getBalance() >= shortage) {
            debtor.deductMoney(shortage);
            if (creditor != null) {
                creditor.addMoney(shortage);
            }
            System.out.println("✅ " + debtor.getName() + " đã huy động đủ tiền để trả khoản nợ $"
                    + shortage + "! (Số dư hiện tại: $" + debtor.getBalance() + ")");
            return false; // Thoát hiểm thành công
        }

        // Bước 3: Không thể trả nổi dù đã thế chấp hết mọi thứ → PHÁ SẢN
        declareBankruptcy(debtor, creditor);
        return true;
    }

    /**
     * Tính tài sản ròng có thể huy động (tiền mặt + tổng giá trị thế chấp tối đa).
     */
    public int getNetWorth(Player player) {
        return player.getNetWorth();
    }

    /**
     * Tự động thế chấp các tài sản hợp lệ của {@code debtor} cho đến khi gom đủ số tiền còn thiếu.
     */
    private void forceMortgageToPayDebt(Player debtor, int shortage) {
        int needed = shortage;
        List<AssetSquare> assets = new ArrayList<>(debtor.getOwnedAssets());

        for (AssetSquare asset : assets) {
            if (debtor.getBalance() >= needed) {
                break;
            }
            if (asset.canMortgage(debtor)) {
                asset.mortgage(debtor);
                System.out.println("🏦 " + debtor.getName() + " thế chấp \"" + asset.getName()
                        + "\" → nhận được $" + asset.getMortgageValue()
                        + " từ Ngân hàng. (Số dư hiện tại: $" + debtor.getBalance() + ")");
            }
        }
    }

    /**
     * Tuyên bố phá sản và loại người chơi khỏi ván cờ.
     * <p><b>ĐÂY LÀ NƠI DUY NHẤT TRONG DỰ ÁN ĐƯỢC PHÉP GỌI {@code setBankrupt(true)}.</b></p>
     *
     * @param debtor   người chơi bị phá sản
     * @param creditor chủ nợ (người chơi khác hoặc null nếu là Ngân hàng)
     */
    private void declareBankruptcy(Player debtor, Player creditor) {
        System.out.println("\n💥💥💥 TỔNG KẾT PHÁ SẢN: " + debtor.getName() + " CHÍNH THỨC PHÁ SẢN! 💥💥💥");

        if (creditor == null) {
            // Trường hợp 1: Phá sản vì nợ Ngân hàng (Thuế, viện phí...)
            System.out.println("🏛️ Toàn bộ tài sản của " + debtor.getName()
                    + " được trả về Ngân hàng (sẽ mở đấu giá sau).");
            returnAssetsToBank(debtor);

        } else {
            // Trường hợp 2: Phá sản vì nợ người chơi khác (tiền thuê đất, thuê ga...)
            System.out.println("🤝 Toàn bộ tiền mặt ($" + debtor.getBalance()
                    + ") và tài sản của " + debtor.getName()
                    + " được chuyển giao trọn gói cho " + creditor.getName() + ".");

            // Chuyển toàn bộ tiền mặt còn lại cho chủ nợ
            creditor.addMoney(debtor.getBalance());

            // Chuyển giao toàn bộ tài sản cho chủ nợ
            transferAssets(debtor, creditor);

            // Chuyển giao thẻ ra tù miễn phí (nếu có) cho chủ nợ
            while (debtor.useOutOfJailTicket()) {
                creditor.addOutOfJailTicket();
                System.out.println("🎫 Đã chuyển 1 thẻ ra tù miễn phí cho " + creditor.getName());
            }
        }

        // Đặt số dư về 0 và kích hoạt trạng thái phá sản
        debtor.deductMoney(debtor.getBalance());
        debtor.setBankrupt(true);

        // Loại người chơi khỏi danh sách thi đấu
        activePlayers.remove(debtor);

        System.out.println("👤 " + debtor.getName() + " đã bị loại khỏi ván chơi!");
        System.out.println("👥 Số người chơi còn lại trên bàn cờ: " + activePlayers.size());
    }

    /**
     * Thu hồi toàn bộ tài sản của người phá sản về Ngân hàng (reset owner, gỡ thế chấp).
     */
    private void returnAssetsToBank(Player debtor) {
        List<AssetSquare> assets = new ArrayList<>(debtor.getOwnedAssets());
        for (AssetSquare asset : assets) {
            asset.setOwner(null);
            asset.setMortgaged(false);
            if (asset instanceof PropertySquare prop) {
                prop.setHouseLevel(0); // Reset cấp nhà về đất trống
            }
            debtor.removeAsset(asset);
        }
    }

    /**
     * Chuyển toàn bộ tài sản của người phá sản sang chủ nợ (giữ nguyên trạng thái thế chấp).
     */
    private void transferAssets(Player debtor, Player creditor) {
        List<AssetSquare> assets = new ArrayList<>(debtor.getOwnedAssets());
        for (AssetSquare asset : assets) {
            asset.setOwner(creditor);
            creditor.addAsset(asset);
            debtor.removeAsset(asset);
        }
    }

    // =========================================================================
    // §7  ĐIỀU KIỆN THẮNG & KẾT THÚC
    // =========================================================================

    private void checkWinCondition() {
        if (activePlayers.size() <= 1) {
            gameOver = true;
        }
    }

    private void announceWinner() {
        if (activePlayers.isEmpty()) {
            System.out.println("\n💀 Tất cả người chơi đều đã phá sản! Trò chơi kết thúc hòa!");
            return;
        }

        Player winner = activePlayers.get(0);
        System.out.println("\n╔══════════════════════════════════════════════════╗");
        System.out.println("║  🏆🏆🏆  CHÚC MỪNG NGƯỜI CHIẾN THẮNG!  🏆🏆🏆    ║");
        System.out.println("║  Người chơi: " + String.format("%-34s", winner.getName()) + "║");
        System.out.println("║  Tài sản tiền mặt: $" + String.format("%-28d", winner.getBalance()) + "║");
        System.out.println("║  Số lượng bất động sản: " + String.format("%-23d", winner.getOwnedAssets().size()) + "║");
        System.out.println("╚══════════════════════════════════════════════════╝");
    }

    // =========================================================================
    // HELPERS — I/O VÀ HIỂN THỊ
    // =========================================================================

    private String readLine() {
        if (scanner.hasNextLine()) {
            return scanner.nextLine();
        }
        return ""; // Fallback an toàn nếu hết stream
    }

    private int readIntChoice(int min, int max) {
        System.out.print("Nhập lựa chọn (" + min + "-" + max + "): ");
        String line = readLine().trim();
        try {
            int val = Integer.parseInt(line);
            if (val >= min && val <= max) {
                return val;
            }
        } catch (NumberFormatException ignored) {
            // ignore
        }
        System.out.println("⚠️ Lựa chọn không hợp lệ. Chọn mặc định: " + max);
        return max;
    }

    private void printTurnSummary(Player player) {
        System.out.println("\n📊 [Tổng kết lượt của " + player.getName() + "]");
        System.out.println("   Vị trí hiện tại: Ô " + player.getPosition()
                + " (\"" + board.getSquare(player.getPosition()).getName() + "\")");
        System.out.println("   Số dư tài khoản: $" + player.getBalance());
        System.out.println("   Số tài sản nắm giữ: " + player.getOwnedAssets().size() + " ô");
        System.out.println("--------------------------------------------------");
    }

    private void printAllStatus() {
        System.out.println("\n📋 DANH SÁCH VÀ TRẠNG THÁI NGƯỜI CHƠI:");
        for (Player p : activePlayers) {
            System.out.println("  • " + p.getName()
                    + " | 💰 $" + p.getBalance()
                    + " | 📍 Ô " + p.getPosition()
                    + " (" + board.getSquare(p.getPosition()).getName() + ")"
                    + " | 🏠 " + p.getOwnedAssets().size() + " tài sản");
        }
        System.out.println();
    }

    // =========================================================================
    // GETTERS
    // =========================================================================

    public Board getBoard()                   { return board; }
    public Dice getDice()                     { return dice; }
    public List<Player> getPlayers()          { return players; }
    public List<Player> getActivePlayers()    { return activePlayers; }
    public boolean isGameOver()               { return gameOver; }

    // Phương thức hỗ trợ kiểm thử tương tác ô thẻ bài
    public void simulateCardSquareForTest(Player player, CardSquare cardSq) {
        handleCardSquare(player, cardSq);
    }
}
