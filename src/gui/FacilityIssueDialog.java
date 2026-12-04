package gui;

import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Component;
import java.awt.Dimension;
import java.awt.GridBagConstraints;
import java.awt.GridBagLayout;
import java.awt.GridLayout;
import java.awt.Insets;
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
import javax.swing.JTextArea;
import javax.swing.JTextField;
import javax.swing.RowFilter;
import javax.swing.event.ListSelectionEvent;
import javax.swing.table.DefaultTableCellRenderer;
import javax.swing.table.DefaultTableModel;
import javax.swing.table.TableRowSorter;
import model.FacilityIssue;
import model.SessionContext;
import service.FacilitiesService;
import service.DropdownService;
import service.IdGenerator;

public final class FacilityIssueDialog extends JDialog {

    private final FacilitiesService service = new FacilitiesService();
    private final SessionContext session;
    private final JTextField search = new JTextField();
    private final JComboBox<String> statusFilter = new JComboBox<>(
            new String[]{"All statuses", "Open", "In Progress", "Resolved"});
    private final JComboBox<String> categoryFilter = new JComboBox<>(
            new String[]{"All categories", "Equipment", "Safety", "Cleaning",
                "Electrical", "Plumbing", "Structural", "Other"});
    private final JComboBox<String> priorityFilter = new JComboBox<>(
            new String[]{"All priorities", "Low", "Medium", "High", "Critical"});
    private final JComboBox<String> reporterFilter = new JComboBox<>(
            new String[]{"All reporters"});
    private final DefaultTableModel model = new DefaultTableModel(
            new Object[]{"Issue ID", "Reporter ID", "Reporter", "Category",
                "Description", "Related Equipment", "Location", "Priority",
                "Reported Date", "Status", "Assigned To",
                "Resolution Notes", "Resolved Date"}, 0) {
        @Override
        public boolean isCellEditable(int row, int column) {
            return false;
        }
    };
    private final JTable table = new JTable(model);
    private final TableRowSorter<DefaultTableModel> sorter =
            new TableRowSorter<>(model);
    private final JTextField issueId = new JTextField();
    private final JTextField reporterId = new JTextField();
    private final JTextField reporterName = new JTextField();
    private final JComboBox<String> category = new JComboBox<>(new String[]{
        "Equipment", "Safety", "Cleaning", "Electrical", "Plumbing",
        "Structural", "Other"});
    private final JTextArea description = new JTextArea(3, 18);
    private final JComboBox<ComboItem> equipment = new JComboBox<>();
    private final JTextField location = new JTextField();
    private final JComboBox<String> priority = new JComboBox<>(
            new String[]{"Low", "Medium", "High", "Critical"});
    private final JTextField reportedDate = new JTextField();
    private final JComboBox<String> status = new JComboBox<>(
            new String[]{"Open", "In Progress", "Resolved"});
    private final JComboBox<ComboItem> assignedTo = new JComboBox<>();
    private final JTextArea resolutionNotes = new JTextArea(3, 18);
    private final JTextField resolvedDate = new JTextField();
    private final JLabel resultCount = new JLabel();
    private JButton save = UiTheme.createPrimaryButton("Create Issue");
    private JButton delete = UiTheme.createDangerButton("Delete Issue");
    private JButton createIssueButton;
    private String selectedIssueId;
    private String originalStatus = FacilityIssue.OPEN;
    private boolean creating;
    private boolean authorized;

    public FacilityIssueDialog(JFrame owner) {
        this(owner, new SessionContext("", "", ""));
    }

    public FacilityIssueDialog(JFrame owner, SessionContext session) {
        super(owner, "Facility Issues", true);
        this.session = session;
        setDefaultCloseOperation(DISPOSE_ON_CLOSE);
        setSize(1240, 760);
        setMinimumSize(new Dimension(1040, 650));
        setLocationRelativeTo(owner);
        build();
        reload();
    }

    private void build() {
        JPanel root = new JPanel(new BorderLayout(12, 12));
        root.setBorder(BorderFactory.createEmptyBorder(16, 16, 16, 16));
        root.setBackground(UiTheme.CONTENT);
        JPanel top = new JPanel(new BorderLayout());
        top.setOpaque(false);
        top.add(UiTheme.createHeader("Facility Issues",
                "View and update all operational issue details"), BorderLayout.NORTH);
        JPanel searchRow = new JPanel(new BorderLayout(8, 8));
        searchRow.setOpaque(false);
        UiTheme.styleField(search);
        searchRow.add(UiTheme.createFieldLabel("Search issues"), BorderLayout.WEST);
        searchRow.add(search, BorderLayout.CENTER);
        searchRow.add(resultCount, BorderLayout.EAST);
        JPanel filter = new JPanel(new GridLayout(1, 4, 8, 8));
        filter.setOpaque(false);
        filter.add(statusFilter);
        filter.add(categoryFilter);
        filter.add(priorityFilter);
        filter.add(reporterFilter);
        JPanel filterPanel = new JPanel(new BorderLayout(0, 8));
        filterPanel.setOpaque(false);
        filterPanel.setBorder(BorderFactory.createEmptyBorder(8, 0, 0, 0));
        filterPanel.add(searchRow, BorderLayout.NORTH);
        filterPanel.add(filter, BorderLayout.SOUTH);
        top.add(filterPanel, BorderLayout.CENTER);
        root.add(top, BorderLayout.NORTH);
        UiTheme.styleTable(table);
        table.setRowSorter(sorter);
        table.setSelectionMode(javax.swing.ListSelectionModel.SINGLE_SELECTION);
        table.setAutoResizeMode(JTable.AUTO_RESIZE_OFF);
        table.setPreferredScrollableViewportSize(new Dimension(650, 400));
        table.getColumnModel().getColumn(1).setMinWidth(0);
        table.getColumnModel().getColumn(1).setMaxWidth(0);
        table.getColumnModel().removeColumn(
                table.getColumnModel().getColumn(0));
        table.getColumnModel().getColumn(8).setCellRenderer(
                new DefaultTableCellRenderer() {
                    @Override
                    public Component getTableCellRendererComponent(JTable source,
                            Object value, boolean selected, boolean focused,
                            int row, int column) {
                        Component cell = super.getTableCellRendererComponent(
                                source, value, selected, focused, row, column);
                        if (!selected) {
                            String issueStatus = String.valueOf(value);
                            Color background = FacilityIssue.OPEN.equals(issueStatus)
                                    ? UiTheme.DANGER
                                    : FacilityIssue.IN_PROGRESS.equals(issueStatus)
                                    ? UiTheme.WARNING : UiTheme.SUCCESS;
                            cell.setBackground(background);
                            cell.setForeground(Color.WHITE);
                        }
                        setHorizontalAlignment(javax.swing.SwingConstants.CENTER);
                        return cell;
                    }
                });
        resultCount.setForeground(UiTheme.MUTED);
        JPanel tablePanel = new JPanel(new BorderLayout());
        tablePanel.setOpaque(false);
        tablePanel.add(new JScrollPane(table), BorderLayout.CENTER);
        JScrollPane editorScroll = new JScrollPane(createEditor());
        editorScroll.setBorder(BorderFactory.createLineBorder(UiTheme.BORDER));
        javax.swing.JSplitPane split = new javax.swing.JSplitPane(
                javax.swing.JSplitPane.HORIZONTAL_SPLIT, tablePanel, editorScroll);
        split.setResizeWeight(0.58);
        root.add(split, BorderLayout.CENTER);
        JPanel actions = new JPanel();
        actions.setOpaque(false);
        createIssueButton = UiTheme.createPrimaryButton("New Issue");
        JButton clear = UiTheme.createSecondaryButton("Clear");
        JButton close = UiTheme.createSecondaryButton("Close");
        UiTheme.setActionButtonSize(createIssueButton);
        UiTheme.setActionButtonSize(save);
        UiTheme.setActionButtonSize(delete);
        UiTheme.setActionButtonSize(clear);
        UiTheme.setActionButtonSize(close);
        actions.add(createIssueButton);
        actions.add(save);
        actions.add(delete);
        actions.add(clear);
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
        createIssueButton.setEnabled(authorized);
        createIssueButton.addActionListener(event -> prepareNewIssue());
        save.addActionListener(event -> saveIssue());
        delete.addActionListener(event -> deleteIssue());
        clear.addActionListener(event -> clearEditor());
        close.addActionListener(event -> dispose());
        table.getSelectionModel().addListSelectionListener(
                (ListSelectionEvent event) -> {
                    if (!event.getValueIsAdjusting()) {
                        loadSelectedIssue();
                    }
                });
        status.addActionListener(event -> setResolutionEnabled());
        populateEditorChoices();
    }

    private void reload() {
        String selectionToRestore = selectedIssueId;
        model.setRowCount(0);
        List<FacilityIssue> issues;
        try {
            issues = service.getIssues(session, null, null, null, null);
            authorized = true;
        } catch (IllegalArgumentException ex) {
            authorized = false;
            resultCount.setText("Sign in as a Facilities Officer to manage issues.");
            save.setEnabled(false);
            delete.setEnabled(false);
            return;
        }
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
            String assignee = issue.getAssignedTo().isEmpty() ? ""
                    : lookups.getFacilitiesOfficerName(issue.getAssignedTo());
            model.addRow(new Object[]{issue.getIssueId(), issue.getReporterId(),
                issue.getReportedBy(), issue.getCategory(), issue.getDescription(),
                equipment, issue.getLocation(), issue.getPriority(),
                issue.getReportedDate() == null ? "" : issue.getReportedDate(),
                issue.getStatus(), assignee, issue.getResolutionNotes(),
                issue.getResolvedDate() == null ? "" : issue.getResolvedDate()});
        }
        for (String reporter : reporters) {
            reporterFilter.addItem(reporter);
        }
        createIssueButton.setEnabled(authorized);
        if (selectedReporter != null) {
            reporterFilter.setSelectedItem(selectedReporter);
        }
        filter();
        if (selectionToRestore != null) {
            selectIssueById(selectionToRestore);
        }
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
                    + java.util.regex.Pattern.quote(status) + "$", 9));
        }
        String category = (String) categoryFilter.getSelectedItem();
        if (category != null && !"All categories".equals(category)) {
            filters.add(RowFilter.regexFilter("^"
                    + java.util.regex.Pattern.quote(category) + "$", 3));
        }
        String priority = (String) priorityFilter.getSelectedItem();
        if (priority != null && !"All priorities".equals(priority)) {
            filters.add(RowFilter.regexFilter("^"
                    + java.util.regex.Pattern.quote(priority) + "$", 7));
        }
        String reporter = (String) reporterFilter.getSelectedItem();
        if (reporter != null && !"All reporters".equals(reporter)) {
            filters.add(RowFilter.regexFilter("^"
                    + java.util.regex.Pattern.quote(reporter) + "$", 2));
        }
        sorter.setRowFilter(filters.isEmpty() ? null : RowFilter.andFilter(filters));
        int matches = table.getRowCount();
        resultCount.setText(matches == 0 ? "No matching records found"
                : matches + " issue" + (matches == 1 ? "" : "s"));
        if (matches > 0) {
            table.setRowSelectionInterval(0, 0);
            table.scrollRectToVisible(table.getCellRect(0, 0, true));
        } else {
            table.clearSelection();
            if (!creating) {
                clearEditor();
            }
        }
    }

    private JPanel createEditor() {
        JPanel editor = new JPanel(new GridBagLayout());
        editor.setBackground(UiTheme.CARD);
        editor.setBorder(BorderFactory.createEmptyBorder(12, 14, 12, 14));
        UiTheme.styleField(issueId);
        UiTheme.styleField(reporterId);
        UiTheme.styleField(reporterName);
        UiTheme.styleField(location);
        UiTheme.styleField(reportedDate);
        UiTheme.styleField(resolvedDate);
        styleTextArea(description);
        styleTextArea(resolutionNotes);
        issueId.setEditable(false);
        reporterId.setEditable(false);
        reporterName.setEditable(false);
        reportedDate.setEditable(false);
        description.setLineWrap(true);
        description.setWrapStyleWord(true);
        resolutionNotes.setLineWrap(true);
        resolutionNotes.setWrapStyleWord(true);

        GridBagConstraints constraints = new GridBagConstraints();
        constraints.gridx = 0;
        constraints.weightx = 1;
        constraints.fill = GridBagConstraints.HORIZONTAL;
        constraints.insets = new Insets(3, 0, 3, 0);
        addEditorField(editor, constraints, 0, "Issue ID", issueId);
        addEditorField(editor, constraints, 4, "Reported by", reporterName);
        addEditorField(editor, constraints, 6, "Category", category);
        addEditorField(editor, constraints, 8, "Description",
                new JScrollPane(description));
        addEditorField(editor, constraints, 10, "Related equipment", equipment);
        addEditorField(editor, constraints, 12, "Location", location);
        addEditorField(editor, constraints, 14, "Priority", priority);
        addEditorField(editor, constraints, 16, "Reported date (yyyy-MM-dd)",
                reportedDate);
        addEditorField(editor, constraints, 18, "Status", status);
        addEditorField(editor, constraints, 20, "Assigned officer", assignedTo);
        addEditorField(editor, constraints, 22, "Resolution notes",
                new JScrollPane(resolutionNotes));
        addEditorField(editor, constraints, 24, "Resolved date (yyyy-MM-dd)",
                resolvedDate);
        return editor;
    }

    private void styleTextArea(JTextArea textArea) {
        textArea.setFont(UiTheme.SEGOU_UI);
        textArea.setForeground(UiTheme.TEXT);
        textArea.setBackground(UiTheme.CARD);
        textArea.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(UiTheme.BORDER),
                BorderFactory.createEmptyBorder(8, 12, 8, 12)));
    }

    private void addEditorField(JPanel panel, GridBagConstraints constraints,
            int row, String labelText, java.awt.Component field) {
        constraints.gridy = row;
        constraints.weighty = 0;
        panel.add(UiTheme.createFieldLabel(labelText), constraints);
        constraints.gridy = row + 1;
        constraints.weighty = field instanceof JScrollPane ? 1 : 0;
        constraints.fill = field instanceof JScrollPane
                ? GridBagConstraints.BOTH : GridBagConstraints.HORIZONTAL;
        panel.add(field, constraints);
        constraints.fill = GridBagConstraints.HORIZONTAL;
    }

    private void populateEditorChoices() {
        equipment.removeAllItems();
        equipment.addItem(new ComboItem("", "-- No related equipment --"));
        for (ComboItem option : new DropdownService().getEquipmentOptions()) {
            equipment.addItem(option);
        }
        assignedTo.removeAllItems();
        assignedTo.addItem(new ComboItem("", "-- Unassigned --"));
        for (ComboItem option : new DropdownService()
                .getFacilitiesOfficerOptions()) {
            assignedTo.addItem(option);
        }
        delete.setEnabled(false);
        save.setEnabled(false);
        setResolutionEnabled();
    }

    private void prepareNewIssue() {
        if (!authorized) {
            return;
        }
        try {
            issueId.setText(IdGenerator.nextId("I"));
        } catch (IllegalStateException ex) {
            warn("A new issue ID could not be generated: " + ex.getMessage());
            return;
        }
        selectedIssueId = null;
        creating = true;
        table.clearSelection();
        reporterId.setText("");
        reporterName.setText("Facilities Officer");
        category.setSelectedItem("Other");
        description.setText("");
        equipment.setSelectedIndex(0);
        location.setText("Not specified");
        priority.setSelectedItem("Medium");
        reportedDate.setText(LocalDate.now().toString());
        status.setSelectedItem(FacilityIssue.OPEN);
        assignedTo.setSelectedIndex(0);
        resolutionNotes.setText("");
        resolvedDate.setText("");
        originalStatus = FacilityIssue.OPEN;
        save.setText("Create Issue");
        UiTheme.setActionButtonSize(save);
        save.setEnabled(true);
        delete.setEnabled(false);
        setResolutionEnabled();
    }

    private void loadSelectedIssue() {
        int viewRow = table.getSelectedRow();
        if (viewRow < 0) {
            return;
        }
        int modelRow = table.convertRowIndexToModel(viewRow);
        String id = String.valueOf(model.getValueAt(modelRow, 0));
        FacilityIssue issue = service.getIssues(session, null, null, null, null).stream()
                .filter(row -> row.getIssueId().equalsIgnoreCase(id))
                .findFirst().orElse(null);
        if (issue == null) {
            warn("The selected issue is no longer available.");
            reload();
            return;
        }
        selectedIssueId = issue.getIssueId();
        creating = false;
        issueId.setText(issue.getIssueId());
        reporterId.setText(issue.getReporterId());
        reporterName.setText(issue.getReportedBy());
        category.setSelectedItem(issue.getCategory());
        description.setText(issue.getDescription());
        selectComboItem(equipment, issue.getRelatedEquipmentId());
        location.setText(issue.getLocation());
        priority.setSelectedItem(issue.getPriority());
        reportedDate.setText(issue.getReportedDate() == null
                ? "" : issue.getReportedDate().toString());
        status.setSelectedItem(issue.getStatus());
        selectComboItem(assignedTo, issue.getAssignedTo());
        resolutionNotes.setText(issue.getResolutionNotes());
        resolvedDate.setText(issue.getResolvedDate() == null
                ? "" : issue.getResolvedDate().toString());
        originalStatus = issue.getStatus();
        save.setText("Update Issue");
        UiTheme.setActionButtonSize(save);
        save.setEnabled(true);
        delete.setEnabled(true);
        setResolutionEnabled();
    }

    private void selectComboItem(JComboBox<ComboItem> combo, String id) {
        for (int i = 0; i < combo.getItemCount(); i++) {
            ComboItem item = combo.getItemAt(i);
            if (item.getId() != null && item.getId().equalsIgnoreCase(id)) {
                combo.setSelectedIndex(i);
                return;
            }
        }
        combo.setSelectedIndex(0);
    }

    private void setResolutionEnabled() {
        boolean enabled = FacilityIssue.RESOLVED.equals(status.getSelectedItem());
        resolutionNotes.setEnabled(enabled);
        resolvedDate.setEnabled(enabled);
    }

    private void saveIssue() {
        if (!creating && selectedIssueId == null) {
            warn("Choose New Issue or select a record before saving.");
            return;
        }
        LocalDate reportDay = parseDate(reportedDate.getText(), "reported date",
                creating);
        if (creating && reportDay == null) {
            return;
        }
        LocalDate resolvedDay = parseDate(resolvedDate.getText(), "resolved date",
                FacilityIssue.RESOLVED.equals(status.getSelectedItem()));
        if (FacilityIssue.RESOLVED.equals(status.getSelectedItem())
                && resolvedDay == null) {
            return;
        }
        ComboItem equipmentItem = (ComboItem) equipment.getSelectedItem();
        ComboItem assignee = (ComboItem) assignedTo.getSelectedItem();
        String equipmentId = equipmentItem == null ? "" : equipmentItem.getId();
        String assignedId = assignee == null ? "" : assignee.getId();
        String issueStatus = String.valueOf(status.getSelectedItem());
        if (FacilityIssue.RESOLVED.equals(issueStatus)
                && !FacilityIssue.RESOLVED.equals(originalStatus)
                && JOptionPane.showConfirmDialog(this,
                        "Confirm that this issue has been resolved?",
                        "Confirm Resolution", JOptionPane.YES_NO_OPTION,
                        JOptionPane.WARNING_MESSAGE) != JOptionPane.YES_OPTION) {
            return;
        }
        FacilityIssue updated = new FacilityIssue(issueId.getText().trim(),
                reporterId.getText().trim(), reporterName.getText().trim(),
                String.valueOf(category.getSelectedItem()),
                description.getText().trim(), equipmentId, location.getText().trim(),
                String.valueOf(priority.getSelectedItem()), reportDay, issueStatus,
                assignedId, resolutionNotes.getText().trim(), resolvedDay);
        boolean saved;
        try {
            saved = creating
                    ? service.addIssue(session, updated.getIssueId(), updated.getReporterId(),
                            updated.getReportedBy(), updated.getCategory(),
                            updated.getDescription(), updated.getRelatedEquipmentId(),
                            updated.getLocation(), updated.getPriority(),
                            updated.getReportedDate(), updated.getStatus(),
                            updated.getAssignedTo(), updated.getResolutionNotes(),
                            updated.getResolvedDate())
                    : service.updateIssue(session, updated);
        } catch (IllegalStateException | IllegalArgumentException ex) {
            warn("The issue could not be saved: " + ex.getMessage());
            return;
        }
        if (!saved) {
            warn("Check the required fields and resolution details; no changes were saved.");
            return;
        }
        String savedId = updated.getIssueId();
        JOptionPane.showMessageDialog(this,
                creating ? "Issue created successfully."
                        : "Issue updated successfully.",
                "Facility Issues", JOptionPane.INFORMATION_MESSAGE);
        selectedIssueId = savedId;
        creating = false;
        reload();
    }

    private LocalDate parseDate(String value, String label, boolean required) {
        if (value == null || value.trim().isEmpty()) {
            if (required) {
                warn("Enter the " + label + " in yyyy-MM-dd format.");
            }
            return null;
        }
        try {
            return LocalDate.parse(value.trim());
        } catch (DateTimeParseException ex) {
            warn("Enter the " + label + " in yyyy-MM-dd format.");
            return null;
        }
    }

    private void deleteIssue() {
        if (selectedIssueId == null) {
            warn("Select an issue to delete.");
            return;
        }
        if (JOptionPane.showConfirmDialog(this,
                "Delete issue " + selectedIssueId + "? This cannot be undone.",
                "Confirm Delete", JOptionPane.YES_NO_OPTION,
                JOptionPane.WARNING_MESSAGE) != JOptionPane.YES_OPTION) {
            return;
        }
        if (!service.deleteIssue(session, selectedIssueId)) {
            warn("The issue could not be deleted.");
            return;
        }
        JOptionPane.showMessageDialog(this, "Issue deleted successfully.",
                "Facility Issues", JOptionPane.INFORMATION_MESSAGE);
        selectedIssueId = null;
        creating = false;
        clearEditor();
        reload();
    }

    private void clearEditor() {
        table.clearSelection();
        selectedIssueId = null;
        creating = false;
        issueId.setText("");
        reporterId.setText("");
        reporterName.setText("");
        category.setSelectedIndex(0);
        description.setText("");
        equipment.setSelectedIndex(0);
        location.setText("");
        priority.setSelectedItem("Medium");
        reportedDate.setText("");
        status.setSelectedItem(FacilityIssue.OPEN);
        assignedTo.setSelectedIndex(0);
        resolutionNotes.setText("");
        resolvedDate.setText("");
        originalStatus = FacilityIssue.OPEN;
        save.setText("Create Issue");
        save.setEnabled(false);
        delete.setEnabled(false);
        setResolutionEnabled();
    }

    private void selectIssueById(String id) {
        for (int row = 0; row < model.getRowCount(); row++) {
            if (id.equalsIgnoreCase(String.valueOf(model.getValueAt(row, 0)))) {
                int viewRow = table.convertRowIndexToView(row);
                if (viewRow >= 0) {
                    table.setRowSelectionInterval(viewRow, viewRow);
                    table.scrollRectToVisible(table.getCellRect(viewRow, 0, true));
                }
                return;
            }
        }
    }

    private void warn(String message) {
        JOptionPane.showMessageDialog(this, message, "Facility Issues",
                JOptionPane.WARNING_MESSAGE);
    }
}
