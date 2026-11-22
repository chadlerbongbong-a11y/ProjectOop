package ProjectOop.ui;

import java.awt.Graphics2D;
import java.awt.geom.Rectangle2D;

/**
 * Vùng tương tác (button / card / ô chọn) trên canvas Java2D kèm hiệu ứng hover/press 60 FPS.
 */
public class Hotspot {
    public interface Renderer {
        void draw(Graphics2D g, Hotspot h);
    }

    public final String id;
    public final Rectangle2D bounds;
    public final Runnable onClick;
    public final Renderer renderer;
    public float scale = 1.0f;
    public float hover = 0.0f;
    public boolean hovered = false;
    public boolean pressed = false;

    public Hotspot(String id, double x, double y, double w, double h, Runnable onClick, Renderer renderer) {
        this.id = id;
        this.bounds = new Rectangle2D.Double(x, y, w, h);
        this.onClick = onClick;
        this.renderer = renderer;
    }

    public void update() {
        float ts = pressed ? 0.95f : (hovered ? 1.05f : 1.0f);
        float th = hovered ? 1.0f : 0.0f;
        scale += (ts - scale) * 0.28f;
        hover += (th - hover) * 0.25f;
    }
}
