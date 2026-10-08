package ProjectOop.square;
import  ProjectOop.player.*;
import ProjectOop.square.Square;

public class TaxSquare extends Square {
    private int taxAmount;
    // Constructor
    public TaxSquare(int position, String name, int taxAmount) {
        super(position,name);
        this.taxAmount = taxAmount;
    }
    @Override 
    // Ham tru tien
     public void applyEffect(Player p) {
        p.deductMoney(taxAmount);
    }
    // Ham tra ve tien thue
    public int getTaxAmount() {
        return taxAmount;
    }
    
}
