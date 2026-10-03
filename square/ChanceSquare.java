package ProjectOop.square;
import ProjectOop.player.*;

public class ChanceSquare extends Square {
    // Constructor
    public ChanceSquare(int position, String name) {
        super(position, name);
    }

    @Override
    public void applyEffect(Player p) {
        System.out.println(p.getName() + "landed on" + name);
    }

}