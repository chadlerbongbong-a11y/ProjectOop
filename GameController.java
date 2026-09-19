package ProjectOop;
import ProjectOop.dice.dice;

public class GameController {
    public static void main(String[] arrgs)
    {
        dice dice1 = new dice();
        System.out.println(dice1.getDiceValue());
    }
}
