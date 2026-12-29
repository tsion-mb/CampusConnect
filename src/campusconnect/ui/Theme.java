package campusconnect.ui;

import campusconnect.i18n.I18n;
import java.awt.*;
import java.io.InputStream;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.function.Consumer;
import java.util.function.Supplier;
import javax.swing.*;
import javax.swing.border.EmptyBorder;
import javax.swing.plaf.ColorUIResource;
import javax.swing.plaf.FontUIResource;

/** Design system: palettes, light and dark mode, type scale and shared components. */
final class Theme {
    private Theme() { }

    /** Theme id to {display name, navigation, accent, dark-mode accent, light tint}. */
    static final Map<String, String[]> PALETTES = new LinkedHashMap<>();
    static {
        PALETTES.put("graphite", new String[]{"Graphite & Terracotta", "2E3238", "AE5238", "E58A6C", "F5E3DC"});
        PALETTES.put("slate", new String[]{"Slate & Teal", "24343F", "0F766E", "4FC3B8", "DCEFEC"});
        PALETTES.put("plum", new String[]{"Plum & Rose", "3A2A3D", "9D3D66", "E58CB0", "F4E0E9"});
    }

    static Color NAV, ACCENT, ON_ACCENT, TINT, BG, CARD, TEXT, MUTED, LINE, DANGER, ROUTE, START, MARKER, LAND;
    private static float scale = 1f;
    private static boolean dark;
    private static final Font REGULAR = load("Regular"), BOLD = load("Bold");

    private static Font load(String weight) {
        try (InputStream in = Theme.class.getResourceAsStream("/fonts/CampusConnectSans-" + weight + ".ttf")) {
            Font f = Font.createFont(Font.TRUETYPE_FONT, in);
            GraphicsEnvironment.getLocalGraphicsEnvironment().registerFont(f);
            return f;
        } catch (Exception e) {
            return new Font(Font.SANS_SERIF, weight.equals("Bold") ? Font.BOLD : Font.PLAIN, 12);
        }
    }

    static Color hex(String s) { return new Color(Integer.parseInt(s, 16)); }

    /** Applies the chosen palette, mode and size to every component created afterwards. */
    static void apply(String palette, boolean darkMode, String size) throws Exception {
        String[] p = PALETTES.getOrDefault(palette, PALETTES.get("graphite"));
        dark = darkMode;
        scale = size.equals("small") ? 0.9f : size.equals("large") ? 1.18f : 1f;
        NAV = dark ? hex("131416") : hex(p[1]);
        ACCENT = hex(dark ? p[3] : p[2]);
        ON_ACCENT = dark ? hex("1B1C1F") : Color.WHITE;
        TINT = dark ? blend(hex("26282C"), ACCENT, 0.18f) : hex(p[4]);
        BG = hex(dark ? "1B1C1F" : "F7F3EE");
        CARD = hex(dark ? "26282C" : "FFFFFF");
        TEXT = hex(dark ? "EDEAE5" : "2B2A28");
        MUTED = hex(dark ? "ABA59C" : "6B655E");
        LINE = hex(dark ? "3B3E44" : "E6DDD3");
        LAND = hex(dark ? "222428" : "F4EFE7");
        DANGER = hex(dark ? "F08A7C" : "A52A1F");
        ROUTE = hex(dark ? "3CCB7F" : "15803D");
        START = hex("E09B25");
        MARKER = hex(dark ? "9AA3B2" : "4B525C");
        install();
    }

    static boolean dark() { return dark; }

    static Color alpha(Color c, int a) { return new Color(c.getRed(), c.getGreen(), c.getBlue(), a); }

    /** Translucent surface fill. */
    static Color glass() { return alpha(CARD, dark ? 150 : 165); }

    /** Soft shadow, fill and light rim of a layered surface. */
    static void surface(Graphics2D g, int w, int h, int arc) {
        g.setColor(new Color(0, 0, 0, dark ? 45 : 14));
        g.fillRoundRect(1, 3, w - 2, h - 3, arc, arc);
        g.setColor(glass());
        g.fillRoundRect(0, 0, w - 1, h - 3, arc, arc);
        g.setColor(dark ? new Color(255, 255, 255, 38) : alpha(LINE, 230));
        g.drawRoundRect(0, 0, w - 1, h - 3, arc, arc);
    }

    /** Lets the backdrop show through plain layout panels (not custom-painted ones). */
    static void clear(Container root) {
        if (root.getClass() == JPanel.class) ((JPanel) root).setOpaque(false);
        for (Component c : root.getComponents()) if (c instanceof Container child) clear(child);
    }

    static Color blend(Color a, Color b, float t) {
        return new Color(Math.round(a.getRed() + (b.getRed() - a.getRed()) * t),
                Math.round(a.getGreen() + (b.getGreen() - a.getGreen()) * t),
                Math.round(a.getBlue() + (b.getBlue() - a.getBlue()) * t));
    }

    static int px(int size) { return Math.round(size * scale); }

    static Font font(int size, boolean bold) { return (bold ? BOLD : REGULAR).deriveFont(size * scale); }

    /** Recolours the standard Swing controls (tables, tabs, lists, dialogs). */
    private static void install() throws Exception {
        UIManager.setLookAndFeel(UIManager.getCrossPlatformLookAndFeelClassName());
        UIDefaults d = UIManager.getLookAndFeelDefaults();
        ColorUIResource bg = new ColorUIResource(BG), card = new ColorUIResource(CARD), ink = new ColorUIResource(TEXT),
                tint = new ColorUIResource(TINT), line = new ColorUIResource(LINE);
        FontUIResource plain = new FontUIResource(font(13, false)), bold = new FontUIResource(font(13, true));
        for (String c : new String[]{"Panel", "OptionPane", "Viewport", "ScrollPane", "CheckBox", "TabbedPane", "ToolTip"}) {
            d.put(c + ".background", bg);
            d.put(c + ".foreground", ink);
        }
        for (String c : new String[]{"TextField", "PasswordField", "TextArea", "ComboBox", "List", "Table", "Button"}) {
            d.put(c + ".background", card);
            d.put(c + ".foreground", ink);
            d.put(c + ".selectionBackground", tint);
            d.put(c + ".selectionForeground", ink);
            d.put(c + ".font", plain);
        }
        for (String c : new String[]{"Label", "CheckBox", "OptionPane.message", "ToolTip"}) d.put(c + ".font", plain);
        d.put("Label.foreground", ink);
        d.put("OptionPane.messageForeground", ink);
        d.put("Button.font", bold);
        d.put("TabbedPane.font", bold);
        d.put("TableHeader.font", bold);
        d.put("TableHeader.background", tint);
        d.put("TableHeader.foreground", ink);
        d.put("Table.gridColor", line);
        d.put("TextField.caretForeground", ink);
        d.put("PasswordField.caretForeground", ink);
        d.put("TextArea.caretForeground", ink);
        d.put("Button.select", tint);
        d.put("Button.gradient", java.util.List.of(0f, 0f, card, card, card));
        d.put("TabbedPane.contentOpaque", false);
        d.put("TabbedPane.selected", tint);
        d.put("TabbedPane.contentAreaColor", tint);
        d.put("TabbedPane.unselectedBackground", bg);
        d.put("ScrollBar.background", bg);
        d.put("ScrollBar.thumb", line);
        d.put("ScrollBar.thumbShadow", line);
        d.put("ScrollBar.thumbHighlight", line);
        d.put("ScrollBar.track", bg);
        d.put("ScrollBar.gradient", java.util.List.of(0f, 0f, line, line, line));
        boolean am = I18n.amharic();
        d.put("OptionPane.yesButtonText", am ? "አዎ" : "Yes");
        d.put("OptionPane.noButtonText", am ? "አይ" : "No");
        d.put("OptionPane.cancelButtonText", am ? "ተው" : "Cancel");
        d.put("OptionPane.okButtonText", am ? "እሺ" : "OK");
    }

    static JTextArea text(String value, int size, boolean bold, Color colour) {
        JTextArea a = new JTextArea();
        // Stops the caret from dragging scroll panes down when text is set.
        ((javax.swing.text.DefaultCaret) a.getCaret()).setUpdatePolicy(javax.swing.text.DefaultCaret.NEVER_UPDATE);
        a.setText(value);
        a.setEditable(false);
        a.setFocusable(false);
        a.setOpaque(false);
        a.setLineWrap(true);
        a.setWrapStyleWord(true);
        a.setFont(font(size, bold));
        a.setForeground(colour);
        a.setBorder(null);
        return a;
    }

    /** Rounded, flat button. */
    static JButton button(String label, Color fill, Color ink, Runnable action) {
        JButton b = new JButton(label) {
            @Override protected void paintComponent(Graphics g) {
                Graphics2D g2 = smooth(g);
                ButtonModel m = getModel();
                g2.setColor(!isEnabled() ? LINE : m.isPressed() || m.isRollover() ? blend(fill, ink, 0.12f)
                        : fill.equals(CARD) ? glass() : fill);
                g2.fillRoundRect(0, 0, getWidth(), getHeight(), 14, 14);
                if (isFocusOwner()) {
                    g2.setColor(ACCENT);
                    g2.setStroke(new BasicStroke(2));
                    g2.drawRoundRect(1, 1, getWidth() - 3, getHeight() - 3, 13, 13);
                }
                g2.dispose();
                super.paintComponent(g);
            }
        };
        b.setContentAreaFilled(false);
        b.setBorderPainted(false);
        b.setFocusPainted(false);
        b.setOpaque(false);
        b.setRolloverEnabled(true);
        b.setFont(font(13, true));
        b.setForeground(ink);
        b.setBorder(new EmptyBorder(9, 14, 9, 14));
        b.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        b.addActionListener(e -> action.run());
        return b;
    }

    static JButton primary(String label, Runnable action) { return button(label, ACCENT, ON_ACCENT, action); }
    static JButton quiet(String label, Runnable action) { return button(label, TINT, TEXT, action); }

    /** Underlined clickable text. */
    static JButton link(String label, Runnable action) {
        JButton b = button(label, CARD, ACCENT, action);
        b.setText("<html><u>" + label.replace("&", "&amp;").replace("<", "&lt;") + "</u></html>");
        b.setHorizontalAlignment(SwingConstants.LEFT);
        b.setBorder(new EmptyBorder(3, 0, 3, 0));
        return b;
    }

    static JTextField field(String hint) {
        JTextField f = new JTextField(18) {
            @Override protected void paintComponent(Graphics g) {
                Graphics2D g2 = smooth(g);
                g2.setColor(alpha(CARD, dark ? 200 : 225));
                g2.fillRoundRect(0, 0, getWidth() - 1, getHeight() - 1, 16, 16);
                g2.dispose();
                super.paintComponent(g);
                if (!getText().isEmpty()) return;
                Graphics2D h = smooth(g);
                h.setColor(MUTED);
                h.setFont(getFont());
                h.drawString(hint, getInsets().left, (getHeight() + h.getFontMetrics().getAscent()) / 2 - 2);
                h.dispose();
            }
        };
        f.setOpaque(false);
        f.setFont(font(14, false));
        f.getAccessibleContext().setAccessibleName(hint);
        f.setBorder(BorderFactory.createCompoundBorder(BorderFactory.createLineBorder(LINE, 1, true),
                new EmptyBorder(9, 12, 9, 12)));
        return f;
    }

    static Graphics2D smooth(Graphics g) {
        Graphics2D g2 = (Graphics2D) g.create();
        g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        g2.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
        return g2;
    }

    /** Runs database work off the event thread and reports errors in a dialog. */
    static <T> void async(Component parent, Supplier<T> work, Consumer<T> done) {
        new SwingWorker<T, Void>() {
            @Override protected T doInBackground() { return work.get(); }
            @Override protected void done() {
                try {
                    done.accept(get());
                } catch (Exception e) {
                    error(parent, (e.getCause() == null ? e : e.getCause()).getMessage());
                }
            }
        }.execute();
    }

    static void error(Component parent, String message) {
        JOptionPane.showMessageDialog(parent, message, "CampusConnect", JOptionPane.ERROR_MESSAGE);
    }

    static boolean confirm(Component parent, String message) {
        return JOptionPane.showConfirmDialog(parent, message, I18n.t("confirm.title"),
                JOptionPane.YES_NO_OPTION, JOptionPane.WARNING_MESSAGE) == JOptionPane.YES_OPTION;
    }

    /** Opens a web, mailto: or tel: link; shows it for copying if the computer has no handler. */
    static void open(Component parent, String url) {
        try {
            java.net.URI uri = java.net.URI.create(url);
            if (url.startsWith("mailto:")) Desktop.getDesktop().mail(uri);
            else Desktop.getDesktop().browse(uri);
        } catch (Exception e) {
            JTextField link = new JTextField(url.replaceFirst("^(mailto|tel):", ""));
            link.setEditable(false);
            JOptionPane.showMessageDialog(parent, new Object[]{I18n.t("link.copy"), link});
        }
    }

    /** The CampusConnect logo at the given pixel size. */
    static ImageIcon logo(int size) {
        var url = Theme.class.getResource("/logo/icon-256.png");
        return url == null ? new ImageIcon()
                : new ImageIcon(new ImageIcon(url).getImage().getScaledInstance(size, size, Image.SCALE_SMOOTH));
    }
}
