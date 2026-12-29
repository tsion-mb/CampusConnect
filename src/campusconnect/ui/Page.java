package campusconnect.ui;

import java.awt.BorderLayout;
import javax.swing.*;
import javax.swing.border.EmptyBorder;

/** Base class for every screen; {@link #open} reloads it, optionally on a sub-view. */
abstract class Page extends JPanel {
    Page() {
        super(new BorderLayout(0, 14));
        setOpaque(false);
        setBorder(new EmptyBorder(14, 26, 18, 26));
    }

    static JPanel heading(String title, String subtitle) {
        return Flex.stack(2, Theme.text(title, 25, true, Theme.TEXT), Theme.text(subtitle, 13, false, Theme.MUTED));
    }

    /** A scrolling body that fills the page. */
    JPanel scrollingBody() {
        JPanel body = Flex.stack(14);
        add(Flex.scroll(body));
        return body;
    }

    /**
     * Shows the page.
     *
     * @param view sub-view such as "dept:ai", or null for the page's start view
     */
    abstract void open(String view);
}
