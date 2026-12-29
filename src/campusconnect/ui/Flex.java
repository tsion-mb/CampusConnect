package campusconnect.ui;

import java.awt.*;
import javax.swing.*;
import javax.swing.border.EmptyBorder;

/** Width-aware layouts, so wrapped text and card grids resize with the window. */
final class Flex implements LayoutManager {
    private final int minColumn, gap;

    /** minColumn 0 gives one column; otherwise as many columns as fit. */
    private Flex(int minColumn, int gap) {
        this.minColumn = minColumn;
        this.gap = gap;
    }

    static JPanel stack(int gap, Component... children) { return panel(new Flex(0, gap), children); }
    static JPanel grid(int minColumn, int gap, Component... children) { return panel(new Flex(minColumn, gap), children); }

    private static JPanel panel(Flex layout, Component... children) {
        JPanel p = new JPanel(layout);
        p.setOpaque(false);
        for (Component c : children) p.add(c);
        return p;
    }

    /** Rounded white surface. */
    static JPanel card(Component... children) {
        JPanel p = new JPanel(new Flex(0, 8)) {
            @Override protected void paintComponent(Graphics g) {
                Graphics2D g2 = Theme.smooth(g);
                Theme.surface(g2, getWidth(), getHeight(), 22);
                g2.dispose();
            }
        };
        p.setOpaque(false);
        p.setBorder(new EmptyBorder(16, 18, 16, 18));
        for (Component c : children) p.add(c);
        return p;
    }

    static int height(Component c, int width) {
        if (c instanceof Container box && box.getLayout() instanceof Flex f) return f.arrange(box, width, false);
        if (c instanceof JTextArea) c.setSize(width, Short.MAX_VALUE);
        return c.getPreferredSize().height;
    }

    private int arrange(Container box, int width, boolean apply) {
        Insets in = box.getInsets();
        int inner = Math.max(40, width - in.left - in.right);
        int columns = minColumn == 0 ? 1 : Math.max(1, (inner + gap) / (minColumn + gap));
        int w = (inner - gap * (columns - 1)) / columns;
        int y = in.top;
        Component[] all = box.getComponents();
        for (int start = 0; start < all.length; start += columns) {
            int end = Math.min(all.length, start + columns), row = 0;
            for (int i = start; i < end; i++) row = Math.max(row, height(all[i], w));
            if (apply) for (int i = start; i < end; i++) all[i].setBounds(in.left + (i - start) * (w + gap), y, w, row);
            y += row + gap;
        }
        return (all.length == 0 ? y : y - gap) + in.bottom;
    }

    @Override public void layoutContainer(Container c) { arrange(c, c.getWidth(), true); }
    @Override public Dimension preferredLayoutSize(Container c) {
        int w = c.getWidth() > 0 ? c.getWidth() : 600;
        return new Dimension(w, arrange(c, w, false));
    }
    @Override public Dimension minimumLayoutSize(Container c) { return new Dimension(100, 30); }
    @Override public void addLayoutComponent(String name, Component c) { }
    @Override public void removeLayoutComponent(Component c) { }

    /** Vertical scroll pane whose content always matches the viewport width. */
    static JScrollPane scroll(JComponent content) {
        class Page extends JPanel implements Scrollable {
            Page() {
                super(new BorderLayout());
                setOpaque(false);
                add(content, BorderLayout.NORTH);
            }
            public Dimension getPreferredScrollableViewportSize() { return getPreferredSize(); }
            public int getScrollableUnitIncrement(Rectangle r, int o, int d) { return 18; }
            public int getScrollableBlockIncrement(Rectangle r, int o, int d) { return r.height - 40; }
            public boolean getScrollableTracksViewportWidth() { return true; }
            public boolean getScrollableTracksViewportHeight() { return false; }
            @Override public Dimension getPreferredSize() {
                int w = getParent() == null ? 600 : getParent().getWidth();
                return new Dimension(w, Flex.height(content, w));
            }
            @Override public void doLayout() { content.setBounds(0, 0, getWidth(), getHeight()); }
        }
        JScrollPane s = new JScrollPane(new Page(), ScrollPaneConstants.VERTICAL_SCROLLBAR_AS_NEEDED,
                ScrollPaneConstants.HORIZONTAL_SCROLLBAR_NEVER);
        s.setBorder(null);
        s.setOpaque(false);
        s.getViewport().setOpaque(false);
        // Translucent content must be repainted as a whole while scrolling.
        s.getViewport().setScrollMode(JViewport.SIMPLE_SCROLL_MODE);
        return s;
    }
}
