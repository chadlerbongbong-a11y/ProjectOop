package ProjectOop.ui;

import ProjectOop.player.Player;
import ProjectOop.square.AssetSquare;
import ProjectOop.square.PropertySquare;
import ProjectOop.square.RailroadSquare;
import ProjectOop.square.UtilitySquare;

import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Font;
import java.awt.FontMetrics;
import java.awt.GradientPaint;
import java.awt.Graphics2D;
import java.awt.GraphicsEnvironment;
import java.awt.geom.AffineTransform;
import java.awt.image.BufferedImage;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;

/**
 * Thư viện hàm vẽ Java2D dùng chung (font chữ, nút 3D, khung kính, chữ viền, format nhãn hiển thị).
 */
public final class UIRenderer {

    public static final int LOGICAL_W = 1280;
    public static final int LOGICAL_H = 720;
    public static final int FULL_HD_W = 1920;
    public static final int FULL_HD_H = 1080;

    private static String resolvedUiFontFamily = null;
    private static String resolvedSymbolFontFamily = null;

    public static final Font F_BIG = uiFont(Font.BOLD, 30);
    public static final Font F_TITLE = uiFont(Font.BOLD, 22);
    public static final Font F_MED = uiFont(Font.BOLD, 17);
    public static final Font F_SMALL = uiFont(Font.BOLD, 14);
    public static final Font F_TINY = uiFont(Font.BOLD, 12);

    private UIRenderer() {}

    public static String getUiFontFamily() {
        if (resolvedUiFontFamily != null) {
            return resolvedUiFontFamily;
        }
        String[] preferred = {"Segoe UI", "Tahoma", "Verdana", Font.DIALOG};
        String[] available = GraphicsEnvironment.getLocalGraphicsEnvironment().getAvailableFontFamilyNames();
        Set<String> availSet = new HashSet<>();
        for (String name : available) {
            availSet.add(name.toLowerCase(Locale.ROOT));
        }
        for (String cand : preferred) {
            if (availSet.contains(cand.toLowerCase(Locale.ROOT))) {
                resolvedUiFontFamily = cand;
                return resolvedUiFontFamily;
            }
        }
        resolvedUiFontFamily = Font.DIALOG;
        return resolvedUiFontFamily;
    }

    public static String getSymbolFontFamily() {
        if (resolvedSymbolFontFamily != null) {
            return resolvedSymbolFontFamily;
        }
        String[] available = GraphicsEnvironment.getLocalGraphicsEnvironment().getAvailableFontFamilyNames();
        Set<String> availSet = new HashSet<>();
        for (String name : available) {
            availSet.add(name.toLowerCase(Locale.ROOT));
        }
        for (String cand : new String[]{"Segoe UI Symbol", Font.SANS_SERIF}) {
            if (availSet.contains(cand.toLowerCase(Locale.ROOT))) {
                resolvedSymbolFontFamily = cand;
                return resolvedSymbolFontFamily;
            }
        }
        resolvedSymbolFontFamily = Font.SANS_SERIF;
        return resolvedSymbolFontFamily;
    }

    public static Font uiFont(int style, int size) {
        return new Font(getUiFontFamily(), style, size);
    }

    public static Font symbolFont(Font primary) {
        return new Font(getSymbolFontFamily(), primary.getStyle(), primary.getSize());
    }

    public static int measureSmartWidth(Graphics2D g, Font baseFont, String text) {
        if (text == null || text.isEmpty()) return 0;
        if (baseFont.canDisplayUpTo(text) == -1) {
            return g.getFontMetrics(baseFont).stringWidth(text);
        }
        Font symFont = symbolFont(baseFont);
        int width = 0;
        int len = text.length();
        int i = 0;
        while (i < len) {
            boolean useBase = baseFont.canDisplay(text.codePointAt(i));
            int start = i;
            while (i < len) {
                int cp = text.codePointAt(i);
                if (baseFont.canDisplay(cp) != useBase) break;
                i += Character.charCount(cp);
            }
            Font segFont = useBase ? baseFont : symFont;
            width += g.getFontMetrics(segFont).stringWidth(text.substring(start, i));
        }
        return width;
    }

    public static void drawSmartString(Graphics2D g, String text, int x, int y, Font baseFont) {
        if (text == null || text.isEmpty()) return;
        if (baseFont.canDisplayUpTo(text) == -1) {
            g.setFont(baseFont);
            g.drawString(text, x, y);
            return;
        }
        Font symFont = symbolFont(baseFont);
        int curX = x;
        int len = text.length();
        int i = 0;
        while (i < len) {
            boolean useBase = baseFont.canDisplay(text.codePointAt(i));
            int start = i;
            while (i < len) {
                int cp = text.codePointAt(i);
                if (baseFont.canDisplay(cp) != useBase) break;
                i += Character.charCount(cp);
            }
            String seg = text.substring(start, i);
            Font segFont = useBase ? baseFont : symFont;
            g.setFont(segFont);
            g.drawString(seg, curX, y);
            curX += g.getFontMetrics(segFont).stringWidth(seg);
        }
        g.setFont(baseFont);
    }

    public static List<String> wrapText(String text, FontMetrics fm, int maxWidth) {
        List<String> lines = new ArrayList<>();
        if (text == null || text.isEmpty()) return lines;
        String[] words = text.split("\\s+");
        StringBuilder cur = new StringBuilder();
        for (String w : words) {
            if (cur.length() == 0) {
                cur.append(w);
            } else if (fm.stringWidth(cur + " " + w) <= maxWidth) {
                cur.append(' ').append(w);
            } else {
                lines.add(cur.toString());
                cur = new StringBuilder(w);
            }
        }
        if (cur.length() > 0) lines.add(cur.toString());
        return lines;
    }

    public static void drawSharpImage(Graphics2D g, AssetLoader assets, BufferedImage img, int x, int y, int w, int h) {
        if (img == null || w <= 0 || h <= 0) return;
        AffineTransform tx = g.getTransform();
        double sx = Math.hypot(tx.getScaleX(), tx.getShearY());
        double sy = Math.hypot(tx.getShearX(), tx.getScaleY());
        int pxW = Math.max(1, (int) Math.round(w * sx));
        int pxH = Math.max(1, (int) Math.round(h * sy));
        BufferedImage sharp = assets.getScaled(img, pxW, pxH);
        g.drawImage(sharp, x, y, w, h, null);
    }

    public static void applyTransform(Graphics2D g, Hotspot h, Runnable action) {
        Graphics2D g2 = (Graphics2D) g.create();
        double cx = h.bounds.getCenterX();
        double cy = h.bounds.getCenterY();
        g2.translate(cx, cy);
        g2.scale(h.scale, h.scale);
        g2.translate(-cx, -cy);
        action.run();
        if (h.hover > 0.05f) {
            g2.setColor(new Color(255, 255, 255, (int) (45 * h.hover)));
            g2.setStroke(new BasicStroke(2.5f));
            g2.drawRoundRect((int) h.bounds.getX(), (int) h.bounds.getY(),
                    (int) h.bounds.getWidth(), (int) h.bounds.getHeight(), 16, 16);
        }
        g2.dispose();
    }

    public static void drawButton3D(Graphics2D g, Hotspot h, String text, Color baseColor, boolean brightBorder) {
        applyTransform(g, h, () -> {
            int x = (int) h.bounds.getX(), y = (int) h.bounds.getY();
            int w = (int) h.bounds.getWidth(), height = (int) h.bounds.getHeight();
            g.setColor(new Color(0, 0, 0, 105));
            g.fillRoundRect(x + 2, y + 5, w - 4, height - 4, 16, 16);
            g.setPaint(new GradientPaint(x, y, baseColor.brighter(), x, y + height - 4, baseColor.darker()));
            g.fillRoundRect(x, y, w, height - 4, 16, 16);
            g.setColor(brightBorder ? new Color(255, 240, 165, 220) : new Color(130, 150, 175, 160));
            g.setStroke(new BasicStroke(brightBorder ? 2.2f : 1.5f));
            g.drawRoundRect(x, y, w, height - 4, 16, 16);
            Font f = (height >= 64) ? F_TITLE : (height >= 44 ? F_MED : F_SMALL);
            while (f.getSize() > 12 && measureSmartWidth(g, f, text) > w - 18) {
                f = uiFont(f.getStyle(), f.getSize() - 1);
            }
            drawCenteredOutlinedText(g, text, x, y, w, height - 4, f, Color.WHITE, Color.BLACK);
        });
    }

    public static void drawRoundedGlassPanel(Graphics2D g, int x, int y, int w, int h, int arc, Color bg, Color border) {
        g.setColor(bg);
        g.fillRoundRect(x, y, w, h, arc, arc);
        g.setColor(border);
        g.setStroke(new BasicStroke(2f));
        g.drawRoundRect(x, y, w, h, arc, arc);
    }

    public static void drawOutlinedText(Graphics2D g, String text, int x, int y, Font font, Color fill, Color stroke) {
        if (text == null) return;
        g.setFont(font);
        if (font.getSize() < 22) {
            Color shadow = new Color(stroke.getRed(), stroke.getGreen(), stroke.getBlue(), 200);
            g.setColor(shadow);
            drawSmartString(g, text, x + 1, y + 1, font);
            drawSmartString(g, text, x, y + 1, font);
        } else {
            g.setColor(stroke);
            drawSmartString(g, text, x - 1, y, font);
            drawSmartString(g, text, x + 1, y, font);
            drawSmartString(g, text, x, y - 1, font);
            drawSmartString(g, text, x, y + 1, font);
            g.setColor(new Color(0, 0, 0, 150));
            drawSmartString(g, text, x + 1, y + 2, font);
        }
        g.setColor(fill);
        drawSmartString(g, text, x, y, font);
    }

    public static void drawCenteredOutlinedText(Graphics2D g, String text, int x, int y, int w, int h,
                                                Font font, Color fill, Color stroke) {
        if (text == null) return;
        g.setFont(font);
        FontMetrics fm = g.getFontMetrics();
        int tx = x + (w - measureSmartWidth(g, font, text)) / 2;
        int ty = y + (h - fm.getHeight()) / 2 + fm.getAscent();
        drawOutlinedText(g, text, tx, ty, font, fill, stroke);
    }

    public static String formatAssetRentLabel(AssetSquare asset, Player viewer) {
        if (asset == null) return "$0";
        if (asset.isMortgaged()) return "$0 (Thế chấp)";
        if (asset instanceof PropertySquare) {
            return "$" + asset.calculateRent(viewer);
        }
        if (asset instanceof RailroadSquare) {
            if (asset.getOwner() == null) return "$25–$200";
            return "$" + asset.calculateRent(viewer);
        }
        if (asset instanceof UtilitySquare) {
            Player owner = asset.getOwner();
            if (owner == null) return "4×/10× xúc xắc";
            int count = 0;
            for (AssetSquare a : owner.getOwnedAssets()) {
                if (a instanceof UtilitySquare) count++;
            }
            return (count >= 2 ? "10×" : "4×") + " xúc xắc";
        }
        return "$" + asset.calculateRent(viewer);
    }

    public static String formatPropertyLevelShort(PropertySquare prop) {
        if (prop.getOwner() == null) return "Cấp 0 (Chưa sở hữu)";
        return switch (prop.getHouseLevel()) {
            case 0 -> "Đất trống (0 nhà)";
            case 1, 2, 3, 4 -> "Nhà cấp " + prop.getHouseLevel();
            case 5 -> "Khách sạn";
            default -> "Cấp " + prop.getHouseLevel();
        };
    }

    public static String formatPropertyLevelFull(PropertySquare prop) {
        if (prop.getOwner() == null) return "Cấp 0: Chưa thuộc sở hữu";
        return switch (prop.getHouseLevel()) {
            case 0 -> "Đã mua đất (0 nhà)";
            case 1 -> "Cấp 1: 1 Nhà";
            case 2 -> "Cấp 2: 2 Nhà";
            case 3 -> "Cấp 3: 3 Nhà";
            case 4 -> "Cấp 4: 4 Nhà";
            case 5 -> "Cấp 5: Khách sạn";
            default -> "Cấp " + prop.getHouseLevel();
        };
    }
}
