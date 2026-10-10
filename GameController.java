package ProjectOop;
import ProjectOop.dice.Dice;
import ProjectOop.player.Player;

public class GameController {
    public static void main(String[] args)
    {
        Dice dice1 = new Dice();
        Dice dice2 = new Dice();
        Player p = new Player("Player");
        int dice1Roll = dice1.roll();
        int dice2Roll = dice2.roll();

        p.setLastDiceRoll(dice1Roll + dice2Roll);
        System.out.println("Dice1: " + dice1Roll);
        System.out.println("Dice2: " + dice2Roll);
        System.out.println(dice1Roll + dice2Roll);
    }
}
