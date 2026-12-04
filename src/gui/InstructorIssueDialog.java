package gui;

import java.awt.BorderLayout;
import java.awt.Dimension;
import java.awt.GridLayout;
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
import javax.swing.event.DocumentEvent;
import javax.swing.event.DocumentListener;
import javax.swing.table.DefaultTableModel;
import javax.swing.table.TableRowSorter;
import model.FacilityIssue;
import model.SessionContext;
import service.DropdownService;
import service.FacilitiesService;

public final class InstructorIssueDialog extends JDialog {

    private final SessionContext session;
    private final FacilitiesService service = new FacilitiesService();
    private final JTextField search = new JTextField();
    private final JComboBox<String> category = new JComboBox<>(new String[]{
        "Equipment", "Safety", "Cleaning", "Electrical", "Plumbing",
        "Structural", "Other"});
    private final JTextArea description = new JTextArea(3, 24);
    private final JComboBox<ComboItem> equipment = new JComboBox<>();
    private final JTextField location = new JTextField();
    private final JComboBox<String> priority = new JComboBox<>(
            new String[]{"Low", "Medium", "High", "Critical"});
    private final DefaultTableModel tableModel = new DefaultTableModel(
            new Object[]{"Issue ID", "Category", "Description", "Equipment",
                "Location", "Priority", "Status", "Assigned Officer",
                "Resolution Notes", "Resolved Date"}, 0) {
        @Override
        public boolean isCellEditable(int row, int column) {
            return false;
        }
    };
    private final JTable table = new JTable(tableModel);
    private final TableRowSorter<DefaultTableModel> sorter =
            new TableRowSorter<>(tableModel);
    private final JButton save = UiTheme.createPrimaryButton("Create Issue");
    private final JButton withdraw = UiTheme.createDangerButton("Withdraw");
    private String selectedIssueId;

    public InstructorIssueDialog(JFrame owner, SessionContext session) {
        super(owner, "My Facility Issues", true);
        this.session = session;
        setDefaultCloseOperation(DISPOSE_ON_CLOSE);
        setSize(1100, 680);
        setMinimumSize(new Dimension(980, 600));
        setLocationRelativeTo(owner);
        build();
        reload();
    }

    private void build() {
        JPanel root = new JPanel(new BorderLayout(12, 12));
        root.setBorder(BorderFactory.createEmptyBorder(16, 16, 16, 16));
        root.setBackground(UiTheme.CONTENT);
        JPanel top = new JPanel(new BorderLayout(8, 8));
        top.setOpaque(false);
        top.add(UiTheme.createHeader("My Facility Issues",
                "Track issues you reported and update those still open"),
                BorderLayout.NORTH);
        UiTheme.styleField(search);
        top.add(search, BorderLayout.CENTER);
        root.add(top, BorderLayout.NORTH);

        UiTheme.styleTable(table);
        table.setRowSorter(sorter);
        table.setSelectionMode(javax.swing.ListSelectionModel.SINGLE_SELECTION);
        table.getSelectionModel().addListSelectionListener(event -> {
            if (!event.getValueIsAdjusting()) {
                selectIssue();
            }
        });
        JPanel editor = new JPanel(new BorderLayout(8, 8));
        editor.setBorder(BorderFactory.createTitledBorder("Issue details"));
        JPanel fields = new JPanel(new GridLayout(0, 2, 8, 8));
        fields.add(new JLabel("Category"));
        fields.add(category);
        fields.add(new JLabel("Description"));
        description.setLineWrap(true);
        description.setWrapStyleWord(true);
        fields.add(new JScrollPane(description));
        fields.add(new JLabel("Related equipment"));
        fields.add(equipment);
        fields.add(new JLabel("Location"));
        fields.add(location);
        fields.add(new JLabel("Priority"));
        fields.add(priority);
        editor.add(fields, BorderLayout.CENTER);
        JPanel actions = new JPanel();
        actions.add(save);
        actions.add(withdraw);
        JButton clear = UiTheme.createSecondaryButton("Clear");
        JButton close = UiTheme.createSecondaryButton("Close");
        actions.add(clear);
        actions.add(close);
        editor.add(actions, BorderLayout.SOUTH);

        javax.swing.JSplitPane split = new javax.swing.JSplitPane(
                javax.swing.JSplitPane.VERTICAL_SPLIT,
                new JScrollPane(table), editor);
        split.setResizeWeight(0.55);
        root.add(split, BorderLayout.CENTER);
        setContentPane(root);

        search.getDocument().addDocumentListener(new DocumentListener() {
            @Override
            public void insertUpdate(DocumentEvent event) {
                filter();
            }

            @Override
            public void removeUpdate(DocumentEvent event) {
                filter();
            }

            @Override
            public void changedUpdate(DocumentEvent event) {
                filter();
            }
        });
        save.addActionListener(event -> saveIssue());
        withdraw.addActionListener(event -> withdrawIssue());
        clear.addActionListener(event -> clearEditor());
        close.addActionListener(event -> dispose());
        loadEquipmentOptions();
        clearEditor();
    }

    private void loadEquipmentOptions() {
        equipment.removeAllItems();
        equipment.addItem(new ComboItem("", "No related equipment"));
        for (ComboItem item : new DropdownService().getEquipmentOptions()) {
            equipment.addItem(item);
        }
    }

    private void reload() {
        tableModel.setRowCount(0);
        List<FacilityIssue> issues;
        try {
            issues = service.getInstructorIssues(session, search.getText());
        } catch (IllegalArgumentException | IllegalStateException ex) {
            showError(ex.getMessage());
            return;
        }
        for (FacilityIssue issue : issues) {
            tableModel.addRow(new Object[]{issue.getIssueId(), issue.getCategory(),
                issue.getDescription(), equipmentName(issue.getRelatedEquipmentId()),
                issue.getLocation(), issue.getPriority(), issue.getStatus(),
                officerName(issue.getAssignedTo()), issue.getResolutionNotes(),
                issue.getResolvedDate()});
        }
        if (tableModel.getRowCount() == 0) {
            clearEditor();
        }
    }

    private String equipmentName(String id) {
        if (id == null || id.trim().isEmpty()) {
            return "";
        }
        for (int i = 0; i < equipment.getItemCount(); i++) {
            ComboItem item = equipment.getItemAt(i);
            if (id.equalsIgnoreCase(item.getId())) {
                return item.toString();
            }
        }
        return "Unavailable";
    }

    private String officerName(String id) {
        if (id == null || id.trim().isEmpty()) {
            return "Unassigned";
        }
        return new DropdownService().getFacilitiesOfficerOptions().stream()
                .filter(item -> id.equalsIgnoreCase(item.getId()))
                .map(ComboItem::toString).findFirst().orElse("Unavailable");
    }

    private void filter() {
        String query = search.getText().trim();
        sorter.setRowFilter(query.isEmpty() ? null
                : RowFilter.regexFilter("(?i)" + java.util.regex.Pattern
                        .quote(query)));
        if (table.getRowCount() > 0) {
            table.setRowSelectionInterval(0, 0);
        } else {
            clearEditor();
        }
    }

    private void selectIssue() {
        int selected = table.getSelectedRow();
        if (selected < 0) {
            return;
        }
        int row = table.convertRowIndexToModel(selected);
        selectedIssueId = String.valueOf(tableModel.getValueAt(row, 0));
        FacilityIssue issue = service.getInstructorIssues(session, "")
                .stream().filter(item -> item.getIssueId().equals(selectedIssueId))
                .findFirst().orElse(null);
        if (issue == null) {
            clearEditor();
            return;
        }
        category.setSelectedItem(issue.getCategory());
        description.setText(issue.getDescription());
        selectEquipment(issue.getRelatedEquipmentId());
        location.setText(issue.getLocation());
        priority.setSelectedItem(issue.getPriority());
        boolean editable = FacilityIssue.OPEN.equals(issue.getStatus())
                && (issue.getAssignedTo() == null
                || issue.getAssignedTo().trim().isEmpty());
        setFieldsEditable(editable);
        save.setText(editable ? "Update Issue" : "Read Only");
        save.setEnabled(editable);
        withdraw.setEnabled(editable);
    }

    private void selectEquipment(String id) {
        for (int i = 0; i < equipment.getItemCount(); i++) {
            if (id != null && id.equalsIgnoreCase(
                    equipment.getItemAt(i).getId())) {
                equipment.setSelectedIndex(i);
                return;
            }
        }
        equipment.setSelectedIndex(0);
    }

    private void saveIssue() {
        boolean saved;
        try {
            String equipmentId = ((ComboItem) equipment.getSelectedItem()).getId();
            if (selectedIssueId == null) {
                saved = service.createInstructorIssue(session,
                        (String) category.getSelectedItem(), description.getText(),
                        equipmentId, location.getText(),
                        (String) priority.getSelectedItem());
            } else {
                saved = service.updateInstructorIssue(session, selectedIssueId,
                        (String) category.getSelectedItem(), description.getText(),
                        equipmentId, location.getText(),
                        (String) priority.getSelectedItem());
            }
        } catch (IllegalArgumentException | IllegalStateException ex) {
            showError(ex.getMessage());
            return;
        }
        if (!saved) {
            showError("Could not save the issue. Check the required fields.");
            return;
        }
        JOptionPane.showMessageDialog(this, "Issue saved.",
                "Facility Issue", JOptionPane.INFORMATION_MESSAGE);
        reload();
    }

    private void withdrawIssue() {
        if (selectedIssueId == null
                || JOptionPane.showConfirmDialog(this,
                        "Withdraw this open issue?", "Confirm Withdrawal",
                        JOptionPane.YES_NO_OPTION, JOptionPane.WARNING_MESSAGE)
                        != JOptionPane.YES_OPTION) {
            return;
        }
        try {
            if (!service.withdrawInstructorIssue(session, selectedIssueId)) {
                showError("This issue can no longer be withdrawn.");
                return;
            }
        } catch (IllegalArgumentException | IllegalStateException ex) {
            showError(ex.getMessage());
            return;
        }
        reload();
        clearEditor();
    }

    private void clearEditor() {
        selectedIssueId = null;
        table.clearSelection();
        category.setSelectedIndex(0);
        description.setText("");
        equipment.setSelectedIndex(0);
        location.setText("");
        priority.setSelectedItem("Medium");
        setFieldsEditable(true);
        save.setText("Create Issue");
        save.setEnabled(true);
        withdraw.setEnabled(false);
    }

    private void setFieldsEditable(boolean editable) {
        category.setEnabled(editable);
        description.setEditable(editable);
        equipment.setEnabled(editable);
        location.setEditable(editable);
        priority.setEnabled(editable);
    }

    private void showError(String message) {
        JOptionPane.showMessageDialog(this, message, "Facility Issue",
                JOptionPane.ERROR_MESSAGE);
    }
}
