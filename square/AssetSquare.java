package ProjectOop.square;

import ProjectOop.player.*;

public abstract class AssetSquare extends Square {
    private final int price; // Giá mua của ô tài sản
    private Player owner; // Chủ sở hữu của ô tài sản
    public AssetSquare(int position, String name, int price) {
        super(position, name);
        this.price = price;
        this.owner = null;
    }

    // Hàm abstract tính tiền thuê nhà
    public abstract int calculateRent(Player visitor);

    @Override
    public void applyEffect(Player p) {
        if (owner != null && p != owner) {
            int rent = calculateRent(p); // Gọi hàm abstract ở đây

            if (p.deductMoney(rent)) {
                owner.addMoney(rent);
            }
            else { // Logic phá sản sau này có thể sẽ khác
                owner.addMoney(p.getBalance());
                p.deductMoney(p.getBalance());
                p.setBankrupt(true);
            }
        }
    }

    // Kiểm tra có thể mua ô này không
    public boolean canBuy(Player p) {
        return owner == null && p.getBalance() >= price;
    }

    public boolean buyAsset(Player p) {
        if (canBuy(p)) {
            p.deductMoney(price);
            this.owner = p;
            p.addAsset(this);
            return true;
        }
        return false;
    }

    // GETTER và SETTER
    public Player getOwner() { return owner; }
    public int getPrice() { return price; }
}
