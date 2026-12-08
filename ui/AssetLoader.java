package ProjectOop.ui;

import ProjectOop.card.Card;
import ProjectOop.square.ColorGroup;

import javax.imageio.ImageIO;
import java.awt.Color;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.image.BufferedImage;
import java.io.File;
import java.io.IOException;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.Map;

/**
 * Helper tải, chuẩn hóa đường dẫn và cache hình ảnh tài nguyên theo từng package.
 */
public class AssetLoader {

    public static final String[] TOKEN_FILES = {
        "player/assets/player_1_blue.png",
        "player/assets/player_2_green.png",
        "player/assets/player_3_red.png",
        "player/assets/player_4_yellow.png",
        "player/assets/player_5_purple.png",
        "player/assets/player_6_orange.png"
    };

    public static final Color[] TOKEN_COLORS = {
        new Color(45, 145, 255),
        new Color(45, 195, 95),
        new Color(235, 65, 65),
        new Color(245, 195, 35),
        new Color(165, 85, 240),
        new Color(245, 130, 35)
    };

    public static final String[] TOKEN_NAMES = {
        "Xanh Dương", "Xanh Lá", "Đỏ", "Vàng", "Tím", "Cam"
    };

    public static final String[] UPRIGHT_CARD_FILES = {
        "square/assets/cells_40_upright/o_00_go.png",
        "square/assets/cells_40_upright/o_01_tuyen_quang.png",
        "square/assets/cells_40_upright/o_02_khi_van.png",
        "square/assets/cells_40_upright/o_03_lang_son.png",
        "square/assets/cells_40_upright/o_04_thue_thu_nhap.png",
        "square/assets/cells_40_upright/o_05_ga_lao_cai.png",
        "square/assets/cells_40_upright/o_06_thai_nguyen.png",
        "square/assets/cells_40_upright/o_07_co_hoi.png",
        "square/assets/cells_40_upright/o_08_bac_ninh.png",
        "square/assets/cells_40_upright/o_09_phu_tho.png",
        "square/assets/cells_40_upright/o_10_nha_tu.png",
        "square/assets/cells_40_upright/o_11_hai_phong.png",
        "square/assets/cells_40_upright/o_12_dien_luc_evn.png",
        "square/assets/cells_40_upright/o_13_hung_yen.png",
        "square/assets/cells_40_upright/o_14_ninh_binh.png",
        "square/assets/cells_40_upright/o_15_ga_nam_dinh.png",
        "square/assets/cells_40_upright/o_16_thanh_hoa.png",
        "square/assets/cells_40_upright/o_17_khi_van.png",
        "square/assets/cells_40_upright/o_18_nghe_an.png",
        "square/assets/cells_40_upright/o_19_ha_tinh.png",
        "square/assets/cells_40_upright/o_20_bai_do_xe.png",
        "square/assets/cells_40_upright/o_21_hue.png",
        "square/assets/cells_40_upright/o_22_co_hoi.png",
        "square/assets/cells_40_upright/o_23_da_nang.png",
        "square/assets/cells_40_upright/o_24_nha_trang.png",
        "square/assets/cells_40_upright/o_25_ga_quy_nhon.png",
        "square/assets/cells_40_upright/o_26_da_lat.png",
        "square/assets/cells_40_upright/o_27_lam_dong.png",
        "square/assets/cells_40_upright/o_28_nuoc_sach_sai_gon.png",
        "square/assets/cells_40_upright/o_29_gia_lai.png",
        "square/assets/cells_40_upright/o_30_vao_tu.png",
        "square/assets/cells_40_upright/o_31_binh_duong.png",
        "square/assets/cells_40_upright/o_32_can_tho.png",
        "square/assets/cells_40_upright/o_33_khi_van.png",
        "square/assets/cells_40_upright/o_34_vung_tau.png",
        "square/assets/cells_40_upright/o_35_ga_sai_gon.png",
        "square/assets/cells_40_upright/o_36_co_hoi.png",
        "square/assets/cells_40_upright/o_37_tp_ho_chi_minh.png",
        "square/assets/cells_40_upright/o_38_thue_cao_cap.png",
        "square/assets/cells_40_upright/o_39_ha_noi.png"
    };

    private final File projectRoot;
    private final Map<String, BufferedImage> cache = new HashMap<>();
    private final Map<String, BufferedImage> scaledCache = new LinkedHashMap<>(256, 0.75f, true) {
        @Override
        protected boolean removeEldestEntry(Map.Entry<String, BufferedImage> eldest) {
            return size() > 256;
        }
    };

    public AssetLoader() {
        this.projectRoot = findProjectRoot();
    }

    public File getProjectRoot() {
        return projectRoot;
    }

    public static Color awtColorFor(ColorGroup cg) {
        if (cg == null) return new Color(110, 125, 145);
        return switch (cg) {
            case BROWN -> new Color(139, 69, 19);
            case LIGHT_BLUE -> new Color(105, 185, 225);
            case PINK -> new Color(219, 60, 145);
            case ORANGE -> new Color(245, 140, 25);
            case RED -> new Color(220, 40, 40);
            case YELLOW -> new Color(225, 190, 20);
            case GREEN -> new Color(34, 155, 70);
            case DARK_BLUE -> new Color(25, 95, 195);
        };
    }

    private File findProjectRoot() {
        String[] candidates = {
            ".",
            "ProjectOop",
            ".."
        };
        for (String c : candidates) {
            File f = new File(c);
            if (isProjectRoot(f)) {
                return f;
            }
        }
        try {
            File codeLoc = new File(AssetLoader.class.getProtectionDomain().getCodeSource().getLocation().toURI());
            File cur = codeLoc.isDirectory() ? codeLoc : codeLoc.getParentFile();
            for (int i = 0; i < 4 && cur != null; i++) {
                if (isProjectRoot(cur)) {
                    return cur;
                }
                cur = cur.getParentFile();
            }
        } catch (Exception ignored) {
        }
        return new File(".");
    }

    private boolean isProjectRoot(File dir) {
        return dir != null
                && new File(dir, "board").isDirectory()
                && new File(dir, "square").isDirectory();
    }

    private File resolveAssetFile(String relativePath) {
        File direct = new File(projectRoot, relativePath);
        if (direct.exists()) return direct;

        String mapped = relativePath;
        if (!relativePath.contains("/assets/")) {
            if (relativePath.startsWith("board/")) {
                mapped = "board/assets/" + relativePath.substring("board/".length());
            } else if (relativePath.startsWith("player/")) {
                mapped = "player/assets/" + relativePath.substring("player/".length());
            } else if (relativePath.startsWith("dice/")) {
                mapped = "dice/assets/" + relativePath.substring("dice/".length());
            } else if (relativePath.startsWith("squares/")) {
                mapped = "square/assets/" + relativePath.substring("squares/".length());
            } else if (relativePath.startsWith("square/")) {
                mapped = "square/assets/" + relativePath.substring("square/".length());
            } else if (relativePath.startsWith("buildings/")) {
                mapped = "square/assets/" + relativePath.substring("buildings/".length());
            } else if (relativePath.startsWith("cards/")) {
                mapped = "card/assets/" + relativePath.substring("cards/".length());
            } else if (relativePath.startsWith("card/")) {
                mapped = "card/assets/" + relativePath.substring("card/".length());
            }
        }
        return new File(projectRoot, mapped);
    }

    public BufferedImage get(String relativePath) {
        if (relativePath == null) return null;
        if (cache.containsKey(relativePath)) return cache.get(relativePath);
        File f = resolveAssetFile(relativePath);
        if (!f.exists()) {
            cache.put(relativePath, null);
            return null;
        }
        try {
            BufferedImage img = ImageIO.read(f);
            cache.put(relativePath, img);
            return img;
        } catch (IOException e) {
            cache.put(relativePath, null);
            return null;
        }
    }

    public String getCardImagePath(Card drawn, boolean isChance) {
        String candidate = (drawn != null) ? ("card/assets/" + drawn.getId() + ".png") : null;
        if (candidate != null && get(candidate) != null) {
            return candidate;
        }
        return isChance ? "card/assets/card_template_chance.png" : "card/assets/card_template_chest.png";
    }

    public BufferedImage getScaled(BufferedImage src, int targetW, int targetH) {
        if (src == null || targetW <= 0 || targetH <= 0) {
            return src;
        }
        if (src.getWidth() == targetW && src.getHeight() == targetH) {
            return src;
        }
        String key = System.identityHashCode(src) + "@" + targetW + "x" + targetH;
        BufferedImage cached = scaledCache.get(key);
        if (cached != null) {
            return cached;
        }

        BufferedImage current = src;
        int cw = src.getWidth();
        int ch = src.getHeight();

        while (cw / 2 >= targetW && ch / 2 >= targetH) {
            cw = Math.max(targetW, cw / 2);
            ch = Math.max(targetH, ch / 2);
            BufferedImage next = new BufferedImage(cw, ch, BufferedImage.TYPE_INT_ARGB);
            Graphics2D g2 = next.createGraphics();
            g2.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_BILINEAR);
            g2.setRenderingHint(RenderingHints.KEY_RENDERING, RenderingHints.VALUE_RENDER_QUALITY);
            g2.setRenderingHint(RenderingHints.KEY_ALPHA_INTERPOLATION, RenderingHints.VALUE_ALPHA_INTERPOLATION_QUALITY);
            g2.drawImage(current, 0, 0, cw, ch, null);
            g2.dispose();
            current = next;
        }

        if (cw != targetW || ch != targetH) {
            BufferedImage fin = new BufferedImage(targetW, targetH, BufferedImage.TYPE_INT_ARGB);
            Graphics2D g2 = fin.createGraphics();
            g2.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_BICUBIC);
            g2.setRenderingHint(RenderingHints.KEY_RENDERING, RenderingHints.VALUE_RENDER_QUALITY);
            g2.setRenderingHint(RenderingHints.KEY_ALPHA_INTERPOLATION, RenderingHints.VALUE_ALPHA_INTERPOLATION_QUALITY);
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            g2.drawImage(current, 0, 0, targetW, targetH, null);
            g2.dispose();
            current = fin;
        }

        scaledCache.put(key, current);
        return current;
    }
}
