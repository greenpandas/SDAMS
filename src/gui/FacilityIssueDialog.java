package gui;

import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Component;
import java.awt.Dimension;
import java.awt.GridLayout;
import java.time.LocalDate;
import java.time.format.DateTimeParseException;
import java.util.ArrayList;
import java.util.List;
import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JComboBox;
import javax.swing.JDialog;
import javax.swing.JFrame;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTable;
import javax.swing.JTextField;
import javax.swing.RowFilter;
import javax.swing.table.DefaultTableCellRenderer;
import javax.swing.table.DefaultTableModel;
import javax.swing.table.TableRowSorter;
import model.FacilityIssue;
import service.FacilitiesService;
import service.DropdownService;
import service.IdGenerator;

public final class FacilityIssueDialog extends JDialog {

    private final FacilitiesService service = new FacilitiesService();
    private final JTextField search = new JTextField();
    private final JComboBox<String> statusFilter = new JComboBox<>(
            new String[]{"All statuses", "Open", "In Progress", "Resolved"});
    private final JComboBox<String> categoryFilter = new JComboBox<>(
            new String[]{"All categories", "Facility", "Equipment",
                "Safety", "Cleanliness", "Other", "General"});
    private final JComboBox<String> priorityFilter = new JComboBox<>(
            new String[]{"All priorities", "Low", "Medium", "High", "Urgent"});
    private final JComboBox<String> reporterFilter = new JComboBox<>(
            new String[]{"All reporters"});
    private final DefaultTableModel model = new DefaultTableModel(
            new Object[]{"Issue ID", "Description", "Category", "Priority",
                "Reporter", "Reported Date", "Related Equipment", "Status",
                "Resolved Date", "Resolution Notes"}, 0) {
        @Override
        public boolean isCellEditable(int row, int column) {
            return false;
        }
    };
    private final JTable table = new JTable(model);
    private final TableRowSorter<DefaultTableModel> sorter =
            new TableRowSorter<>(model);

    public FacilityIssueDialog(JFrame owner) {
        super(owner, "Facility Issues", true);
        setDefaultCloseOperation(DISPOSE_ON_CLOSE);
        setSize(900, 520);
        setMinimumSize(new Dimension(720, 420));
        setLocationRelativeTo(owner);
        build();
        reload();
    }

    private void build() {
        JPanel root = new JPanel(new BorderLayout(10, 10));
        root.setBorder(BorderFactory.createEmptyBorder(18, 18, 18, 18));
        root.setBackground(UiTheme.CONTENT);
        JPanel top = new JPanel(new BorderLayout());
        top.setOpaque(false);
        top.add(UiTheme.createHeader("Facility Issues",
                "Track issues through Open, In Progress and Resolved"), BorderLayout.NORTH);
        JPanel filter = new JPanel(new GridLayout(0, 5, 8, 8));
        filter.setOpaque(false);
        UiTheme.styleField(search);
        filter.add(search);
        filter.add(statusFilter);
        filter.add(categoryFilter);
        filter.add(priorityFilter);
        filter.add(reporterFilter);
        top.add(filter, BorderLayout.CENTER);
        root.add(top, BorderLayout.NORTH);
        UiTheme.styleTable(table);
        table.setRowSorter(sorter);
        table.getColumnModel().removeColumn(
                table.getColumnModel().getColumn(0));
        table.getColumnModel().getColumn(6).setCellRenderer(
                new DefaultTableCellRenderer() {
                    @Override
                    public Component getTableCellRendererComponent(JTable source,
                            Object value, boolean selected, boolean focused,
                            int row, int column) {
                        Component cell = super.getTableCellRendererComponent(
                                source, value, selected, focused, row, column);
                        if (!selected) {
                            String status = String.valueOf(value);
                            Color background = FacilityIssue.OPEN.equals(status)
                                    ? UiTheme.DANGER
                                    : FacilityIssue.IN_PROGRESS.equals(status)
                                    ? UiTheme.WARNING : UiTheme.SUCCESS;
                            cell.setBackground(background);
                            cell.setForeground(Color.WHITE);
                        }
                        setHorizontalAlignment(javax.swing.SwingConstants.CENTER);
                        return cell;
                    }
                });
        root.add(new JScrollPane(table), BorderLayout.CENTER);
        JPanel actions = new JPanel();
        actions.setOpaque(false);
        JButton create = UiTheme.createButton("New Issue", UiTheme.SUCCESS);
        JButton change = UiTheme.createButton(
                "Change Status", UiTheme.PRIMARY);
        JButton close = UiTheme.createButton("Close", UiTheme.MUTED);
        actions.add(create);
        actions.add(change);
        actions.add(close);
        root.add(actions, BorderLayout.SOUTH);
        setContentPane(root);

        search.getDocument().addDocumentListener(new javax.swing.event.DocumentListener() {
            @Override
            public void insertUpdate(javax.swing.event.DocumentEvent event) { filter(); }
            @Override
            public void removeUpdate(javax.swing.event.DocumentEvent event) { filter(); }
            @Override
            public void changedUpdate(javax.swing.event.DocumentEvent event) { filter(); }
        });
        statusFilter.addActionListener(event -> filter());
        categoryFilter.addActionListener(event -> filter());
        priorityFilter.addActionListener(event -> filter());
        reporterFilter.addActionListener(event -> filter());
        create.addActionListener(event -> createIssue());
        change.addActionListener(event -> changeStatus());
        close.addActionListener(event -> dispose());
    }

    private void reload() {
        model.setRowCount(0);
        List<FacilityIssue> issues = service.getIssues(null, null, null, null);
        String selectedReporter = (String) reporterFilter.getSelectedItem();
        reporterFilter.removeAllItems();
        reporterFilter.addItem("All reporters");
        java.util.Set<String> reporters = new java.util.TreeSet<>(
                String.CASE_INSENSITIVE_ORDER);
        DropdownService lookups = new DropdownService();
        for (FacilityIssue issue : issues) {
            if (issue.getReportedBy() != null
                    && !issue.getReportedBy().trim().isEmpty()) {
                reporters.add(issue.getReportedBy());
            }
            String equipment = issue.getRelatedEquipmentId().isEmpty()
                    ? "" : lookups.getEquipmentLabel(issue.getRelatedEquipmentId());
            model.addRow(new Object[]{issue.getIssueId(), issue.getDescription(),
                issue.getCategory(), issue.getPriority(), issue.getReportedBy(),
                issue.getReportedDate() == null ? "" : issue.getReportedDate(),
                equipment, issue.getStatus(), issue.getResolvedDate() == null
                        ? "" : issue.getResolvedDate(), issue.getResolutionNotes()});
        }
        for (String reporter : reporters) {
            reporterFilter.addItem(reporter);
        }
        if (selectedReporter != null) {
            reporterFilter.setSelectedItem(selectedReporter);
        }
        filter();
    }

    private void filter() {
        List<RowFilter<Object, Object>> filters = new ArrayList<>();
        String query = search.getText().trim();
        if (!query.isEmpty()) {
            filters.add(RowFilter.regexFilter("(?i)"
                    + java.util.regex.Pattern.quote(query)));
        }
        String status = (String) statusFilter.getSelectedItem();
        if (status != null && !"All statuses".equals(status)) {
            filters.add(RowFilter.regexFilter("^"
                    + java.util.regex.Pattern.quote(status) + "$", 7));
        }
        String category = (String) categoryFilter.getSelectedItem();
        if (category != null && !"All categories".equals(category)) {
            filters.add(RowFilter.regexFilter("^"
                    + java.util.regex.Pattern.quote(category) + "$", 2));
        }
        String priority = (String) priorityFilter.getSelectedItem();
        if (priority != null && !"All priorities".equals(priority)) {
            filters.add(RowFilter.regexFilter("^"
                    + java.util.regex.Pattern.quote(priority) + "$", 3));
        }
        String reporter = (String) reporterFilter.getSelectedItem();
        if (reporter != null && !"All reporters".equals(reporter)) {
            filters.add(RowFilter.regexFilter("^"
                    + java.util.regex.Pattern.quote(reporter) + "$", 4));
        }
        sorter.setRowFilter(filters.isEmpty() ? null : RowFilter.andFilter(filters));
    }

    private void createIssue() {
        JTextField description = new JTextField();
        JTextField reporter = new JTextField();
        JTextField reportedDate = new JTextField(LocalDate.now().toString());
        JComboBox<String> category = new JComboBox<>(new String[]{
            "Facility", "Equipment", "Safety", "Cleanliness", "Other"});
        JComboBox<String> priority = new JComboBox<>(new String[]{
            "Low", "Medium", "High", "Urgent"});
        JComboBox<ComboItem> equipment = new JComboBox<>();
        equipment.addItem(new ComboItem("", "-- No related equipment --"));
        for (ComboItem option : new DropdownService().getEquipmentOptions()) {
            equipment.addItem(option);
        }
        JPanel form = new JPanel(new GridLayout(0, 2, 8, 8));
        form.add(new JLabel("Description"));
        form.add(description);
        form.add(new JLabel("Category"));
        form.add(category);
        form.add(new JLabel("Priority"));
        form.add(priority);
        form.add(new JLabel("Reporter"));
        form.add(reporter);
        form.add(new JLabel("Reported date (yyyy-MM-dd)"));
        form.add(reportedDate);
        form.add(new JLabel("Related equipment"));
        form.add(equipment);
        if (JOptionPane.showConfirmDialog(this, form, "Create Facility Issue",
                JOptionPane.OK_CANCEL_OPTION, JOptionPane.PLAIN_MESSAGE)
                != JOptionPane.OK_OPTION) {
            return;
        }
        LocalDate date;
        try {
            date = LocalDate.parse(reportedDate.getText().trim());
        } catch (DateTimeParseException ex) {
            warn("Enter the reported date in yyyy-MM-dd format.");
            return;
        }
        ComboItem selectedEquipment = (ComboItem) equipment.getSelectedItem();
        String equipmentId = selectedEquipment == null ? ""
                : selectedEquipment.getId();
        String issueId;
        try {
            issueId = IdGenerator.nextId("I");
        } catch (IllegalStateException ex) {
            warn("A new issue ID could not be generated.");
            return;
        }
        if (!service.addIssue(issueId, description.getText(),
                String.valueOf(category.getSelectedItem()),
                String.valueOf(priority.getSelectedItem()), reporter.getText(),
                date, equipmentId)) {
            warn("Issue details are incomplete or invalid.");
            return;
        }
        reload();
    }

    private void changeStatus() {
        int selected = table.getSelectedRow();
        if (selected < 0) {
            warn("Select an issue first.");
            return;
        }
        int modelRow = table.convertRowIndexToModel(selected);
        String id = String.valueOf(model.getValueAt(modelRow, 0));
        String current = String.valueOf(model.getValueAt(modelRow, 7));
        Object choice = JOptionPane.showInputDialog(this,
                "Select the new issue status:", "Update Issue Status",
                JOptionPane.QUESTION_MESSAGE, null,
                new String[]{"Open", "In Progress", "Resolved"}, current);
        if (choice == null) {
            return;
        }
        String newStatus = String.valueOf(choice);
        String notes = "";
        LocalDate resolvedDate = null;
        if (FacilityIssue.RESOLVED.equals(newStatus)) {
            if (JOptionPane.showConfirmDialog(this,
                    "Confirm that this issue has been resolved?",
                    "Confirm Resolution", JOptionPane.YES_NO_OPTION,
                    JOptionPane.WARNING_MESSAGE) != JOptionPane.YES_OPTION) {
                return;
            }
            notes = JOptionPane.showInputDialog(this,
                    "Resolution notes are required:", "Resolution Notes",
                    JOptionPane.QUESTION_MESSAGE);
            if (notes == null || notes.trim().isEmpty()) {
                warn("Resolution notes are required.");
                return;
            }
            String date = JOptionPane.showInputDialog(this,
                    "Resolution date (yyyy-MM-dd):", LocalDate.now().toString());
            if (date == null) {
                return;
            }
            try {
                resolvedDate = LocalDate.parse(date.trim());
            } catch (DateTimeParseException ex) {
                warn("Enter the resolution date in yyyy-MM-dd format.");
                return;
            }
            if (resolvedDate.isAfter(LocalDate.now())) {
                warn("Resolution date cannot be in the future.");
                return;
            }
        }
        if (!service.updateIssueStatus(id, newStatus, notes, resolvedDate)) {
            warn("The issue status could not be updated.");
            return;
        }
        reload();
    }

    private void warn(String message) {
        JOptionPane.showMessageDialog(this, message, "Facility Issues",
                JOptionPane.WARNING_MESSAGE);
    }
}
