package gui;

import java.awt.BorderLayout;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.GridLayout;
import java.awt.event.ActionListener;
import java.time.LocalDate;
import java.util.List;
import java.util.TreeSet;
import javax.swing.BorderFactory;
import javax.swing.JComboBox;
import javax.swing.JFrame;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JSpinner;
import javax.swing.JTable;
import javax.swing.JTextField;
import javax.swing.SpinnerNumberModel;
import javax.swing.event.DocumentEvent;
import javax.swing.event.DocumentListener;
import javax.swing.event.ListSelectionEvent;
import javax.swing.table.DefaultTableModel;
import model.Equipment;
import model.SessionContext;
import service.EquipmentService;
import service.IdGenerator;

public final class EquipmentManagementForm extends JFrame {

    private final EquipmentService service = new EquipmentService();
    private final SessionContext session;
    private final DefaultTableModel model = new DefaultTableModel(new Object[]{
        "Equipment ID", "Name", "Category", "Quantity", "Condition",
        "Location", "Reorder Level", "Last Updated", "Stock Status", "Active"
    }, 0) {
        @Override
        public boolean isCellEditable(int row, int column) {
            return false;
        }
    };
    private final JTable table = new JTable(model);
    private final JLabel emptyState =
            new JLabel("No equipment matches the selected filters.");
    private final JTextField search = new JTextField(18);
    private final JComboBox<String> categoryFilter = allFilter();
    private final JComboBox<String> conditionFilter = allFilter();
    private final JComboBox<String> locationFilter = allFilter();
    private final JTextField id = new JTextField();
    private final JTextField name = new JTextField();
    private final JComboBox<String> category =
            new JComboBox<>(EquipmentService.getCategories().toArray(String[]::new));
    private final JSpinner quantity = new JSpinner(
            new SpinnerNumberModel(0, 0, 1000000, 1));
    private final JComboBox<String> condition =
            new JComboBox<>(EquipmentService.getConditions().toArray(String[]::new));
    private final JTextField location = new JTextField();
    private final JSpinner reorderLevel = new JSpinner(
            new SpinnerNumberModel(0, 0, 1000000, 1));
    private final JComboBox<String> active =
            new JComboBox<>(new String[]{"Active", "Inactive"});
    private final JLabel lastUpdated = new JLabel("Not saved");
    private final javax.swing.JButton save =
            UiTheme.createButton("Save", UiTheme.PRIMARY);
    private final javax.swing.JButton update =
            UiTheme.createButton("Update", UiTheme.WARNING);
    private final javax.swing.JButton delete =
            UiTheme.createButton("Delete", UiTheme.DANGER);
    private final javax.swing.JButton deactivate =
            UiTheme.createButton("Deactivate", UiTheme.DANGER);
    private boolean addMode = true;
    private boolean loading;

    public EquipmentManagementForm() {
        this(new SessionContext("", "", ""));
    }

    public EquipmentManagementForm(SessionContext session) {
        this.session = session;
        UiTheme.applyDefaults();
        setTitle("SDAMS - Equipment Management");
        setDefaultCloseOperation(JFrame.DISPOSE_ON_CLOSE);
        setMinimumSize(new Dimension(1000, 640));
        setSize(1220, 740);
        setLocationRelativeTo(null);
        buildForm();
        styleFields();
        attachEvents();
        refreshFilters();
        refreshTable();
        beginNewRecord();
    }

    private void buildForm() {
        JPanel root = new JPanel(new BorderLayout(12, 12));
        root.setBorder(BorderFactory.createEmptyBorder(16, 16, 16, 16));
        root.setBackground(UiTheme.CONTENT);

        JPanel header = new JPanel(new BorderLayout(8, 8));
        header.setOpaque(false);
        header.add(UiTheme.createHeader("Equipment Management",
                "Inventory records, condition and stock levels"), BorderLayout.NORTH);
        JPanel filters = new JPanel(new FlowLayout(FlowLayout.LEFT, 8, 4));
        filters.setOpaque(false);
        filters.add(new JLabel("Search"));
        filters.add(search);
        filters.add(new JLabel("Category"));
        filters.add(categoryFilter);
        filters.add(new JLabel("Condition"));
        filters.add(conditionFilter);
        filters.add(new JLabel("Location"));
        filters.add(locationFilter);
        header.add(filters, BorderLayout.CENTER);

        table.setSelectionMode(javax.swing.ListSelectionModel.SINGLE_SELECTION);
        UiTheme.styleTable(table);
        table.setAutoCreateRowSorter(true);
        JPanel details = createDetailsPanel();
        details.setPreferredSize(new Dimension(340, 300));
        JPanel results = new JPanel(new BorderLayout());
        results.setOpaque(false);
        results.add(new JScrollPane(table), BorderLayout.CENTER);
        emptyState.setForeground(UiTheme.MUTED);
        results.add(emptyState, BorderLayout.SOUTH);
        root.add(header, BorderLayout.NORTH);
        root.add(results, BorderLayout.CENTER);
        root.add(details, BorderLayout.EAST);
        root.add(createActionsPanel(), BorderLayout.SOUTH);
        setContentPane(root);
    }

    private JPanel createDetailsPanel() {
        JPanel panel = new JPanel(new BorderLayout(8, 8));
        panel.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(UiTheme.BORDER),
                BorderFactory.createEmptyBorder(12, 12, 12, 12)));
        panel.setBackground(UiTheme.CARD);
        JPanel fields = new JPanel(new GridLayout(0, 2, 8, 8));
        fields.setOpaque(false);
        addField(fields, "Equipment ID", id);
        addField(fields, "Name", name);
        addField(fields, "Category", category);
        addField(fields, "Quantity", quantity);
        addField(fields, "Condition", condition);
        addField(fields, "Location", location);
        addField(fields, "Reorder Level", reorderLevel);
        addField(fields, "Last Updated", lastUpdated);
        addField(fields, "Status", active);
        panel.add(fields, BorderLayout.NORTH);
        return panel;
    }

    private JPanel createActionsPanel() {
        JPanel panel = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 4));
        panel.setOpaque(false);
        javax.swing.JButton addNew =
                UiTheme.createButton("Add New", UiTheme.PRIMARY);
        javax.swing.JButton clear =
                UiTheme.createButton("Clear", UiTheme.MUTED);
        javax.swing.JButton back =
                UiTheme.createButton("Back", UiTheme.MUTED);
        panel.add(addNew);
        panel.add(save);
        panel.add(update);
        panel.add(deactivate);
        panel.add(delete);
        panel.add(clear);
        panel.add(back);
        addNew.addActionListener(event -> beginNewRecord());
        save.addActionListener(event -> saveRecord());
        update.addActionListener(event -> updateRecord());
        deactivate.addActionListener(event -> deactivateRecord());
        delete.addActionListener(event -> deleteRecord());
        clear.addActionListener(event -> clearEditor());
        back.addActionListener(event -> dispose());
        return panel;
    }

    private void attachEvents() {
        table.getSelectionModel().addListSelectionListener(
                this::selectionChanged);
        DocumentListener documentListener = new DocumentListener() {
            @Override
            public void insertUpdate(DocumentEvent event) {
                refreshTable();
            }

            @Override
            public void removeUpdate(DocumentEvent event) {
                refreshTable();
            }

            @Override
            public void changedUpdate(DocumentEvent event) {
                refreshTable();
            }
        };
        search.getDocument().addDocumentListener(documentListener);
        ActionListener filterListener = event -> refreshTable();
        categoryFilter.addActionListener(filterListener);
        conditionFilter.addActionListener(filterListener);
        locationFilter.addActionListener(filterListener);
        active.addActionListener(event -> setButtons());
    }

    private void styleFields() {
        UiTheme.styleField(id);
        UiTheme.styleField(name);
        UiTheme.styleField(search);
        UiTheme.styleField(location);
        id.setEditable(false);
    }

    private void refreshFilters() {
        String oldCategory = (String) categoryFilter.getSelectedItem();
        String oldCondition = (String) conditionFilter.getSelectedItem();
        String oldLocation = (String) locationFilter.getSelectedItem();
        loading = true;
        categoryFilter.removeAllItems();
        categoryFilter.addItem("All");
        for (String value : EquipmentService.getCategories()) {
            categoryFilter.addItem(value);
        }
        categoryFilter.setSelectedItem(oldCategory == null ? "All" : oldCategory);
        conditionFilter.removeAllItems();
        conditionFilter.addItem("All");
        for (String value : EquipmentService.getConditions()) {
            conditionFilter.addItem(value);
        }
        conditionFilter.setSelectedItem(oldCondition == null
                ? "All" : oldCondition);
        locationFilter.removeAllItems();
        locationFilter.addItem("All");
        TreeSet<String> locations = new TreeSet<>(
                String.CASE_INSENSITIVE_ORDER);
        for (Equipment item : service.getAll()) {
            locations.add(item.getLocation());
        }
        for (String value : locations) {
            locationFilter.addItem(value);
        }
        if (oldLocation != null) {
            locationFilter.setSelectedItem(oldLocation);
        }
        loading = false;
    }

    private void refreshTable() {
        if (loading) {
            return;
        }
        model.setRowCount(0);
        List<Equipment> items = service.filter(search.getText(),
                selected(categoryFilter), selected(conditionFilter),
                selected(locationFilter), null);
        for (Equipment item : items) {
            model.addRow(new Object[]{item.getEquipmentId(), item.getName(),
                item.getCategory(), item.getQuantity(), item.getCondition(),
                item.getLocation(), item.getReorderLevel(),
                item.getLastUpdated(), item.getStockStatus(),
                item.isActive() ? "Active" : "Inactive"});
        }
        emptyState.setVisible(model.getRowCount() == 0);
    }

    private void selectionChanged(ListSelectionEvent event) {
        if (event.getValueIsAdjusting()) {
            return;
        }
        int selected = table.getSelectedRow();
        if (selected < 0) {
            return;
        }
        int row = table.convertRowIndexToModel(selected);
        Equipment item = service.find(String.valueOf(model.getValueAt(row, 0)));
        if (item != null) {
            load(item);
        }
    }

    private void beginNewRecord() {
        try {
            table.clearSelection();
            id.setText(IdGenerator.nextId("E"));
            addMode = true;
            name.setText("");
            category.setSelectedItem("Other");
            quantity.setValue(0);
            condition.setSelectedItem("Good");
            location.setText("");
            reorderLevel.setValue(0);
            active.setSelectedItem("Active");
            lastUpdated.setText("On save");
            setButtons();
        } catch (IllegalStateException ex) {
            showError("Could not generate an equipment ID.", ex);
        }
    }

    private void load(Equipment item) {
        addMode = false;
        id.setText(item.getEquipmentId());
        name.setText(item.getName());
        category.setSelectedItem(item.getCategory());
        quantity.setValue(item.getQuantity());
        condition.setSelectedItem(item.getCondition());
        location.setText(item.getLocation());
        reorderLevel.setValue(item.getReorderLevel());
        active.setSelectedItem(item.isActive() ? "Active" : "Inactive");
        lastUpdated.setText(item.getLastUpdated().toString());
        setButtons();
    }

    private void saveRecord() {
        try {
            service.addWithId(session, id.getText(), name.getText(),
                    (String) category.getSelectedItem(), (Integer) quantity.getValue(),
                    (String) condition.getSelectedItem(), location.getText(),
                    (Integer) reorderLevel.getValue(),
                    "Active".equals(active.getSelectedItem()));
            JOptionPane.showMessageDialog(this, "Equipment saved successfully.",
                    "Equipment", JOptionPane.INFORMATION_MESSAGE);
            refreshFilters();
            refreshTable();
            beginNewRecord();
        } catch (IllegalArgumentException | IllegalStateException ex) {
            showError("Equipment could not be saved.", ex);
        }
    }

    private void updateRecord() {
        if (addMode) {
            return;
        }
        try {
            Equipment updated = new Equipment(id.getText(), name.getText(),
                    (String) category.getSelectedItem(), (Integer) quantity.getValue(),
                    (String) condition.getSelectedItem(), location.getText(),
                    (Integer) reorderLevel.getValue(), LocalDate.now(),
                    "Active".equals(active.getSelectedItem()));
            if (!service.update(session, updated)) {
                JOptionPane.showMessageDialog(this,
                        "The equipment record was not found. Refresh and retry.",
                        "Equipment", JOptionPane.ERROR_MESSAGE);
                return;
            }
            JOptionPane.showMessageDialog(this, "Equipment updated successfully.",
                    "Equipment", JOptionPane.INFORMATION_MESSAGE);
            refreshFilters();
            refreshTable();
            selectId(updated.getEquipmentId());
        } catch (IllegalArgumentException | IllegalStateException ex) {
            showError("Equipment could not be updated.", ex);
        }
    }

    private void deactivateRecord() {
        if (addMode || "Inactive".equals(active.getSelectedItem())) {
            return;
        }
        if (JOptionPane.showConfirmDialog(this,
                "Deactivate this equipment record?", "Confirm Deactivation",
                JOptionPane.YES_NO_OPTION, JOptionPane.WARNING_MESSAGE)
                != JOptionPane.YES_OPTION) {
            return;
        }
        try {
            if (service.deactivate(session, id.getText())) {
                JOptionPane.showMessageDialog(this,
                        "Equipment deactivated successfully.", "Equipment",
                        JOptionPane.INFORMATION_MESSAGE);
                refreshFilters();
                refreshTable();
                selectId(id.getText());
            }
        } catch (IllegalStateException ex) {
            showError("Equipment could not be deactivated.", ex);
        }
    }

    private void deleteRecord() {
        if (addMode) {
            return;
        }
        String selectedId = id.getText();
        if (JOptionPane.showConfirmDialog(this,
                "Permanently delete this equipment record?",
                "Confirm Deletion", JOptionPane.YES_NO_OPTION,
                JOptionPane.WARNING_MESSAGE) != JOptionPane.YES_OPTION) {
            return;
        }
        try {
            if (service.isReferencedByIssue(selectedId)) {
                JOptionPane.showMessageDialog(this,
                        "This equipment is referenced by a facility issue. "
                        + "Deactivate it instead to preserve issue history.",
                        "Deletion Restricted", JOptionPane.WARNING_MESSAGE);
                return;
            }
            if (service.delete(session, selectedId)) {
                JOptionPane.showMessageDialog(this,
                        "Equipment deleted successfully.", "Equipment",
                        JOptionPane.INFORMATION_MESSAGE);
                refreshFilters();
                refreshTable();
                beginNewRecord();
            }
        } catch (IllegalStateException ex) {
            showError("Equipment could not be deleted.", ex);
        }
    }

    private void clearEditor() {
        if (addMode) {
            name.setText("");
            quantity.setValue(0);
            location.setText("");
            reorderLevel.setValue(0);
            return;
        }
        int row = table.getSelectedRow();
        if (row >= 0) {
            selectionChanged(new ListSelectionEvent(table, row, row, false));
        }
    }

    private void selectId(String equipmentId) {
        for (int row = 0; row < model.getRowCount(); row++) {
            if (equipmentId.equalsIgnoreCase(
                    String.valueOf(model.getValueAt(row, 0)))) {
                int viewRow = table.convertRowIndexToView(row);
                if (viewRow >= 0) {
                    table.setRowSelectionInterval(viewRow, viewRow);
                }
                return;
            }
        }
    }

    private void setButtons() {
        save.setEnabled(addMode);
        update.setEnabled(!addMode);
        delete.setEnabled(!addMode);
        deactivate.setEnabled(!addMode && "Active".equals(active.getSelectedItem()));
    }

    private void showError(String title, Exception ex) {
        JOptionPane.showMessageDialog(this,
                title + " " + ex.getMessage(), "Equipment Error",
                JOptionPane.ERROR_MESSAGE);
    }

    private void addField(JPanel panel, String label, java.awt.Component field) {
        panel.add(new JLabel(label));
        panel.add(field);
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
