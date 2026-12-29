package campusconnect.ui;

import campusconnect.app.AppContext;
import campusconnect.i18n.I18n;
import java.awt.*;
import java.util.Arrays;
import javax.swing.*;

/** The welcome screen, first-time administrator registration and administrator sign-in. */
class AccessPanel extends Backdrop {
    private final AppContext app;
    private final MainFrame frame;
    private final JTextArea message = Theme.text("", 13, true, Theme.DANGER);
    private JButton submit;

    AccessPanel(AppContext app, MainFrame frame, String screen, String notice) {
        this.app = app;
        this.frame = frame;
        setLayout(new GridBagLayout());
        message.setName("message");
        if (notice != null) {
            message.setForeground(Theme.ROUTE);
            message.setText(notice);
        }
        JPanel column = screen.equals("welcome") ? welcome() : screen.equals("register") ? register() : login();
        int width = Theme.px(screen.equals("welcome") ? 640 : 440);
        JPanel holder = new JPanel(new BorderLayout()) {
            @Override public Dimension getPreferredSize() { return new Dimension(width, Flex.height(column, width)); }
        };
        holder.setOpaque(false);
        holder.add(column);
        add(holder);
    }

    /** Pressing Enter submits the form. */
    @Override public void addNotify() {
        super.addNotify();
        if (submit != null) SwingUtilities.getRootPane(this).setDefaultButton(submit);
    }

    private JPanel title(String heading, String text) {
        JLabel logo = new JLabel(Theme.logo(Theme.px(64)));
        JLabel name = new JLabel(I18n.t(heading), SwingConstants.CENTER);
        name.setFont(Theme.font(26, true));
        name.setForeground(Theme.TEXT);
        JLabel sub = new JLabel(I18n.t(text), SwingConstants.CENTER);
        sub.setFont(Theme.font(13, false));
        sub.setForeground(Theme.MUTED);
        return Flex.stack(6, logo, name, sub);
    }

    private JPanel welcome() {
        JButton student = Theme.primary(I18n.t("auth.student"), frame::studentAccess);
        student.setName("studentAccess");
        JButton admin = Theme.quiet(I18n.t("auth.admin"), frame::signIn);
        admin.setName("adminAccess");
        return Flex.stack(20, title("auth.welcome", "institute"), Flex.grid(Theme.px(260), 14,
                Flex.card(Theme.text(I18n.t("auth.student.d"), 13, false, Theme.MUTED), student),
                Flex.card(Theme.text(I18n.t("auth.admin.d"), 13, false, Theme.MUTED), admin)));
    }

    private static JPasswordField secret(String name) {
        JPasswordField f = new JPasswordField(20);
        f.setName(name);
        f.setFont(Theme.font(14, false));
        f.getAccessibleContext().setAccessibleName(I18n.t(name.equals("confirm") ? "auth.confirm" : "admin.pass"));
        return f;
    }

    private static JTextField username() {
        JTextField f = new JTextField(20);
        f.setName("username");
        f.setFont(Theme.font(14, false));
        f.getAccessibleContext().setAccessibleName(I18n.t("admin.user"));
        return f;
    }

    private static JTextArea label(String key) { return Theme.text(I18n.t(key), 12, true, Theme.TEXT); }

    private JPanel form(String heading, String text, Component... fields) {
        JPanel card = Flex.card(fields);
        card.add(message);
        card.add(submit);
        JButton back = Theme.link(I18n.t("back"), frame::welcome);
        back.setName("toWelcome");
        card.add(back);
        return Flex.stack(20, title(heading, text), card);
    }

    private JPanel register() {
        JTextField user = username();
        JPasswordField password = secret("password"), confirm = secret("confirm");
        submit = Theme.primary(I18n.t("auth.create"), () -> {
            char[] first = password.getPassword(), second = confirm.getPassword();
            try {
                app.admin.registerFirstAdmin(user.getText(), first, second);
                frame.registered(I18n.t("auth.created"));
            } catch (IllegalStateException e) {
                // Someone else finished setup first.
                frame.registered(e.getMessage());
            } catch (RuntimeException e) {
                show(e.getMessage());
            } finally {
                Arrays.fill(first, '\0');
                Arrays.fill(second, '\0');
            }
        });
        submit.setName("create");
        return form("auth.setup", "auth.setup.d", label("admin.user"), user, label("admin.pass"), password,
                label("auth.confirm"), confirm);
    }

    private JPanel login() {
        JTextField user = username();
        JPasswordField password = secret("password");
        submit = Theme.primary(I18n.t("admin.enter"), () -> {
            if (!frame.enter(user.getText(), password.getPassword())) {
                password.setText("");
                show(I18n.t(app.admin.isLocked() ? "auth.locked" : "admin.bad"));
            }
        });
        submit.setName("signIn");
        return form("admin.signin", "auth.login.d", label("admin.user"), user, label("admin.pass"), password);
    }

    private void show(String text) {
        message.setForeground(Theme.DANGER);
        message.setText(text);
        revalidate();
        repaint();
    }
}
