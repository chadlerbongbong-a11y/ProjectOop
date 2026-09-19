package ProjectOop.dice;
public class dice {
    
    int DiceValue = (int)(Math.random() *6) +1;
    public int getDiceValue()
    {
        return DiceValue;
    }
}
