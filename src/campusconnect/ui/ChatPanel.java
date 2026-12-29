package campusconnect.ui;

import campusconnect.app.AppContext;
import campusconnect.i18n.I18n;
import campusconnect.model.CampusLocation;
import campusconnect.model.ChatMessage;
import java.awt.*;
import java.util.List;
import javax.swing.*;
import javax.swing.border.EmptyBorder;

/** Chat with bubbles, timestamps, action buttons and meal tables. */
class ChatPanel extends Page {
    private final AppContext app;
    private final MainFrame frame;
    private final JPanel messages = Flex.stack(10);
    private final JScrollPane scroll = Flex.scroll(messages);
    private final JTextField input = Theme.field(I18n.t("chat.input"));
    private final JButton send = Theme.primary(I18n.t("chat.send"), this::sendQuestion);
    private int conversation;
    private boolean latest;

    ChatPanel(AppContext app, MainFrame frame) {
        this.app = app;
        this.frame = frame;
        JPanel top = new JPanel(new BorderLayout());
        top.setOpaque(false);
        top.add(heading(I18n.t("chat.title"), I18n.t("chat.sub")));
        JPanel right = new JPanel();
        right.setOpaque(false);
        right.add(Theme.quiet(I18n.t("chat.new"), this::clearConversation));
        top.add(right, BorderLayout.EAST);
        JPanel row = new JPanel(new BorderLayout(10, 0));
        row.setOpaque(false);
        row.add(input);
        row.add(send, BorderLayout.EAST);
        input.addActionListener(e -> sendQuestion());
        messages.setBorder(new EmptyBorder(6, 0, 6, 8));
        add(top, BorderLayout.NORTH);
        add(scroll);
        add(row, BorderLayout.SOUTH);
        show(List.of());
    }

    int conversation() { return conversation; }

    void sendQuestion() {
        String q = input.getText().trim();
        send(q, q);
    }

    private void send(String shown, String query) {
        if (shown.isEmpty() || !send.isEnabled()) return;
        if (shown.length() > 500) {
            Theme.error(this, I18n.t("chat.long"));
            return;
        }
        send.setEnabled(false);
        send.setText(I18n.t("chat.busy"));
        int current = conversation;
        Theme.async(this, () -> {
            try {
                return app.chatbot.ask(current, shown, query);
            } finally {
                SwingUtilities.invokeLater(() -> {
                    send.setEnabled(true);
                    send.setText(I18n.t("chat.send"));
                });
            }
        }, id -> {
            input.setText("");
            load(id);
        });
    }

    void askNew(String shown, String query) {
        clearConversation();
        send(shown, query);
    }

    void clearConversation() {
        conversation = 0;
        show(List.of());
        input.requestFocusInWindow();
    }

    void load(int id) {
        conversation = id;
        show(id == 0 ? List.of() : app.conversations.messages(id));
    }

    private void show(List<ChatMessage> list) {
        messages.removeAll();
        if (list.isEmpty()) messages.add(bubble(new ChatMessage(false, I18n.t("chat.welcome"), "", null)));
        for (int i = 0; i < list.size(); i++) {
            latest = i == list.size() - 1;
            messages.add(bubble(list.get(i)));
        }
        messages.revalidate();
        messages.repaint();
        SwingUtilities.invokeLater(() -> SwingUtilities.invokeLater(() ->
                scroll.getVerticalScrollBar().setValue(scroll.getVerticalScrollBar().getMaximum())));
    }

    private JComponent bubble(ChatMessage m) {
        Color fill = m.fromUser() ? Theme.ACCENT : Theme.CARD, ink = m.fromUser() ? Theme.ON_ACCENT : Theme.TEXT;
        JPanel b = new JPanel(Flex.stack(7).getLayout()) {
            @Override protected void paintComponent(Graphics g) {
                Graphics2D g2 = Theme.smooth(g);
                g2.setColor(m.fromUser() ? Theme.alpha(fill, 235) : Theme.glass());
                g2.fillRoundRect(0, 0, getWidth() - 1, getHeight() - 1, 18, 18);
                if (!m.fromUser()) {
                    g2.setColor(Theme.LINE);
                    g2.drawRoundRect(0, 0, getWidth() - 1, getHeight() - 1, 18, 18);
                }
                g2.dispose();
            }
        };
        b.setOpaque(false);
        b.setBorder(new EmptyBorder(12, 16, 12, 16));
        String body = m.text();
        if (body.startsWith("**") && body.indexOf("**", 2) > 0) {
            int end = body.indexOf("**", 2);
            b.add(Theme.text(body.substring(2, end), 16, true, ink));
            body = body.substring(end + 2).strip();
        }
        // Lines containing " | " form a table; everything else stays as text.
        StringBuilder plain = new StringBuilder();
        JPanel table = null;
        for (String line : body.split("\n", -1)) {
            if (line.contains(" | ")) {
                if (table == null) {
                    b.add(Theme.text(plain.toString().strip(), 14, false, ink));
                    plain.setLength(0);
                    table = Flex.stack(2);
                    b.add(table);
                }
                String[] cell = line.split(" \\| ", 2);
                JPanel row = new JPanel(new GridLayout(1, 2));
                boolean header = table.getComponentCount() == 0;
                row.setBackground(header ? Theme.TINT : Theme.CARD);
                row.setBorder(BorderFactory.createMatteBorder(0, 0, 1, 0, Theme.LINE));
                for (String c : cell) {
                    JLabel label = new JLabel(c);
                    label.setFont(Theme.font(13, header));
                    label.setForeground(Theme.TEXT);
                    label.setBorder(new EmptyBorder(5, 8, 5, 8));
                    row.add(label);
                }
                table.add(row);
            } else plain.append(line).append('\n');
        }
        if (!plain.toString().isBlank()) b.add(Theme.text(plain.toString().strip(), 14, false, ink));
        if (m.mapUrl() != null) action(b, m.mapUrl());
        if (!m.sentAt().isEmpty())
            b.add(Theme.text(m.sentAt().substring(11, 16), 11, false, m.fromUser() ? Theme.ON_ACCENT : Theme.MUTED));
        JPanel row = Flex.grid(100000, 0);
        row.add(b);
        row.setBorder(new EmptyBorder(0, m.fromUser() ? 140 : 0, 0, m.fromUser() ? 0 : 90));
        return row;
    }

    /** Buttons for the instruction stored with a reply: map route, eating choice, calendar or contacts. */
    private void action(JPanel b, String link) {
        String[] part = link.split(":");
        if (part[0].equals("nav") && part.length == 3) {
            JButton view = Theme.link(I18n.t("chat.viewmap"),
                    () -> frame.showRoute(Integer.parseInt(part[1]), Integer.parseInt(part[2])));
            view.setName("viewMap");
            b.add(view);
        } else if (part[0].equals("ask") && part.length == 2) {
            int destination = Integer.parseInt(part[1]);
            // Only the newest question still needs an answer.
            if (latest) b.add(startChooser(destination));
            JButton view = Theme.link(I18n.t("chat.viewmap"), () -> frame.showRoute(0, destination));
            view.setName("viewMap");
            b.add(view);
        } else if (part[0].equals("eat")) {
            JButton lounge = Theme.quiet(I18n.t("eat.btn.lounge"), () -> send(I18n.t("eat.btn.lounge"), "lounge"));
            JButton hall = Theme.primary(I18n.t("eat.btn.dining"), () -> send(I18n.t("eat.btn.dining"), "dining hall"));
            lounge.setName("lounge");
            hall.setName("dining");
            b.add(Flex.grid(180, 8, lounge, hall));
        } else if (part[0].equals("cal")) b.add(Theme.link(I18n.t("nav.calendar"), () -> frame.show("calendar")));
        else if (part[0].equals("svc")) b.add(Theme.link(I18n.t("nav.services"), () -> frame.show("services")));
    }

    /** A list of campus locations for answering "where are you now?". */
    private JComponent startChooser(int destination) {
        List<CampusLocation> places = app.locations.findAll().stream()
                .filter(l -> l.hasCoordinates() && l.getId() != destination).toList();
        JComboBox<String> from = new JComboBox<>();
        from.addItem(I18n.t("map.pick"));
        places.forEach(l -> from.addItem(I18n.place(l.getName())));
        from.setName("chatFrom");
        JButton use = Theme.primary(I18n.t("chat.usestart"), () -> {
            int i = from.getSelectedIndex();
            if (i <= 0) return;
            load(app.chatbot.chooseStart(conversation, places.get(i - 1).getId(), destination));
        });
        use.setName("useStart");
        return Flex.grid(Theme.px(200), 8, from, use);
    }

    @Override void open(String view) {
        if (view != null && view.startsWith("c:")) {
            int id = Integer.parseInt(view.substring(2));
            if (id != 0) load(id);
        }
        input.requestFocusInWindow();
    }
}
