package campusconnect.ui;

import java.awt.*;
import javax.swing.JPanel;

/** Warm gradient with soft colour glows, seen through the translucent surfaces above it. */
class Backdrop extends JPanel {
    Backdrop() {
        super(new BorderLayout());
    }

    @Override protected void paintComponent(Graphics graphics) {
        Graphics2D g = Theme.smooth(graphics);
        int w = getWidth(), h = getHeight();
        g.setPaint(new GradientPaint(0, 0, Theme.BG, w, h, Theme.blend(Theme.BG, Theme.ACCENT, Theme.dark() ? 0.08f : 0.07f)));
        g.fillRect(0, 0, w, h);
        glow(g, w * 0.85f, h * 0.05f, w * 0.45f, Theme.ACCENT, Theme.dark() ? 120 : 100);
        glow(g, w * 0.2f, h * 0.95f, w * 0.45f, Theme.dark() ? new Color(0x7C8798) : new Color(0x59616E), Theme.dark() ? 80 : 65);
        glow(g, w * 0.55f, h * 0.45f, w * 0.32f, Theme.START, Theme.dark() ? 35 : 40);
        g.dispose();
    }

    private static void glow(Graphics2D g, float x, float y, float radius, Color c, int alpha) {
        if (radius <= 0) return;
        g.setPaint(new RadialGradientPaint(x, y, radius, new float[]{0, 1},
                new Color[]{Theme.alpha(c, alpha), Theme.alpha(c, 0)}));
        g.fillRect((int) (x - radius), (int) (y - radius), (int) (radius * 2), (int) (radius * 2));
    }
}
