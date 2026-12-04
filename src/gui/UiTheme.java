package gui;

import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Dimension;
import java.awt.Font;
import java.awt.Insets;
import java.io.BufferedReader;
import java.io.FileReader;
import service.DataPaths;
import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTable;
import javax.swing.JTextField;
import javax.swing.plaf.basic.BasicButtonUI;
import javax.swing.table.DefaultTableCellRenderer;
import javax.swing.table.DefaultTableModel;
import javax.swing.table.JTableHeader;

public final class UiTheme {

    public static final Color SIDEBAR = new Color(30, 41, 59);
    public static final Color PRIMARY = new Color(29, 78, 216);
    public static final Color SUCCESS = new Color(21, 128, 61);
    public static final Color WARNING = new Color(180, 83, 9);
    public static final Color DANGER = new Color(185, 28, 28);
    public static final Color CONTENT = new Color(248, 250, 252);
    public static final Color CARD = Color.WHITE;
    public static final Color TEXT = new Color(15, 23, 42);
    public static final Color MUTED = new Color(100, 116, 139);
    public static final Color BORDER = new Color(203, 213, 225);

    public static final Font SEGOU_UI = new Font("Segoe UI", Font.PLAIN, 14);
    public static final Font SEGOU_UI_BOLD = new Font("Segoe UI", Font.BOLD, 14);

    private UiTheme() {
    }

    public static void applyDefaults() {
        javax.swing.UIManager.put("Label.font", SEGOU_UI);
        javax.swing.UIManager.put("Button.font", SEGOU_UI_BOLD);
        javax.swing.UIManager.put("TextField.font", SEGOU_UI);
        javax.swing.UIManager.put("PasswordField.font", SEGOU_UI);
        javax.swing.UIManager.put("Table.font", SEGOU_UI);
        javax.swing.UIManager.put("TableHeader.font", SEGOU_UI_BOLD);
    }

    public static JButton createButton(String text, Color background) {
        JButton button = new TextSizedButton(text);
        button.setUI(new BasicButtonUI());
        configureButton(button, background, false);
        return button;
    }

    public static JButton createPrimaryButton(String text) {
        return createSemanticButton(text, new Color(31, 78, 120), Color.WHITE);
    }

    public static JButton createSecondaryButton(String text) {
        return createSemanticButton(text, new Color(217, 231, 245),
                new Color(23, 54, 93));
    }

    public static JButton createUpdateButton(String text) {
        return createSemanticButton(text, new Color(46, 125, 50), Color.WHITE);
    }

    public static JButton createDangerButton(String text) {
        return createSemanticButton(text, new Color(179, 38, 30), Color.WHITE);
    }

    public static JButton createSemanticButton(String text, Color background,
            Color foreground) {
        JButton button = new TextSizedButton(text);
        button.setUI(new BasicButtonUI());
        configureButton(button, background, foreground, false);
        return button;
    }

    public static JButton createNavigationButton(String text) {
        return createNavigationButton(text, SIDEBAR);
    }

    public static JButton createLargeNavigationButton(String text) {
        return createLargeNavigationButton(text, SIDEBAR);
    }

    public static JButton createLargeNavigationButton(String text,
            Color background) {
        JButton button = createNavigationButton(text, background);
        button.setPreferredSize(null);
        Dimension preferred = button.getPreferredSize();
        Dimension labelSize = getButtonLabelSize(button);
        Dimension size = new Dimension(Math.max(Math.max(preferred.width,
                labelSize.width), 180), Math.max(Math.max(preferred.height,
                labelSize.height), 50));
        button.setPreferredSize(size);
        button.setMaximumSize(new Dimension(Integer.MAX_VALUE, size.height));
        return button;
    }

    public static void fitSidebarToNavigation(JPanel sidebar, JPanel navigation) {
        Dimension sidebarSize = sidebar.getPreferredSize();
        Dimension navigationSize = navigation.getPreferredSize();
        sidebar.setPreferredSize(new Dimension(
                Math.max(sidebarSize.width, navigationSize.width),
                sidebarSize.height));
    }

    public static JButton createNavigationButton(String text, Color background) {
        JButton button = new TextSizedButton(text);
        configureButton(button, background, background.equals(SIDEBAR));
        button.setHorizontalAlignment(javax.swing.SwingConstants.LEFT);
        button.setBorder(BorderFactory.createEmptyBorder(10, 16, 10, 16));
        button.setMaximumSize(new Dimension(Integer.MAX_VALUE,
                Math.max(44, button.getPreferredSize().height)));
        return button;
    }

    public static void setActionButtonSize(JButton button) {
        button.setPreferredSize(null);
        Dimension preferred = button.getPreferredSize();
        Dimension labelSize = getButtonLabelSize(button);
        button.setPreferredSize(new Dimension(Math.max(Math.max(preferred.width,
                labelSize.width), 140), Math.max(labelSize.height, 48)));
    }

    private static Dimension getButtonLabelSize(JButton button) {
        java.awt.Insets insets = button.getInsets();
        java.awt.Insets margin = button.getMargin();
        java.awt.FontMetrics metrics = button.getFontMetrics(button.getFont());
        return new Dimension(metrics.stringWidth(button.getText())
                + insets.left + insets.right + margin.left + margin.right + 8,
                metrics.getHeight() + insets.top + insets.bottom
                        + margin.top + margin.bottom);
    }

    private static final class TextSizedButton extends JButton {
        private TextSizedButton(String text) {
            super(text);
        }

        @Override
        public Dimension getPreferredSize() {
            Dimension preferred = super.getPreferredSize();
            Dimension label = getButtonLabelSize(this);
            return new Dimension(Math.max(preferred.width, label.width),
                    Math.max(preferred.height, label.height));
        }

        @Override
        public Dimension getMinimumSize() {
            return getPreferredSize();
        }
    }

    private static void configureButton(JButton button, Color background,
            boolean navigation) {
        configureButton(button, background, Color.WHITE, navigation);
    }

    private static void configureButton(JButton button, Color background,
            Color foreground, boolean navigation) {
        Color normal = background;
        Color hover = navigation ? new Color(51, 65, 85) : background.darker();
        Color pressed = navigation ? new Color(15, 23, 42)
                : background.darker().darker();
        boolean lightBackground = luminance(background) > 0.55;
        Color disabled = lightBackground
                ? new Color(226, 232, 240) : new Color(71, 85, 105);
        Color disabledForeground = lightBackground
                ? new Color(71, 85, 105) : new Color(241, 245, 249);
        button.setFont(SEGOU_UI_BOLD);
        button.setForeground(foreground);
        button.setBackground(normal);
        button.setOpaque(true);
        button.setContentAreaFilled(true);
        button.setBorderPainted(true);
        button.setFocusPainted(false);
        button.setMargin(new Insets(8, 16, 8, 16));
        button.setPreferredSize(new Dimension(
                Math.max(button.getPreferredSize().width, 92), 42));
        button.setCursor(new java.awt.Cursor(java.awt.Cursor.HAND_CURSOR));
        button.setRolloverEnabled(true);
        button.getAccessibleContext().setAccessibleName(button.getText());
        button.getModel().addChangeListener(event -> {
            if (!button.isEnabled()) {
                button.setBackground(disabled);
                button.setForeground(disabledForeground);
            } else if (button.getModel().isPressed()
                    && button.getModel().isArmed()) {
                button.setBackground(pressed);
                button.setForeground(foreground);
            } else if (button.getModel().isRollover()) {
                button.setBackground(hover);
                button.setForeground(foreground);
            } else {
                button.setBackground(normal);
                button.setForeground(foreground);
            }
        });
        button.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(new Color(15, 23, 42), 1),
                BorderFactory.createEmptyBorder(7, 15, 7, 15)));
        button.addFocusListener(new java.awt.event.FocusAdapter() {
            @Override
            public void focusGained(java.awt.event.FocusEvent event) {
                button.setBorder(BorderFactory.createCompoundBorder(
                        BorderFactory.createLineBorder(new Color(245, 158, 11), 3),
                        BorderFactory.createCompoundBorder(
                                BorderFactory.createLineBorder(new Color(15, 23, 42), 2),
                                BorderFactory.createEmptyBorder(5, 13, 5, 13))));
            }

            @Override
            public void focusLost(java.awt.event.FocusEvent event) {
                button.setBorder(BorderFactory.createCompoundBorder(
                        BorderFactory.createLineBorder(new Color(15, 23, 42), 1),
                        BorderFactory.createEmptyBorder(7, 15, 7, 15)));
            }
        });
    }

    private static double luminance(Color color) {
        return (0.2126 * color.getRed() + 0.7152 * color.getGreen()
                + 0.0722 * color.getBlue()) / 255.0;
    }

    public static JPanel createCardPanel() {
        JPanel card = new JPanel();
        card.setBackground(CARD);
        card.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(BORDER),
                BorderFactory.createEmptyBorder(20, 20, 20, 20)));
        return card;
    }

    public static JLabel createFieldLabel(String text) {
        JLabel label = new JLabel(text);
        label.setForeground(TEXT);
        label.setFont(SEGOU_UI_BOLD);
        return label;
    }

    public static void styleField(JTextField field) {
        field.setPreferredSize(new Dimension(260, 38));
        field.setFont(SEGOU_UI);
        field.setForeground(TEXT);
        field.setBackground(CARD);
        field.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(BORDER),
                BorderFactory.createEmptyBorder(8, 12, 8, 12)));
    }

    public static JScrollPane createTableScroll(JTable table) {
        JScrollPane scrollPane = new JScrollPane(table);
        scrollPane.setBorder(BorderFactory.createLineBorder(BORDER));
        scrollPane.setPreferredSize(new Dimension(590, 0));
        return scrollPane;
    }

    public static JPanel createSidebar(String role) {
        JPanel sidebar = new JPanel();
        sidebar.setLayout(new BorderLayout());
        sidebar.setBackground(SIDEBAR);
        sidebar.setPreferredSize(new Dimension(230, 0));

        JPanel brand = new JPanel();
        brand.setLayout(new BorderLayout());
        brand.setBackground(SIDEBAR);
        brand.setBorder(BorderFactory.createEmptyBorder(24, 20, 24, 20));

        JLabel logo = new JLabel("SD");
        logo.setFont(new Font("Segoe UI", Font.BOLD, 20));
        logo.setForeground(SIDEBAR);
        logo.setOpaque(true);
        logo.setBackground(Color.WHITE);
        logo.setHorizontalAlignment(javax.swing.SwingConstants.CENTER);
        logo.setPreferredSize(new Dimension(44, 44));
        logo.setBorder(BorderFactory.createEmptyBorder(8, 8, 8, 8));

        JPanel brandText = new JPanel();
        brandText.setOpaque(false);
        brandText.setLayout(new BorderLayout());
        JLabel academy = new JLabel("SDAMS");
        academy.setFont(new Font("Segoe UI", Font.BOLD, 18));
        academy.setForeground(Color.WHITE);
        JLabel roleLabel = new JLabel(role);
        roleLabel.setFont(new Font("Segoe UI", Font.PLAIN, 12));
        roleLabel.setForeground(new Color(148, 163, 184));
        brandText.add(academy, BorderLayout.NORTH);
        brandText.add(roleLabel, BorderLayout.CENTER);

        JPanel brandRow = new JPanel(new BorderLayout(12, 0));
        brandRow.setOpaque(false);
        brandRow.add(logo, BorderLayout.WEST);
        brandRow.add(brandText, BorderLayout.CENTER);
        brand.add(brandRow, BorderLayout.CENTER);
        sidebar.add(brand, BorderLayout.NORTH);

        return sidebar;
    }

    public static JPanel createHeader(String title, String subtitle) {
        JPanel header = new JPanel(new BorderLayout());
        header.setBackground(CARD);
        header.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createMatteBorder(0, 0, 1, 0, BORDER),
                BorderFactory.createEmptyBorder(18, 28, 18, 28)));

        JPanel titles = new JPanel(new BorderLayout());
        titles.setOpaque(false);
        JLabel titleLabel = new JLabel(title);
        titleLabel.setFont(new Font("Segoe UI", Font.BOLD, 24));
        titleLabel.setForeground(TEXT);
        JLabel subtitleLabel = new JLabel(subtitle);
        subtitleLabel.setFont(SEGOU_UI);
        subtitleLabel.setForeground(MUTED);
        titles.add(titleLabel, BorderLayout.NORTH);
        titles.add(subtitleLabel, BorderLayout.CENTER);
        header.add(titles, BorderLayout.WEST);

        return header;
    }

    public static JPanel createStatCard(String title, String value, String accent) {
        JPanel card = new JPanel(new BorderLayout());
        card.setBackground(CARD);
        card.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createMatteBorder(0, 4, 0, 0,
                        PRIMARY),
                BorderFactory.createEmptyBorder(18, 18, 18, 18)));

        JLabel titleLabel = new JLabel(title);
        titleLabel.setFont(SEGOU_UI_BOLD);
        titleLabel.setForeground(MUTED);

        JLabel valueLabel = new JLabel(value);
        valueLabel.setFont(new Font("Segoe UI", Font.BOLD, 28));
        valueLabel.setForeground(TEXT);
        JScrollPane valueScroll = new JScrollPane(valueLabel,
                JScrollPane.VERTICAL_SCROLLBAR_NEVER,
                JScrollPane.HORIZONTAL_SCROLLBAR_AS_NEEDED);
        valueScroll.setBorder(null);
        valueScroll.setOpaque(false);
        valueScroll.getViewport().setOpaque(false);

        JLabel accentLabel = new JLabel(accent);
        accentLabel.setFont(new Font("Segoe UI", Font.PLAIN, 12));
        accentLabel.setForeground(MUTED);

        JPanel cardText = new JPanel(new BorderLayout());
        cardText.setOpaque(false);
        cardText.add(titleLabel, BorderLayout.NORTH);
        cardText.add(valueScroll, BorderLayout.CENTER);
        cardText.add(accentLabel, BorderLayout.SOUTH);
        card.add(cardText, BorderLayout.CENTER);

        return card;
    }

    public static void styleTable(JTable table) {
        table.setRowHeight(38);
        table.setShowHorizontalLines(true);
        table.setShowVerticalLines(false);
        table.setGridColor(new Color(226, 232, 240));
        table.setSelectionBackground(new Color(219, 234, 254));
        table.setSelectionForeground(TEXT);
        table.setAutoCreateRowSorter(true);
        table.setFillsViewportHeight(true);

        JTableHeader header = table.getTableHeader();
        header.setFont(SEGOU_UI_BOLD);
        header.setForeground(TEXT);
        header.setBackground(new Color(241, 245, 249));
        header.setPreferredSize(new Dimension(0, 42));

        DefaultTableCellRenderer renderer =
                new DefaultTableCellRenderer();
        renderer.setBorder(BorderFactory.createEmptyBorder(0, 10, 0, 10));
        table.setDefaultRenderer(Object.class, renderer);
    }

    public static int countLines(String relativePath) {
        int count = 0;
        try (BufferedReader reader = new BufferedReader(
                new FileReader(DataPaths.resolve(relativePath).toFile()))) {
            while (reader.readLine() != null) {
                count++;
            }
        } catch (Exception ignored) {
            return 0;
        }
        return count;
    }

    public static JPanel createRecentTablePanel(String title, String relativePath,
            String[] columns) {
        JPanel panel = new JPanel(new BorderLayout());
        panel.setOpaque(false);
        panel.setBorder(BorderFactory.createEmptyBorder(0, 24, 24, 24));

        JLabel heading = new JLabel(title);
        heading.setFont(SEGOU_UI_BOLD);
        heading.setForeground(TEXT);
        heading.setBorder(BorderFactory.createEmptyBorder(0, 0, 10, 0));
        panel.add(heading, BorderLayout.NORTH);

        DefaultTableModel model = new DefaultTableModel(columns, 0) {
            @Override
            public boolean isCellEditable(int row, int column) {
                return false;
            }
        };
        JTable table = new JTable(model);
        styleTable(table);
        try (BufferedReader reader = new BufferedReader(
                new FileReader(DataPaths.resolve(relativePath).toFile()))) {
            String line;
            int added = 0;
            java.util.ArrayList<Object[]> rows = new java.util.ArrayList<>();
            while ((line = reader.readLine()) != null && added < 8) {
                String[] data = line.split(",", -1);
                Object[] row = new Object[columns.length];
                if (relativePath.replace('\\', '/')
                        .endsWith("/payments.txt") && data.length == 8) {
                    int[] paymentColumns = {0, 1, 4};
                    for (int i = 0; i < columns.length; i++) {
                        int sourceColumn = i < paymentColumns.length
                                ? paymentColumns[i] : i;
                        row[i] = sourceColumn < data.length
                                ? data[sourceColumn].trim() : "";
                    }
                    rows.add(0, row);
                    added++;
                    continue;
                }
                if (columns.length == 4
                        && relativePath.replace('\\', '/')
                                .endsWith("/attendance.txt")
                        && data.length == 3) {
                    row[0] = data[0].trim();
                    row[1] = "";
                    row[2] = data[1].trim();
                    row[3] = data[2].trim();
                    rows.add(0, row);
                    added++;
                    continue;
                }
                for (int i = 0; i < columns.length; i++) {
                    row[i] = i < data.length ? data[i].trim() : "";
                }
                rows.add(0, row);
                added++;
            }
            for (Object[] row : rows) {
                model.addRow(row);
            }
        } catch (Exception ignored) {
        }
        if (model.getRowCount() == 0) {
            model.addRow(new Object[]{"No recent activity"});
        }

        JScrollPane scroll = new JScrollPane(table);
        scroll.setBorder(BorderFactory.createLineBorder(BORDER));
        scroll.setPreferredSize(new Dimension(0, 220));
        panel.add(scroll, BorderLayout.CENTER);
        return panel;
    }

    public static double readPaymentRevenue(String relativePath) {
        double total = 0;
        try (BufferedReader reader = new BufferedReader(
                new FileReader(DataPaths.resolve(relativePath).toFile()))) {
            String line;
            while ((line = reader.readLine()) != null) {
                String[] data = line.split(",");
                if (data.length >= 2) {
                    try {
                        total += Double.parseDouble(data[1].trim());
                    } catch (NumberFormatException ignored) {
                    }
                }
            }
        } catch (Exception ignored) {
            return 0;
        }
        return total;
    }

    public static java.math.BigDecimal readPaymentRevenueExact(String relativePath) {
        java.math.BigDecimal total = java.math.BigDecimal.ZERO;
        try (BufferedReader reader = new BufferedReader(
                new FileReader(DataPaths.resolve(relativePath).toFile()))) {
            String line;
            while ((line = reader.readLine()) != null) {
                String[] data = line.split(",");
                int amountColumn = data.length == 8 ? 4 : 1;
                if (data.length > amountColumn) {
                    try {
                        total = total.add(new java.math.BigDecimal(
                                data[amountColumn].trim()));
                    } catch (NumberFormatException ignored) {
                    }
                }
            }
        } catch (Exception ignored) {
            return java.math.BigDecimal.ZERO;
        }
        return total.setScale(2, java.math.RoundingMode.HALF_UP);
    }
}
