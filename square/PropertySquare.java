package ProjectOop.square;

import ProjectOop.player.*;

public class PropertySquare extends AssetSquare {
    private static final int[] RENT_MULTIPLIERS = {1, 5, 15, 36, 44, 52}; // bảng giá nhân giá theo cấp (nên cân bằng lại)

    private int baseRent; // Tiền thuê gốc (chưa xây nhà)
    private int houseLevel; // 0: đất trống, 1-4: số nhà, 5: khách sạn
    private int houseCost; // Giá nâng cấp mỗi cấp nhà/khách sạn

    //1. Constructor
    public PropertySquare(int position, String name, int price, int baseRent, int houseCost) {
        super(position, name, price);
        this.baseRent = baseRent;
        this.houseCost = houseCost;
        this.houseLevel = 0;
    }

    //2. Tính tiền thuê nhà
    public int getRent () {
        if (houseLevel < 0 || houseLevel >= RENT_MULTIPLIERS.length) { return baseRent; } // Tránh lỗi truy cập ngoài mảng (nếu có)
        return baseRent * RENT_MULTIPLIERS[houseLevel];
    }

    //3. Hiệu ứng xử lý khi có người đặt chân vào ô đất
    @Override
    public void applyEffect(Player p) {
        Player owner = getOwner();
        if(owner != null && p != owner) {
            int rent = getRent();
            if(p.deductMoney(rent)) {
                owner.addMoney(rent);
            }
            else {
                owner.addMoney(p.getBalance());
                p.deductMoney(p.getBalance());
                p.setBankrupt(true);
            }
        }
    }

    //4. Các hàm xử lý cho lựa chọn của người chơi
    // Logic cho tương tác cài sau khi có UI

    
    // Thực hiện mua đất
    public boolean buyProperty(Player p) {
        return buyAsset(p);
    }

    // Kiểm tra có thể nâng cáp
    public boolean canUpgrade(Player p) {
        return getOwner() == p && houseLevel < 5 && p.getBalance() >= houseCost;
    }
    
    // Thực hiện nâng cấp nhà/khách sạn (tạm thời nâng 1 cấp 1 lần)
    public boolean upgrade(Player p) {
        if (canUpgrade(p)) {
            p.deductMoney(houseCost);
            houseLevel++;
            return true;
        }
        return false;
    }

    //5. GETTER và SETTER
    public int getHouseLevel() { return houseLevel; }
    public int getHouseCost() { return houseCost; }

}
