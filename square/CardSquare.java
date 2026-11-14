package ProjectOop.square;

import ProjectOop.board.Board;
import ProjectOop.card.Card;
import ProjectOop.card.CardDeck;
import ProjectOop.card.CardType;
import ProjectOop.player.Player;

import java.util.List;

/**
 * Ô rút thẻ bài (dùng chung cho cả ô Cơ Hội và ô Khí Vận).
 * Quản lý một tham chiếu đến CardDeck tương ứng.
 */
public class CardSquare extends Square {
    private CardDeck deck;
    private CardType cardType;
    private Card lastDrawnCard;

    public CardSquare(int position, String name, CardType cardType, CardDeck deck) {
        super(position, name);
        this.cardType = cardType;
        this.deck = deck;
    }

    public CardSquare(int position, String name, CardDeck deck) {
        this(position, name, deck != null ? deck.getType() : null, deck);
    }

    public CardSquare(int position, String name) {
        this(position, name, null, null);
    }

    /**
     * Kích hoạt hiệu ứng cơ bản khi người chơi dừng chân tại ô này.
     */
    @Override
    public void applyEffect(Player p) {
        applyEffect(p, null, null);
    }

    /**
     * Kích hoạt hiệu ứng đầy đủ khi có ngữ cảnh danh sách người chơi và bàn cờ.
     * @return Lá bài vừa rút được (hoặc null nếu không có bộ bài)
     */
    public Card applyEffect(Player p, List<Player> allPlayers, Board board) {
        System.out.println(p.getName() + " dừng chân tại " + name);
        if (deck == null) {
            System.out.println("  [Thông báo] Ô bài này hiện chưa được gán bộ bài.");
            return null;
        }

        Card card = deck.drawCard();
        if (card != null) {
            this.lastDrawnCard = card;
            System.out.println("  [Rút bài] " + card);

            // Thực thi hiệu ứng thẻ bài
            card.applyEffect(p, allPlayers, board);

            // Nếu người chơi không giữ lại (không phải thẻ ra tù), đưa bài về đáy xấp
            if (!card.isKeptByPlayer()) {
                deck.returnCard(card);
            } else {
                System.out.println("  -> " + p.getName() + " đã giữ lại lá bài: " + card.getTitle());
            }
            return card;
        }

        return null;
    }

    // ==========================================
    // GETTER VÀ SETTER
    // ==========================================

    public CardDeck getDeck() {
        return deck;
    }

    public void setDeck(CardDeck deck) {
        this.deck = deck;
        if (deck != null && this.cardType == null) {
            this.cardType = deck.getType();
        }
    }

    public CardType getCardType() {
        return cardType;
    }

    public void setCardType(CardType cardType) {
        this.cardType = cardType;
    }

    public Card getLastDrawnCard() {
        return lastDrawnCard;
    }
}
