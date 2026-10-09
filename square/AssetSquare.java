package ProjectOop.square;

import ProjectOop.player.*;
import player.Player;

public abstract class AssetSquare extends Square {
    private final int price; // Giá mua của ô tài sản
    private Player owner; // Chủ sở hữu của ô tài sản
    public AssetSquare(int position, String name, int price) {
        super(position, name);
        this.price = price;
        this.owner = null;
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
