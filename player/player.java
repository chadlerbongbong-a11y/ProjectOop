package ProjectOop.player;

import java.util.ArrayList;
import java.util.List;
import java.util.Properties;

public class player {

    //1.Thông tin ban đầu
    public String name;
    private int balance ;
    public int position;
    private boolean isBankrupt;

    //2.Tài sản
    private List<PropertySquare> ownedProperties;
    private int getOutOfJailFreeTickets;

    //3.Đi tù
    private boolean inJail;
    private int turnsInJail;

    //4.constructor của 1 player
    public player(String name)
    {
        this.name =name;
        this.position =0 ;
        this.balance = 200;
        this.isBankrupt = false ;
        this.inJail = false ;
        this.ownedProperties = new ArrayList<>();
    }

    //5.di chuyển
    public void move(int step)
    {
        int newPosition =  position += step;//xử lý qua trung gian để tránh bị lỗi thôi
        if( newPosition >=40){
            passGo();
        }
        position = newPosition % 40;
    }
    public void passGo()//để riêng vì có thể sẽ có thẻ tới ô bắt đầu
    {
        balance +=200;
        System.out.println(this.name + "đã đi hết 40 ô");
    }
    //6.tài chính
    public void addMoney(int amount)//tăng tiền
    {
        this.balance+= amount;
    }
    public boolean deductMoney(int amount)//trừ tiền
    {
        if(this.balance > amount){
            this.balance -= amount;
            return true;
        }
        return false;
    }
    public void buyProperties(PropertiesSquare property)// cái này đợi gói Square
    {
        /*cái này nếu lần 1 thì chỉ được mua 1 , nếu vào trùng sau thì sẽ nâng cấp nếu muốn hay không
       với cả 4 lần nâng cấp sẽ thành khách sạn với giá cao gấp đôi và không nâng khách sạn nữa()
       có cả mua bán nhà nữa cơ, nma t vẫn chưa làm vì đợi square
        */
    }

    //7.GETTER và SETTER
    public String getName() { return name; }
    public int getBalance() { return balance; }
    public int getPosition() { return position; }
    public boolean isBankrupt() { return isBankrupt; }
}
