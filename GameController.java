package ProjectOop;
import ProjectOop.dice.dice;
import ProjectOop.player.Player;

public class GameController {
    public static void main(String[] arrgs)
    {
        dice dice1 = new dice();
        Player p = new Player("Player");
        int diceRoll = dice1.roll();
        p.setLastDiceRoll(diceRoll);
        System.out.println(diceRoll);
    }
}
