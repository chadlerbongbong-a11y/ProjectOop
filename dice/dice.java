package ProjectOop.dice;
public class dice {
    
    public int roll()
    {
        return rollDie() + rollDie();
    }

    private int rollDie()
    {
        return (int)(Math.random() *6) +1;
    }
}
