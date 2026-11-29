package ui;

import javax.swing.*;
import javax.swing.table.DefaultTableModel;
import javax.swing.plaf.basic.BasicButtonUI;
import java.awt.*;

/**
 * Provides the administrator interface for managing campus information.
 * Administrators can add, update, and delete information.
 *
 * @author CampusConnect Team
 */
public class AdminPanel extends JPanel {

    private JTextField titleField;
    private JTextField keywordsField;
    private JTextField sourceField;
    private JTextArea answerArea;
    private JComboBox<String> categoryBox;

    private JButton addButton;
    private JButton updateButton;
    private JButton deleteButton;
    private JButton clearButton;

    private JTable informationTable;
    private DefaultTableModel tableModel;

    private JLabel statusLabel;

    // Interface colors
    private final Color darkBlue = new Color(25, 55, 95);
    private final Color backgroundColor = new Color(245, 248, 252);

    /**
     * Creates the admin panel and initializes its form and buttons.
     */
    public AdminPanel() {

        setLayout(new BorderLayout(15, 15));
        setBackground(backgroundColor);
        setBorder(BorderFactory.createEmptyBorder(15, 20, 15, 20));

        // Heading
        JLabel heading = new JLabel("Campus Information Management");
        heading.setFont(new Font("Arial", Font.BOLD, 23));
        heading.setForeground(Color.WHITE);
        heading.setHorizontalAlignment(JLabel.CENTER);

        JPanel headingPanel = new JPanel(new BorderLayout());
        headingPanel.setBackground(darkBlue);
        headingPanel.setBorder(
                BorderFactory.createEmptyBorder(18, 10, 18, 10));

        headingPanel.add(heading, BorderLayout.CENTER);

        add(headingPanel, BorderLayout.NORTH);

        // Information form
        JPanel formPanel = new JPanel(new GridLayout(5, 2, 10, 10));
        formPanel.setBackground(Color.WHITE);
        formPanel.setBorder(
                BorderFactory.createTitledBorder("Information Details"));

        titleField = new JTextField();
        keywordsField = new JTextField();
        sourceField = new JTextField();

        styleTextField(titleField);
        styleTextField(keywordsField);
        styleTextField(sourceField);

        categoryBox = new JComboBox<>(new String[]{
                "Academic",
                "Facility",
                "Student Service"
        });

        answerArea = new JTextArea(4, 20);
        answerArea.setLineWrap(true);
        answerArea.setWrapStyleWord(true);
        answerArea.setBorder(BorderFactory.createEmptyBorder(8, 10, 8, 10));

        formPanel.add(new JLabel("Title:"));
        formPanel.add(titleField);

        formPanel.add(new JLabel("Keywords:"));
        formPanel.add(keywordsField);

        formPanel.add(new JLabel("Category:"));
        formPanel.add(categoryBox);

        formPanel.add(new JLabel("Answer:"));
        formPanel.add(new JScrollPane(answerArea));

        formPanel.add(new JLabel("Source:"));
        formPanel.add(sourceField);

        // Information table
        String[] columns = {
                "Title", "Keywords", "Category", "Answer", "Source"
        };

        tableModel = new DefaultTableModel(columns, 0) {
            @Override
            public boolean isCellEditable(int row, int column) {
                return false;
            }
        };

        informationTable = new JTable(tableModel);
        informationTable.setRowHeight(28);
        informationTable.setSelectionMode(
                ListSelectionModel.SINGLE_SELECTION);

        informationTable.getTableHeader().setBackground(
                new Color(225, 235, 248));

        informationTable.getTableHeader().setFont(
                new Font("Arial", Font.BOLD, 12));

        JScrollPane tableScroll = new JScrollPane(informationTable);

        JPanel tablePanel = new JPanel(new BorderLayout());
        tablePanel.setBackground(Color.WHITE);
        tablePanel.setBorder(
                BorderFactory.createTitledBorder("Campus Information Records"));

        tablePanel.add(tableScroll, BorderLayout.CENTER);

        // Center section
        JPanel centerPanel = new JPanel(new BorderLayout(10, 15));
        centerPanel.setBackground(backgroundColor);

        centerPanel.add(formPanel, BorderLayout.NORTH);
        centerPanel.add(tablePanel, BorderLayout.CENTER);

        add(centerPanel, BorderLayout.CENTER);

        // Management buttons
        JPanel buttonPanel = new JPanel(
                new FlowLayout(FlowLayout.CENTER, 12, 8));

        buttonPanel.setBackground(backgroundColor);

        addButton = new JButton("Add");
        updateButton = new JButton("Update");
        deleteButton = new JButton("Delete");
        clearButton = new JButton("Clear");

        styleButton(addButton, new Color(35, 130, 75));
        styleButton(updateButton, new Color(40, 100, 170));
        styleButton(deleteButton, new Color(190, 55, 55));
        styleButton(clearButton, new Color(100, 110, 125));

        buttonPanel.add(addButton);
        buttonPanel.add(updateButton);
        buttonPanel.add(deleteButton);
        buttonPanel.add(clearButton);

        statusLabel = new JLabel("Ready to manage campus information.");
        statusLabel.setForeground(darkBlue);

        JPanel bottomPanel = new JPanel(new BorderLayout());
        bottomPanel.setBackground(backgroundColor);

        bottomPanel.add(statusLabel, BorderLayout.NORTH);
        bottomPanel.add(buttonPanel, BorderLayout.CENTER);

        add(bottomPanel, BorderLayout.SOUTH);

        // Button actions
        addButton.addActionListener(e -> addInformation());
        updateButton.addActionListener(e -> updateInformation());
        deleteButton.addActionListener(e -> deleteInformation());
        clearButton.addActionListener(e -> clearForm());

        // Load selected record into the form
        informationTable.getSelectionModel().addListSelectionListener(e -> {
            if (!e.getValueIsAdjusting()) {
                loadSelectedRecord();
            }
        });
    }

    // Styles the text fields
    private void styleTextField(JTextField field) {

        field.setFont(new Font("Arial", Font.PLAIN, 14));

        field.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(
                        new Color(210, 220, 235), 1, true),
                BorderFactory.createEmptyBorder(8, 10, 8, 10)
        ));

        field.setPreferredSize(new Dimension(200, 38));
    }

    // Styles the buttons with rounded edges and hover effects
    private void styleButton(JButton button, Color color) {

        button.setBackground(color);
        button.setForeground(Color.WHITE);
        button.setFont(new Font("Arial", Font.BOLD, 13));

        button.setFocusPainted(false);
        button.setBorderPainted(false);
        button.setContentAreaFilled(false);
        button.setOpaque(false);

        button.setCursor(new Cursor(Cursor.HAND_CURSOR));
        button.setPreferredSize(new Dimension(110, 38));

        button.setUI(new BasicButtonUI() {

            @Override
            public void paint(Graphics g, JComponent c) {

                Graphics2D g2 = (Graphics2D) g.create();

                g2.setRenderingHint(
                        RenderingHints.KEY_ANTIALIASING,
                        RenderingHints.VALUE_ANTIALIAS_ON);

                Color currentColor = button.getBackground();

                if (button.getModel().isRollover()) {
                    currentColor = currentColor.darker();
                }

                g2.setColor(currentColor);

                g2.fillRoundRect(
                        0, 0,
                        c.getWidth(),
                        c.getHeight(),
                        18, 18);

                g2.dispose();

                super.paint(g, c);
            }
        });
    }

    // Adds information to the table
    private void addInformation() {

        String title = titleField.getText().trim();
        String keywords = keywordsField.getText().trim();
        String answer = answerArea.getText().trim();
        String source = sourceField.getText().trim();
        String category = (String) categoryBox.getSelectedItem();

        if (title.isEmpty() || keywords.isEmpty()
                || answer.isEmpty() || source.isEmpty()) {

            JOptionPane.showMessageDialog(this,
                    "Please fill in all fields.");
            return;
        }

        tableModel.addRow(new Object[]{
                title, keywords, category, answer, source
        });

        statusLabel.setText("Information added successfully.");
        clearForm();
    }

    // Updates selected information
    private void updateInformation() {

        int row = informationTable.getSelectedRow();

        if (row == -1) {
            JOptionPane.showMessageDialog(this,
                    "Please select a record to update.");
            return;
        }

        String title = titleField.getText().trim();
        String keywords = keywordsField.getText().trim();
        String answer = answerArea.getText().trim();
        String source = sourceField.getText().trim();

        if (title.isEmpty() || keywords.isEmpty()
                || answer.isEmpty() || source.isEmpty()) {

            JOptionPane.showMessageDialog(this,
                    "Please fill in all fields.");
            return;
        }

        tableModel.setValueAt(title, row, 0);
        tableModel.setValueAt(keywords, row, 1);
        tableModel.setValueAt(categoryBox.getSelectedItem(), row, 2);
        tableModel.setValueAt(answer, row, 3);
        tableModel.setValueAt(source, row, 4);

        statusLabel.setText("Information updated successfully.");
        clearForm();
    }

    // Deletes selected information
    private void deleteInformation() {

        int row = informationTable.getSelectedRow();

        if (row == -1) {
            JOptionPane.showMessageDialog(this,
                    "Please select a record to delete.");
            return;
        }

        int choice = JOptionPane.showConfirmDialog(this,
                "Are you sure you want to delete this record?",
                "Confirm Delete",
                JOptionPane.YES_NO_OPTION);

        if (choice == JOptionPane.YES_OPTION) {

            tableModel.removeRow(row);

            statusLabel.setText("Information deleted successfully.");
            clearForm();
        }
    }

    // Loads selected record into the form
    private void loadSelectedRecord() {

        int row = informationTable.getSelectedRow();

        if (row == -1) {
            return;
        }

        titleField.setText(tableModel.getValueAt(row, 0).toString());
        keywordsField.setText(tableModel.getValueAt(row, 1).toString());
        categoryBox.setSelectedItem(tableModel.getValueAt(row, 2));
        answerArea.setText(tableModel.getValueAt(row, 3).toString());
        sourceField.setText(tableModel.getValueAt(row, 4).toString());
    }

    // Clears the form
    private void clearForm() {

        titleField.setText("");
        keywordsField.setText("");
        answerArea.setText("");
        sourceField.setText("");

        categoryBox.setSelectedIndex(0);
        informationTable.clearSelection();
    }

    // Temporary test method
    public static void main(String[] args) {

        JFrame frame = new JFrame("CampusConnect - Admin Panel");

        frame.setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
        frame.setSize(950, 700);
        frame.setLocationRelativeTo(null);

        frame.add(new AdminPanel());

        frame.setVisible(true);
    }
}
