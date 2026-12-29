package campusconnect.ui;

import java.awt.*;
import javax.swing.JComponent;

/** Small line icons for the question categories. */
class Glyph extends JComponent {
    private final String kind;

    Glyph(String kind) {
        this.kind = kind;
        setPreferredSize(new Dimension(44, 44));
    }

    @Override protected void paintComponent(Graphics graphics) {
        Graphics2D g = Theme.smooth(graphics);
        g.setColor(Theme.TINT);
        g.fillRoundRect(0, 0, 42, 42, 12, 12);
        g.setColor(Theme.ACCENT);
        g.setStroke(new BasicStroke(2.2f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
        switch (kind) {
            case "calendar" -> {
                g.drawRoundRect(10, 12, 22, 20, 4, 4);
                g.drawLine(10, 18, 32, 18);
                g.drawLine(15, 9, 15, 14);
                g.drawLine(27, 9, 27, 14);
            }
            case "registration" -> {
                g.drawRoundRect(12, 9, 18, 24, 3, 3);
                g.drawLine(16, 16, 26, 16);
                g.drawPolyline(new int[]{16, 20, 27}, new int[]{25, 29, 21}, 3);
            }
            case "programs" -> {
                g.drawPolygon(new int[]{8, 21, 34, 21}, new int[]{17, 11, 17, 23}, 4);
                g.drawArc(13, 16, 16, 14, 190, 160);
                g.drawLine(34, 17, 34, 27);
            }
            case "navigation" -> {
                g.drawArc(12, 8, 18, 18, -35, 250);
                g.drawLine(13, 22, 21, 33);
                g.drawLine(29, 22, 21, 33);
                g.fillOval(18, 14, 6, 6);
            }
            case "services" -> {
                g.drawArc(10, 10, 22, 24, 0, 180);
                g.drawRoundRect(9, 22, 6, 10, 3, 3);
                g.drawRoundRect(27, 22, 6, 10, 3, 3);
            }
            case "facilities" -> {
                g.drawPolyline(new int[]{9, 21, 33}, new int[]{19, 10, 19}, 3);
                g.drawRect(12, 19, 18, 13);
                g.drawRect(18, 24, 6, 8);
            }
            default -> {
                g.drawOval(10, 10, 22, 22);
                g.drawPolyline(new int[]{15, 20, 28}, new int[]{21, 26, 17}, 3);
            }
        }
        g.dispose();
    }
}
