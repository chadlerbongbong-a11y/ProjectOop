package ProjectOop.square;

import ProjectOop.player.*;

public class UtilitySquare extends AssetSquare {
    public static final int UTILITY_PRICE = 150; // Giá mua của công ty tiện ích
    private static final int ONE_UTILITY_MULTIPLIER = 4; // Hệ số nhân tiền thuê khi chủ sở hữu có 1 công ty tiện ích
    private static final int BOTH_UTILITIES_MULTIPLIER = 10; // Hệ số nhân tiền thuê khi chủ sở hữu có cả 2 công ty tiện ích

    public UtilitySquare(int position, String name, int price) {
        super(position, name, price);
    }

    public UtilitySquare(int position, String name) {
        this(position, name, UTILITY_PRICE);
    }

    // 1. Hàm tính tiền thuê dựa trên số lượng công ty tiện ích mà chủ sở hữu sở hữu
    @Override
    public int calculateRent(Player visitor) {
        int utilityCount = countOwnedUtilities();
        int diceRoll = visitor.getLastDiceRoll();

        // Phép toán 3 ngôi xác định xem hệ số cần dùng
        int multiplier = utilityCount == 2 ? BOTH_UTILITIES_MULTIPLIER : ONE_UTILITY_MULTIPLIER;
        return diceRoll * multiplier;
    }

    // Hàm phụ trợ nội bộ để đếm số tiện ích chủ sở hữu đang có
    private int countOwnedUtilities() {
        Player owner = getOwner();
        if (owner == null) return 0;

        int count = 0;
        for (AssetSquare asset : owner.getOwnedAssets()) {
            if (asset instanceof UtilitySquare) {
                count++;
            }
        }
        return count;
    }

}
