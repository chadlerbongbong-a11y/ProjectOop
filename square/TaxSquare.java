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
    // Hàm trừ tiền
     public void applyEffect(Player p) {
        // Để tạm bankrupt như này
        if (p.deductMoney(taxAmount)) {}
        else {
            p.deductMoney(p.getBalance());
            p.setBankrupt(true);
        }
    }

    // Ham trả về tiền thuế
    public int getTaxAmount() {
        return taxAmount;
    }
}
