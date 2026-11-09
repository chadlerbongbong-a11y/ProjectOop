package ProjectOop;

import ProjectOop.dice.Dice;
import ProjectOop.player.Player;

public class GameController {
    public static void main(String[] args) {
        Dice dice = new Dice();
        Player p = new Player("Player");
        int totalRoll = dice.roll();

        p.setLastDiceRoll(totalRoll);
        System.out.println("Die 1: " + dice.getDie1());
        System.out.println("Die 2: " + dice.getDie2());
        System.out.println("Total: " + totalRoll);
        System.out.println("Is Double: " + dice.isDouble());
    }
}
