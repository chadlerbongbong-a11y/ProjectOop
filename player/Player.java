package ProjectOop.player;

import ProjectOop.square.*;
import java.util.ArrayList;
import java.util.List;

public class Player {

    //1.Thông tin ban đầu
    private String name;
    private int balance;
    private int position;
    private boolean isBankrupt;
    private int lastDiceRoll;

    //2.Tài sản
    private List<AssetSquare> ownedAssets;
    private int outOfJailFreeTickets;

    //3.Đi tù
    private boolean inJail;
    private int turnsInJail;

    //4.Constructor của 1 player (khởi tạo đầy đủ)
    public Player(String name)
    {
        this.name = name;
        this.position = 0;
        this.balance = 200; // Tiền bắt đầu sau này cân bằng lại
        this.isBankrupt = false;
        this.lastDiceRoll = 0;

        this.inJail = false;
        this.turnsInJail = 0;

        this.ownedAssets = new ArrayList<>();
        this.outOfJailFreeTickets = 0;
    }

    //5.Di chuyển
    //Mấy hàm này chắc chắn phải sửa
    public void move(int step)
    {
        int newPosition = this.position + step; // không thay đổi position ngay
        if(newPosition >=40){
            passGo();
        }
        this.position = (this.position + step % 40 + 40) % 40;
    }
    public void passGo()//để riêng vì có thể sẽ có thẻ tới ô bắt đầu
    {
        balance += 200;
    }

    //6.Tài chính
    public void addMoney(int amount)//tăng tiền
    {
        this.balance += amount;
    }

    public boolean deductMoney(int amount)//trừ tiền
    {
        if(this.balance >= amount){ //Số dư sẽ trừ cả khi bằng lượng trừ đi
            this.balance -= amount;
            return true;
        }
        return false;
    }

    //7.GETTER và SETTER
    public String getName() { return name; }
    public int getBalance() { return balance; }
    public int getPosition() { return position; }
    public boolean isBankrupt() { return isBankrupt; }
    public int getLastDiceRoll() { return lastDiceRoll; }
    public void setLastDiceRoll(int lastDiceRoll) { this.lastDiceRoll = lastDiceRoll; }

    public void setName(String name) { this.name = name; }
    public void setPosition(int position) { this.position = position;}

    //Các phương thức cho ô Jail
    public boolean isInJail() { return inJail; }
    public void setInJail(boolean inJail) { this.inJail = inJail; }
    public int getTurnsInJail() { return turnsInJail; }
    public void setTurnsInJail(int turnsInJail) { this.turnsInJail = turnsInJail; }

    //Các phương thức tài sản
    public void setBankrupt(boolean isBankrupt) { this.isBankrupt = isBankrupt; }
    public List<AssetSquare> getOwnedAssets() { return ownedAssets; }
    public void addAsset(AssetSquare asset) {
        this.ownedAssets.add(asset);
    }
    public boolean removeAsset(AssetSquare asset) {
        return this.ownedAssets.remove(asset);
    }

    // Quản lý ô đất theo nhóm màu
    public List<PropertySquare> getOwnedPropertiesByColorGroup(ColorGroup colorGroup) {
        List<PropertySquare> result = new ArrayList<>();
        if (colorGroup == null) return result;
        for (AssetSquare asset : ownedAssets) {
            if (asset instanceof PropertySquare) {
                PropertySquare prop = (PropertySquare) asset;
                if (prop.getColorGroup() == colorGroup) {
                    result.add(prop);
                }
            }
        }
        return result;
    }

    public boolean hasFullColorGroup(ColorGroup colorGroup) {
        if (colorGroup == null) return false;
        return getOwnedPropertiesByColorGroup(colorGroup).size() == colorGroup.getTotalProperties();
    }

    // Quản lý tài sản thế chấp
    public List<AssetSquare> getMortgagedAssets() {
        List<AssetSquare> result = new ArrayList<>();
        for (AssetSquare asset : ownedAssets) {
            if (asset.isMortgaged()) {
                result.add(asset);
            }
        }
        return result;
    }

    //Quản lý thẻ ra tù
    public int getOutOfJailTicket() { return outOfJailFreeTickets; }
    public void addOutOfJailTicket() { this.outOfJailFreeTickets++; }
    public boolean useOutOfJailTicket() {
        if(this.outOfJailFreeTickets > 0) {
            this.outOfJailFreeTickets--;
            return true;
        }
        return false;
    }


}
