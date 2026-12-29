package campusconnect.ui;

import campusconnect.app.AppContext;
import campusconnect.i18n.I18n;
import campusconnect.model.Role;
import java.awt.*;
import java.util.*;
import java.util.List;
import javax.swing.*;
import javax.swing.border.EmptyBorder;

/** Main window: sidebar, header with back button, and the screens. */
public class MainFrame extends JFrame {
    private record View(String page, String arg) { }

    private final AppContext app;
    private final CardLayout cards = new CardLayout();
    private final Map<String, Page> pages = new LinkedHashMap<>();
    private final Map<String, JButton> nav = new HashMap<>();
    private final Deque<View> history = new ArrayDeque<>();
    private View current = new View("home", null);
    private JPanel content;
    private JButton back;
    private ChatPanel chat;
    private Container application;
    /** "welcome", "register" or "login" while at the door; null inside the application. */
    private String door = "welcome";

    /**
     * @param app shared services; the saved appearance and language are applied first
     * @throws Exception if the look and feel cannot be installed
     */
    public MainFrame(AppContext app) throws Exception {
        super("CampusConnect | Shaggar Institute of Technology");
        this.app = app;
        List<Image> icons = new ArrayList<>();
        for (int size : new int[]{32, 64, 128, 256}) {
            var url = MainFrame.class.getResource("/logo/icon-" + size + ".png");
            if (url != null) icons.add(new ImageIcon(url).getImage());
        }
        setIconImages(icons);
        setDefaultCloseOperation(EXIT_ON_CLOSE);
        setMinimumSize(new Dimension(960, 680));
        setSize(1200, 800);
        setLocationRelativeTo(null);
        rebuild();
    }

    /** Recreates the interface after a settings change, keeping the current view. */
    void rebuild() throws Exception {
        I18n.setLanguage(app.settings.get("ui.lang", "en"));
        Theme.apply(app.settings.get("ui.theme", "graphite"), app.settings.get("ui.dark", "false").equals("true"),
                app.settings.get("ui.font", "medium"));
        int conversation = chat == null ? 0 : chat.conversation();
        pages.clear();
        nav.clear();
        content = new JPanel(cards);
        content.setOpaque(false);
        chat = new ChatPanel(app, this);
        pages.put("home", new DashboardPanel(app, this));
        pages.put("ask", chat);
        pages.put("directory", new DirectoryPanel(app, this));
        pages.put("map", new MapPanel(app));
        pages.put("academics", new AcademicsPanel(app, this));
        pages.put("calendar", new CalendarPanel(app));
        pages.put("services", new ServicesPanel(app, this));
        pages.put("history", new HistoryPanel(app, this));
        pages.put("settings", new SettingsPanel(app, this));
        pages.put("about", new AboutPanel());
        pages.put("admin", new AdminPanel(app, this));
        chat.load(conversation);

        JPanel top = column(), bottom = column();
        JLabel brand = new JLabel("CampusConnect", Theme.logo(Theme.px(32)), SwingConstants.LEFT);
        brand.setFont(Theme.font(17, true));
        brand.setForeground(Color.WHITE);
        brand.setIconTextGap(9);
        brand.setBorder(new EmptyBorder(0, 2, 12, 0));
        top.add(brand);
        for (String id : pages.keySet()) {
            content.add(pages.get(id), id);
            JButton b = navButton(I18n.t("nav." + id), () -> show(id));
            nav.put(id, b);
            // Students never see the administration entry.
            if (!id.equals("admin") || app.admin.role() == Role.ADMIN)
                (List.of("settings", "about", "admin").contains(id) ? bottom : top).add(b);
        }
        JPanel side = new JPanel(new BorderLayout()) {
            @Override protected void paintComponent(Graphics g) {
                Graphics2D g2 = Theme.smooth(g);
                g2.setColor(Theme.alpha(Theme.NAV, 232));
                g2.fillRect(0, 0, getWidth(), getHeight());
                g2.setColor(new Color(255, 255, 255, 35));
                g2.drawLine(getWidth() - 1, 0, getWidth() - 1, getHeight());
                g2.dispose();
            }
        };
        side.setBackground(Theme.NAV);
        side.setOpaque(false);
        side.setPreferredSize(new Dimension(Theme.px(218), 0));
        side.setBorder(new EmptyBorder(16, 12, 12, 12));
        side.add(top, BorderLayout.NORTH);
        boolean admin = app.admin.role() == Role.ADMIN;
        JButton leave = navButton(I18n.t(admin ? "admin.signout" : "nav.exit"), admin ? this::signOut : this::welcome);
        leave.setName("leave");
        leave.setForeground(Color.WHITE);
        bottom.add(leave);
        side.add(bottom, BorderLayout.SOUTH);

        back = Theme.quiet("\u2039  " + I18n.t("back"), this::back);
        back.setName("back");
        JPanel header = new JPanel(new BorderLayout());
        header.setOpaque(false);
        header.setBorder(new EmptyBorder(10, 26, 0, 26));
        header.setPreferredSize(new Dimension(0, Theme.px(48)));
        header.add(back, BorderLayout.WEST);
        JLabel institute = new JLabel(I18n.t("institute"), SwingConstants.RIGHT);
        institute.setForeground(Theme.MUTED);
        institute.setFont(Theme.font(12, true));
        header.add(institute, BorderLayout.EAST);

        JPanel main = new JPanel(new BorderLayout());
        main.setOpaque(false);
        main.add(header, BorderLayout.NORTH);
        main.add(content);
        Backdrop backdrop = new Backdrop();
        backdrop.add(side, BorderLayout.WEST);
        backdrop.add(main);
        application = backdrop;
        KeyStroke staff = KeyStroke.getKeyStroke("control shift A");
        backdrop.registerKeyboardAction(e -> signIn(), staff, JComponent.WHEN_IN_FOCUSED_WINDOW);
        render();
        Theme.clear(content);
        showDoor(null);
    }

    /** Shows either the application or one of the screens in front of it. */
    private void showDoor(String notice) {
        setContentPane(door == null ? application : new AccessPanel(app, this, door, notice));
        revalidate();
        repaint();
    }

    /** Returns to the first screen with its Student and Administrator choices. */
    void welcome() {
        app.admin.logout();
        door = "welcome";
        showDoor(null);
    }

    /** Enters the application as a student, starting at Home. */
    void studentAccess() {
        app.admin.logout();
        door = null;
        history.clear();
        current = new View("home", null);
        chat = null;
        reload("home");
    }

    /**
     * Opens first-time registration if the database has no administrator, otherwise sign-in.
     */
    void signIn() {
        if (app.admin.role() == Role.ADMIN) {
            door = null;
            showDoor(null);
            show("admin");
            return;
        }
        door = app.admin.hasAdmin() ? "login" : "register";
        showDoor(null);
    }

    /** After registration: the sign-in screen with a success message. */
    void registered(String notice) {
        door = "login";
        showDoor(notice);
    }

    private static JPanel column() {
        JPanel p = new JPanel();
        p.setLayout(new GridLayout(0, 1, 0, 2));
        p.setOpaque(false);
        return p;
    }

    /** Sidebar link with a filled pill when selected. */
    private static JButton navButton(String label, Runnable action) {
        JButton b = new JButton(label) {
            @Override protected void paintComponent(Graphics g) {
                Graphics2D g2 = Theme.smooth(g);
                boolean on = Boolean.TRUE.equals(getClientProperty("selected"));
                g2.setColor(on ? Theme.ACCENT : Theme.alpha(Color.WHITE, getModel().isRollover() || isFocusOwner() ? 28 : 0));
                g2.fillRoundRect(0, 0, getWidth(), getHeight(), 12, 12);
                g2.dispose();
                super.paintComponent(g);
            }
        };
        b.setContentAreaFilled(false);
        b.setBorderPainted(false);
        b.setFocusPainted(false);
        b.setOpaque(false);
        b.setRolloverEnabled(true);
        b.setFont(Theme.font(13, true));
        b.setHorizontalAlignment(SwingConstants.LEFT);
        b.setBorder(new EmptyBorder(7, 12, 7, 12));
        b.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        b.addActionListener(e -> action.run());
        return b;
    }

    /** Opens a page's start view. */
    void show(String page) { show(page, null); }

    /** Opens a view and remembers the one being left. */
    void show(String page, String arg) {
        if (page.equals("admin") && app.admin.role() != Role.ADMIN) {
            Theme.error(this, I18n.t("admin.denied"));
            return;
        }
        View next = new View(page, arg);
        if (!next.equals(current)) {
            history.push(currentView());
            current = next;
        }
        render();
    }

    /** The view to return to, including the open conversation or map selection. */
    private View currentView() {
        if (current.page().equals("ask")) return new View("ask", "c:" + chat.conversation());
        if (current.page().equals("map")) return new View("map", ((MapPanel) pages.get("map")).selection());
        return current;
    }

    /** Signs in and, if accepted, opens the administration screen. */
    boolean enter(String user, char[] password) {
        boolean ok = app.admin.login(user, password);
        java.util.Arrays.fill(password, '\0');
        if (ok) {
            door = null;
            reload("admin");
        }
        return ok;
    }

    /** Ends the administrator session and removes its screens from view and history. */
    void signOut() {
        app.admin.logout();
        history.removeIf(v -> v.page().equals("admin"));
        current = new View("home", null);
        history.clear();
        door = "welcome";
        reload("home");
    }

    private void reload(String page) {
        try {
            rebuild();
            if (door == null) show(page);
        } catch (Exception e) {
            Theme.error(this, e.getMessage());
        }
    }

    /** Returns to the previous view. */
    void back() {
        if (history.isEmpty()) return;
        current = history.pop();
        render();
    }

    private void render() {
        pages.forEach((id, page) -> {
            boolean on = id.equals(current.page());
            nav.get(id).putClientProperty("selected", on);
            nav.get(id).setForeground(on ? Theme.ON_ACCENT : Color.WHITE);
            nav.get(id).repaint();
        });
        back.setVisible(!history.isEmpty() && !(current.page().equals("home") && current.arg() == null));
        nav.get(current.page()).requestFocusInWindow();
        pages.get(current.page()).open(current.arg());
        cards.show(content, current.page());
    }

    /** Opens the chat and asks; shown may be Amharic while query is the saved English form. */
    void ask(String shown, String query) {
        show("ask");
        chat.askNew(shown, query);
    }

    /** Opens the map with the route highlighted; start 0 means not known yet. */
    void showRoute(int startId, int destinationId) { show("map", startId + ":" + destinationId); }

    String currentPage() { return current.page(); }

    /** Makes the window visible. */
    public void showWindow() { setVisible(true); }
}
