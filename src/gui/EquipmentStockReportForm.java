package gui;

import java.awt.BorderLayout;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.GridLayout;
import java.awt.event.ActionListener;
import java.util.List;
import java.util.TreeSet;
import javax.swing.BorderFactory;
import javax.swing.JComboBox;
import javax.swing.JFrame;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTable;
import javax.swing.JTextField;
import javax.swing.event.DocumentEvent;
import javax.swing.event.DocumentListener;
import javax.swing.table.DefaultTableModel;
import model.Equipment;
import service.EquipmentService;

public final class EquipmentStockReportForm extends JFrame {

    private final EquipmentService service = new EquipmentService();
    private final DefaultTableModel model = new DefaultTableModel(new Object[]{
        "Equipment ID", "Name", "Category", "Quantity", "Reorder Level",
        "Condition", "Location", "Stock Status", "Active"
    }, 0) {
        @Override
        public boolean isCellEditable(int row, int column) {
            return false;
        }
    };
    private final JTable table = new JTable(model);
    private final JTextField search = new JTextField(18);
    private final JComboBox<String> category = allFilter();
    private final JComboBox<String> location = allFilter();
    private final JComboBox<String> condition = allFilter();
    private final JComboBox<String> status = allFilter();
    private final JLabel totalEquipment = new JLabel("0");
    private final JLabel totalUnits = new JLabel("0");
    private final JLabel lowStock = new JLabel("0");
    private final JLabel outOfStock = new JLabel("0");
    private final JLabel emptyState =
            new JLabel("No equipment matches the selected filters.");
    private boolean loading;

    public EquipmentStockReportForm() {
        UiTheme.applyDefaults();
        setTitle("SDAMS - Stock-Level Report");
        setDefaultCloseOperation(JFrame.DISPOSE_ON_CLOSE);
        setMinimumSize(new Dimension(1000, 620));
        setSize(1160, 700);
        setLocationRelativeTo(null);
        buildForm();
        attachEvents();
        refreshFilters();
        refreshReport();
    }

    private void buildForm() {
        JPanel root = new JPanel(new BorderLayout(10, 10));
        root.setBorder(BorderFactory.createEmptyBorder(16, 16, 16, 16));
        root.setBackground(UiTheme.CONTENT);
        JPanel header = new JPanel(new BorderLayout(8, 8));
        header.setOpaque(false);
        header.add(UiTheme.createHeader("Stock-Level Report",
                "Inventory quantity compared with reorder levels"),
                BorderLayout.NORTH);

        JPanel summary = new JPanel(new GridLayout(1, 4, 12, 0));
        summary.setOpaque(false);
        summary.add(summaryCard("Total Equipment", totalEquipment));
        summary.add(summaryCard("Total Units", totalUnits));
        summary.add(summaryCard("Low Stock", lowStock));
        summary.add(summaryCard("Out of Stock", outOfStock));
        header.add(summary, BorderLayout.CENTER);

        JPanel filters = new JPanel(new FlowLayout(FlowLayout.LEFT, 8, 4));
        filters.setOpaque(false);
        filters.add(new JLabel("Search ID or name"));
        filters.add(search);
        filters.add(new JLabel("Category"));
        filters.add(category);
        filters.add(new JLabel("Location"));
        filters.add(location);
        filters.add(new JLabel("Condition"));
        filters.add(condition);
        filters.add(new JLabel("Stock"));
        filters.add(status);

        JPanel top = new JPanel(new BorderLayout(8, 8));
        top.setOpaque(false);
        top.add(header, BorderLayout.NORTH);
        top.add(filters, BorderLayout.SOUTH);

        table.setAutoCreateRowSorter(true);
        UiTheme.styleTable(table);
        emptyState.setForeground(UiTheme.MUTED);
        JPanel results = new JPanel(new BorderLayout());
        results.setOpaque(false);
        results.add(new JScrollPane(table), BorderLayout.CENTER);
        results.add(emptyState, BorderLayout.SOUTH);

        javax.swing.JButton back =
                UiTheme.createButton("Back", UiTheme.MUTED);
        back.addActionListener(event -> dispose());
        JPanel actions = new JPanel(new FlowLayout(FlowLayout.RIGHT));
        actions.setOpaque(false);
        actions.add(back);
        root.add(top, BorderLayout.NORTH);
        root.add(results, BorderLayout.CENTER);
        root.add(actions, BorderLayout.SOUTH);
        setContentPane(root);
    }

    private JPanel summaryCard(String title, JLabel value) {
        JPanel card = new JPanel(new GridLayout(2, 1, 0, 4));
        card.setBackground(UiTheme.CARD);
        card.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(UiTheme.BORDER),
                BorderFactory.createEmptyBorder(8, 10, 8, 10)));
        JLabel heading = new JLabel(title);
        heading.setForeground(UiTheme.MUTED);
        value.setForeground(UiTheme.TEXT);
        value.setFont(UiTheme.SEGOU_UI_BOLD);
        card.add(heading);
        card.add(value);
        return card;
    }

    private void attachEvents() {
        DocumentListener documentListener = new DocumentListener() {
            @Override
            public void insertUpdate(DocumentEvent event) {
                refreshReport();
            }

            @Override
            public void removeUpdate(DocumentEvent event) {
                refreshReport();
            }

            @Override
            public void changedUpdate(DocumentEvent event) {
                refreshReport();
            }
        };
        search.getDocument().addDocumentListener(documentListener);
        ActionListener filterListener = event -> refreshReport();
        category.addActionListener(filterListener);
        location.addActionListener(filterListener);
        condition.addActionListener(filterListener);
        status.addActionListener(filterListener);
    }

    private void refreshFilters() {
        String oldLocation = (String) location.getSelectedItem();
        loading = true;
        category.removeAllItems();
        category.addItem("All");
        for (String value : EquipmentService.getCategories()) {
            category.addItem(value);
        }
        location.removeAllItems();
        location.addItem("All");
        TreeSet<String> locations = new TreeSet<>(
                String.CASE_INSENSITIVE_ORDER);
        for (Equipment item : service.getAll()) {
            locations.add(item.getLocation());
        }
        for (String value : locations) {
            location.addItem(value);
        }
        if (oldLocation != null) {
            location.setSelectedItem(oldLocation);
        }
        condition.removeAllItems();
        condition.addItem("All");
        for (String value : EquipmentService.getConditions()) {
            condition.addItem(value);
        }
        status.removeAllItems();
        status.addItem("All");
        status.addItem("In Stock");
        status.addItem("Low Stock");
        status.addItem("Out of Stock");
        loading = false;
    }

    private void refreshReport() {
        if (loading) {
            return;
        }
        List<Equipment> all = service.getAll();
        int units = 0;
        int low = 0;
        int out = 0;
        for (Equipment item : all) {
            units += item.getQuantity();
            if ("Low Stock".equals(item.getStockStatus())) {
                low++;
            } else if ("Out of Stock".equals(item.getStockStatus())) {
                out++;
            }
        }
        totalEquipment.setText(Integer.toString(all.size()));
        totalUnits.setText(Integer.toString(units));
        lowStock.setText(Integer.toString(low));
        outOfStock.setText(Integer.toString(out));

        model.setRowCount(0);
        for (Equipment item : service.filter(search.getText(),
                selected(category), selected(condition), selected(location),
                selected(status))) {
            model.addRow(new Object[]{item.getEquipmentId(), item.getName(),
                item.getCategory(), item.getQuantity(), item.getReorderLevel(),
                item.getCondition(), item.getLocation(), item.getStockStatus(),
                item.isActive() ? "Active" : "Inactive"});
        }
        emptyState.setVisible(model.getRowCount() == 0);
    }

    private static JComboBox<String> allFilter() {
        JComboBox<String> filter = new JComboBox<>();
        filter.addItem("All");
        return filter;
    }

    private static String selected(JComboBox<String> combo) {
        return (String) combo.getSelectedItem();
    }
}
