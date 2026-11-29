
package ui;

import javax.swing.*;
import javax.swing.border.EmptyBorder;
import java.awt.*;

public class ChatPanel extends JPanel {

    private JPanel messagesPanel;
    private JTextField messageField;
    private JButton sendButton;

    private Color darkBlue = new Color(25, 45, 85);
    private Color lightBackground = new Color(235, 238, 243);
    private Color userBlue = new Color(35, 65, 110);
    private Color buttonBlue = new Color(90, 125, 175);

    /**
     * Creates the main CampusConnect chat interface.
     */
    public ChatPanel() {

        setLayout(new BorderLayout());
        setBackground(lightBackground);

        // Header
        JPanel header = new JPanel(new BorderLayout());
        header.setBackground(darkBlue);
        header.setBorder(new EmptyBorder(18, 22, 18, 22));

        JLabel title = new JLabel("CampusConnect");
        title.setFont(new Font("Arial", Font.BOLD, 22));
        title.setForeground(Color.WHITE);

        JLabel subtitle = new JLabel("Your campus assistant");
        subtitle.setFont(new Font("Arial", Font.PLAIN, 12));
        subtitle.setForeground(new Color(210, 220, 240));

        JPanel titlePanel = new JPanel();
        titlePanel.setLayout(new BoxLayout(titlePanel, BoxLayout.Y_AXIS));
        titlePanel.setOpaque(false);
        titlePanel.add(title);
        titlePanel.add(Box.createVerticalStrut(4));
        titlePanel.add(subtitle);

        header.add(titlePanel, BorderLayout.WEST);

        // Chat messages area
        messagesPanel = new JPanel();
        messagesPanel.setLayout(new BoxLayout(messagesPanel, BoxLayout.Y_AXIS));
        messagesPanel.setBackground(lightBackground);
        messagesPanel.setBorder(new EmptyBorder(20, 20, 20, 20));

        JScrollPane scrollPane = new JScrollPane(messagesPanel);
        scrollPane.setBorder(null);
        scrollPane.getVerticalScrollBar().setUnitIncrement(16);
        scrollPane.getViewport().setBackground(lightBackground);

        // Input area
        JPanel inputPanel = new JPanel(new BorderLayout(12, 0));
        inputPanel.setBackground(Color.WHITE);
        inputPanel.setBorder(new EmptyBorder(15, 20, 15, 20));

        messageField = new JTextField();
        messageField.setFont(new Font("Arial", Font.PLAIN, 14));
        messageField.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(new Color(215, 220, 230)),
                new EmptyBorder(12, 12, 12, 12)
        ));

        messageField.setToolTipText("Type your message here...");

        // Send button
        sendButton = new JButton("Send");
        sendButton.setFont(new Font("Arial", Font.BOLD, 14));
        sendButton.setForeground(Color.WHITE);
        sendButton.setBackground(buttonBlue);
        sendButton.setFocusPainted(false);
        sendButton.setBorderPainted(false);
        sendButton.setCursor(new Cursor(Cursor.HAND_CURSOR));
        sendButton.setBorder(new EmptyBorder(12, 22, 12, 22));

        inputPanel.add(messageField, BorderLayout.CENTER);
        inputPanel.add(sendButton, BorderLayout.EAST);

        // Add components to main panel
        add(header, BorderLayout.NORTH);
        add(scrollPane, BorderLayout.CENTER);
        add(inputPanel, BorderLayout.SOUTH);

        // Welcome message
        addMessage(
                "Hello! Welcome to CampusConnect. How can I help you with campus information today?",
                false
        );

        // Send message when button is clicked or Enter is pressed
        sendButton.addActionListener(e -> sendMessage());
        messageField.addActionListener(e -> sendMessage());
    }

    /**
     * Displays a message in the chat area.
     *
     * @param message the message to display
     * @param isUser true if the message is from the student
     */
    private void addMessage(String message, boolean isUser) {

        JPanel row = new JPanel(new FlowLayout(
                isUser ? FlowLayout.RIGHT : FlowLayout.LEFT
        ));
        row.setBackground(lightBackground);
        row.setAlignmentX(Component.LEFT_ALIGNMENT);

        JPanel bubble = new JPanel(new BorderLayout());
        bubble.setBackground(isUser ? userBlue : Color.WHITE);
        bubble.setBorder(new EmptyBorder(12, 16, 12, 16));

        JTextArea text = new JTextArea(message);
        text.setWrapStyleWord(true);
        text.setLineWrap(true);
        text.setEditable(false);
        text.setFocusable(false);
        text.setOpaque(false);
        text.setFont(new Font("Arial", Font.PLAIN, 14));
        text.setForeground(isUser ? Color.WHITE : darkBlue);
        text.setColumns(30);

        bubble.add(text, BorderLayout.CENTER);

        row.add(bubble);
        messagesPanel.add(row);
        messagesPanel.add(Box.createVerticalStrut(12));

        messagesPanel.revalidate();
        messagesPanel.repaint();

        SwingUtilities.invokeLater(() -> {
            JScrollBar bar = ((JScrollPane) getComponent(1))
                    .getVerticalScrollBar();
            bar.setValue(bar.getMaximum());
        });
    }

    /**
     * Displays the student's message in the chat area.
     */
    private void sendMessage() {

        String message = messageField.getText().trim();

        if (!message.isEmpty()) {
            addMessage(message, true);
            messageField.setText("");
        }
    }

    // Temporary method for testing the interface
    public static void main(String[] args) {

        JFrame frame = new JFrame("CampusConnect");
        frame.setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
        frame.setSize(850, 650);
        frame.setLocationRelativeTo(null);
        frame.add(new ChatPanel());
        frame.setVisible(true);
    }
}

