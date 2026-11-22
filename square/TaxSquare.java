package ProjectOop.square;
import  ProjectOop.player.*;


public class TaxSquare extends Square {
    private int taxAmount;
    // Constructor
    public TaxSquare(int position, String name, int taxAmount) {
        super(position,name);
        this.taxAmount = taxAmount;
    }
    @Override
    public void applyEffect(Player p) {
        // Trừ đủ tiền thuế (cho phép số dư âm tạm thời để GameController cưỡng chế xoay vốn / phá sản)
        p.deductMoney(taxAmount);
    }

    // Ham trả về tiền thuế
    public int getTaxAmount() {
        return taxAmount;
    }
}
