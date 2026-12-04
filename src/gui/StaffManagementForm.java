package gui;

import java.awt.BorderLayout;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.GridLayout;
import java.util.List;
import java.util.Locale;
import javax.swing.BorderFactory;
import javax.swing.JComboBox;
import javax.swing.JFrame;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JPasswordField;
import javax.swing.JScrollPane;
import javax.swing.JTable;
import javax.swing.JTextField;
import javax.swing.RowFilter;
import javax.swing.event.DocumentEvent;
import javax.swing.event.DocumentListener;
import javax.swing.event.ListSelectionEvent;
import javax.swing.table.DefaultTableModel;
import javax.swing.table.TableRowSorter;
import model.User;
import model.SessionContext;
import service.DropdownService;
import service.IdGenerator;
import service.StaffManagementService;

public final class StaffManagementForm extends JFrame {

    private final StaffManagementService service = new StaffManagementService();
    private final SessionContext session;
    private final DefaultTableModel model = new DefaultTableModel(new Object[]{
        "Staff ID", "Name", "Username", "Role", "Specialisation"
    }, 0) {
        @Override
        public boolean isCellEditable(int row, int column) {
            return false;
        }
    };
    private final JTable table = new JTable(model);
    private final TableRowSorter<DefaultTableModel> sorter =
            new TableRowSorter<>(model);
    private final JTextField search = new JTextField(22);
    private final JComboBox<String> roleFilter = new JComboBox<>(
            new String[]{"All roles", "Instructor", "Facilities Officer"});
    private final JTextField id = new JTextField();
    private final JTextField name = new JTextField();
    private final JTextField username = new JTextField();
    private final JPasswordField password = new JPasswordField();
    private final JComboBox<String> role = new JComboBox<>(
            new String[]{"Instructor", "Facilities Officer"});
    private final JTextField specialisation = new JTextField();
    private final javax.swing.JButton save =
            UiTheme.createButton("Save", UiTheme.PRIMARY);
    private final javax.swing.JButton update =
            UiTheme.createButton("Update", UiTheme.WARNING);
    private final javax.swing.JButton delete =
            UiTheme.createButton("Delete", UiTheme.DANGER);
    private boolean addMode = true;
    private boolean loading;

    public StaffManagementForm() {
        this(null);
    }

    public StaffManagementForm(SessionContext session) {
        this.session = session;
        UiTheme.applyDefaults();
        setTitle("SDAMS - Staff Management");
        setDefaultCloseOperation(JFrame.DISPOSE_ON_CLOSE);
        setMinimumSize(new Dimension(1000, 620));
        setSize(1180, 700);
        setLocationRelativeTo(null);
        buildForm();
        styleFields();
        attachEvents();
        refreshTable();
        beginAdd();
    }

    private void buildForm() {
        JPanel root = new JPanel(new BorderLayout(10, 10));
        root.setBorder(BorderFactory.createEmptyBorder(16, 16, 16, 16));
        root.setBackground(UiTheme.CONTENT);

        JPanel header = new JPanel(new BorderLayout(8, 8));
        header.setOpaque(false);
        header.add(UiTheme.createHeader("Staff Management",
                "Manage Instructor and Facilities Officer accounts"),
                BorderLayout.NORTH);
        JPanel filters = new JPanel(new FlowLayout(FlowLayout.LEFT, 8, 4));
        filters.setOpaque(false);
        filters.add(new JLabel("Search"));
        filters.add(search);
        filters.add(new JLabel("Role"));
        filters.add(roleFilter);
        header.add(filters, BorderLayout.CENTER);

        table.setRowSorter(sorter);
        table.setSelectionMode(javax.swing.ListSelectionModel.SINGLE_SELECTION);
        UiTheme.styleTable(table);
        JScrollPane tableScroll = new JScrollPane(table);

        JPanel editor = createEditor();
        editor.setPreferredSize(new Dimension(350, 260));
        root.add(header, BorderLayout.NORTH);
        root.add(tableScroll, BorderLayout.CENTER);
        root.add(editor, BorderLayout.EAST);
        root.add(createActions(), BorderLayout.SOUTH);
        setContentPane(root);
    }

    private JPanel createEditor() {
        JPanel editor = new JPanel(new BorderLayout(8, 8));
        editor.setBackground(UiTheme.CARD);
        editor.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(UiTheme.BORDER),
                BorderFactory.createEmptyBorder(12, 12, 12, 12)));
        JPanel fields = new JPanel(new GridLayout(0, 2, 8, 8));
        fields.setOpaque(false);
        addField(fields, "Staff ID", id);
        addField(fields, "Full name", name);
        addField(fields, "Username", username);
        addField(fields, "Password", password);
        addField(fields, "Role", role);
        addField(fields, "Specialisation", specialisation);
        editor.add(fields, BorderLayout.NORTH);
        editor.add(new JLabel("On update, leave Password blank to keep it."),
                BorderLayout.SOUTH);
        return editor;
    }

    private JPanel createActions() {
        JPanel actions = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 4));
        actions.setOpaque(false);
        javax.swing.JButton addNew =
                UiTheme.createButton("Add New", UiTheme.PRIMARY);
        javax.swing.JButton clear =
                UiTheme.createButton("Clear", UiTheme.MUTED);
        javax.swing.JButton back =
                UiTheme.createButton("Back", UiTheme.MUTED);
        actions.add(addNew);
        actions.add(save);
        actions.add(update);
        actions.add(delete);
        actions.add(clear);
        actions.add(back);
        addNew.addActionListener(event -> beginAdd());
        save.addActionListener(event -> saveRecord());
        update.addActionListener(event -> updateRecord());
        delete.addActionListener(event -> deleteRecord());
        clear.addActionListener(event -> clearEditor());
        back.addActionListener(event -> dispose());
        return actions;
    }

    private void styleFields() {
        UiTheme.styleField(search);
        UiTheme.styleField(id);
        UiTheme.styleField(name);
        UiTheme.styleField(username);
        UiTheme.styleField(password);
        UiTheme.styleField(specialisation);
        id.setEditable(false);
    }

    private void attachEvents() {
        table.getSelectionModel().addListSelectionListener(this::selectionChanged);
        search.getDocument().addDocumentListener(new DocumentListener() {
            @Override
            public void insertUpdate(DocumentEvent event) {
                applyFilter();
            }

            @Override
            public void removeUpdate(DocumentEvent event) {
                applyFilter();
            }

            @Override
            public void changedUpdate(DocumentEvent event) {
                applyFilter();
            }
        });
        roleFilter.addActionListener(event -> applyFilter());
        role.addActionListener(event -> {
            if (addMode && !loading) {
                generateId();
                updateSpecialisationState();
            }
        });
    }

    private void refreshTable() {
        loading = true;
        model.setRowCount(0);
        DropdownService lookups = new DropdownService();
        for (User staff : service.getStaff(session)) {
            String staffRole = normalizeRole(staff.getRole());
            String profile = "Instructor".equals(staffRole)
                    ? lookups.getInstructorSpecialisation(staff.getUserId()) : "";
            model.addRow(new Object[]{staff.getUserId(), staff.getName(),
                staff.getUsername(), staffRole, profile});
        }
        loading = false;
        applyFilter();
    }

    private void applyFilter() {
        if (loading) {
            return;
        }
        String query = search.getText().trim();
        String selectedRole = (String) roleFilter.getSelectedItem();
        java.util.List<RowFilter<Object, Object>> filters =
                new java.util.ArrayList<>();
        if (!query.isEmpty()) {
            filters.add(RowFilter.regexFilter("(?i)"
                    + java.util.regex.Pattern.quote(query)));
        }
        if (selectedRole != null && !"All roles".equals(selectedRole)) {
            filters.add(RowFilter.regexFilter("^"
                    + java.util.regex.Pattern.quote(selectedRole) + "$", 3));
        }
        sorter.setRowFilter(filters.isEmpty()
                ? null : RowFilter.andFilter(filters));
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
        String staffId = String.valueOf(model.getValueAt(row, 0));
        User staff = service.getStaff(session).stream()
                .filter(item -> item.getUserId().equalsIgnoreCase(staffId))
                .findFirst().orElse(null);
        if (staff == null) {
            return;
        }
        loading = true;
        addMode = false;
        id.setText(staff.getUserId());
        name.setText(staff.getName());
        username.setText(staff.getUsername());
        password.setText("");
        role.setSelectedItem(normalizeRole(staff.getRole()));
        specialisation.setText("Instructor".equals(normalizeRole(staff.getRole()))
                ? new DropdownService().getInstructorSpecialisation(staff.getUserId())
                : "");
        role.setEnabled(false);
        loading = false;
        updateSpecialisationState();
        setButtons();
    }

    private void beginAdd() {
        addMode = true;
        role.setEnabled(true);
        generateId();
        name.setText("");
        username.setText("");
        password.setText("");
        specialisation.setText("");
        updateSpecialisationState();
        setButtons();
        table.clearSelection();
    }

    private void generateId() {
        try {
            String prefix = "Instructor".equals(role.getSelectedItem())
                    ? "INS" : "FAC";
            id.setText(IdGenerator.nextId(prefix));
        } catch (IllegalStateException ex) {
            id.setText("");
            showError("Could not generate the staff ID.", ex);
        }
    }

    private void saveRecord() {
        try {
            service.add(session, (String) role.getSelectedItem(), name.getText(),
                    username.getText(), new String(password.getPassword()),
                    specialisation.getText());
            JOptionPane.showMessageDialog(this, "Staff record saved successfully.",
                    "Staff Management", JOptionPane.INFORMATION_MESSAGE);
            refreshTable();
            beginAdd();
        } catch (IllegalArgumentException | IllegalStateException ex) {
            showError("Staff record could not be saved.", ex);
        }
    }

    private void updateRecord() {
        if (addMode) {
            return;
        }
        try {
            boolean saved = service.update(session, id.getText(), name.getText(),
                    username.getText(), new String(password.getPassword()),
                    specialisation.getText());
            if (!saved) {
                JOptionPane.showMessageDialog(this,
                        "The selected staff record no longer exists.",
                        "Staff Management", JOptionPane.ERROR_MESSAGE);
                return;
            }
            JOptionPane.showMessageDialog(this,
                    "Staff record updated successfully.",
                    "Staff Management", JOptionPane.INFORMATION_MESSAGE);
            refreshTable();
            selectId(id.getText());
        } catch (IllegalArgumentException | IllegalStateException ex) {
            showError("Staff record could not be updated.", ex);
        }
    }

    private void deleteRecord() {
        if (addMode) {
            return;
        }
        String staffId = id.getText();
        String reason = service.deletionRestriction(session, staffId);
        if (reason != null) {
            JOptionPane.showMessageDialog(this, reason,
                    "Deletion Restricted", JOptionPane.WARNING_MESSAGE);
            return;
        }
        if (JOptionPane.showConfirmDialog(this,
                "Delete this staff account? This cannot be undone.",
                "Confirm Deletion", JOptionPane.YES_NO_OPTION,
                JOptionPane.WARNING_MESSAGE) != JOptionPane.YES_OPTION) {
            return;
        }
        try {
            if (service.delete(session, staffId)) {
                JOptionPane.showMessageDialog(this,
                        "Staff record deleted successfully.",
                        "Staff Management", JOptionPane.INFORMATION_MESSAGE);
                refreshTable();
                beginAdd();
            }
        } catch (IllegalStateException ex) {
            showError("Staff record could not be deleted.", ex);
        }
    }

    private void clearEditor() {
        if (addMode) {
            name.setText("");
            username.setText("");
            password.setText("");
            specialisation.setText("");
            return;
        }
        int selected = table.getSelectedRow();
        if (selected >= 0) {
            selectionChanged(new ListSelectionEvent(table, selected, selected,
                    false));
        }
    }

    private void selectId(String staffId) {
        for (int row = 0; row < model.getRowCount(); row++) {
            if (staffId.equalsIgnoreCase(String.valueOf(model.getValueAt(row, 0)))) {
                int viewRow = table.convertRowIndexToView(row);
                if (viewRow >= 0) {
                    table.setRowSelectionInterval(viewRow, viewRow);
                }
                return;
            }
        }
    }

    private void updateSpecialisationState() {
        boolean instructor = "Instructor".equals(role.getSelectedItem());
        specialisation.setEnabled(instructor);
        if (!instructor) {
            specialisation.setText("");
        }
    }

    private void setButtons() {
        save.setEnabled(addMode);
        update.setEnabled(!addMode);
        delete.setEnabled(!addMode);
    }

    private void showError(String title, Exception ex) {
        JOptionPane.showMessageDialog(this,
                title + " " + ex.getMessage(), "Staff Management",
                JOptionPane.ERROR_MESSAGE);
    }

    private void addField(JPanel panel, String label, java.awt.Component field) {
        panel.add(new JLabel(label));
        panel.add(field);
    }

    private String normalizeRole(String value) {
        return "FacilitiesOfficer".equalsIgnoreCase(value)
                ? "Facilities Officer" : value;
    }
}
