package gui;

import filehandling.FileManager;
import java.awt.BorderLayout;
import java.awt.Dimension;
import java.awt.GridBagConstraints;
import java.awt.GridBagLayout;
import java.awt.Insets;
import java.util.ArrayList;
import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTable;
import javax.swing.JTextField;
import javax.swing.RowFilter;
import javax.swing.JPasswordField;
import javax.swing.event.ListSelectionEvent;
import javax.swing.table.DefaultTableModel;
import javax.swing.table.TableRowSorter;
import model.User;
import model.SessionContext;
import service.IdGenerator;
import service.ManagerService;

public class AdminManagementForm extends javax.swing.JFrame {

    private final SessionContext session;
    private JTextField txtAdminId;
    private JTextField txtName;
    private JTextField txtUsername;
    private JPasswordField txtPassword;
    private JTable adminTable;
    private DefaultTableModel tableModel;
    private TableRowSorter<DefaultTableModel> sorter;
    private JTextField txtSearch;
    private JLabel lblSearchResults;
    private JButton btnAdd;
    private JButton btnUpdate;
    private JButton btnDelete;
    private FormMode formMode = FormMode.ADD;
    private String proposedAdminId = "";

    public AdminManagementForm() {
        this(null);
    }

    public AdminManagementForm(SessionContext session) {
        this.session = session;
        UiTheme.applyDefaults();
        initComponents();
        setTitle("SDAMS - Administrator Management");
        setSize(1180, 720);
        setMinimumSize(new Dimension(1000, 620));
        setLocationRelativeTo(null);
        loadAdministrators();
    }

    private void initComponents() {
        setDefaultCloseOperation(javax.swing.WindowConstants.DISPOSE_ON_CLOSE);

        JPanel root = new JPanel(new BorderLayout());
        root.setBackground(UiTheme.CONTENT);
        root.add(UiTheme.createHeader("Administrator Management",
                "Add, search, update and remove administrator accounts"),
                BorderLayout.NORTH);

        JPanel body = new JPanel(new BorderLayout(18, 0));
        body.setOpaque(false);
        body.setBorder(BorderFactory.createEmptyBorder(24, 24, 24, 24));

        tableModel = new DefaultTableModel(
                new Object[]{"Admin ID", "Name", "Username"}, 0) {
            @Override
            public boolean isCellEditable(int row, int column) {
                return false;
            }
        };
        adminTable = new JTable(tableModel);
        UiTheme.styleTable(adminTable);
        sorter = new TableRowSorter<>(tableModel);
        adminTable.setRowSorter(sorter);
        JScrollPane tableScroll = new JScrollPane(adminTable);
        tableScroll.setBorder(BorderFactory.createLineBorder(UiTheme.BORDER));
        tableScroll.setPreferredSize(new Dimension(590, 0));
        JPanel searchRow = new JPanel(new BorderLayout(8, 8));
        searchRow.setOpaque(false);
        txtSearch = new JTextField();
        UiTheme.styleField(txtSearch);
        lblSearchResults = new JLabel();
        lblSearchResults.setForeground(UiTheme.MUTED);
        searchRow.add(UiTheme.createFieldLabel("Search administrators"),
                BorderLayout.WEST);
        searchRow.add(txtSearch, BorderLayout.CENTER);
        searchRow.add(lblSearchResults, BorderLayout.SOUTH);
        JPanel tablePanel = new JPanel(new BorderLayout(0, 10));
        tablePanel.setOpaque(false);
        tablePanel.setPreferredSize(new Dimension(590, 0));
        tablePanel.add(searchRow, BorderLayout.NORTH);
        tablePanel.add(tableScroll, BorderLayout.CENTER);

        JPanel form = new JPanel(new GridBagLayout());
        form.setBackground(UiTheme.CARD);
        form.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(UiTheme.BORDER),
                BorderFactory.createEmptyBorder(20, 20, 20, 20)));

        GridBagConstraints c = new GridBagConstraints();
        c.insets = new Insets(6, 6, 6, 6);
        c.fill = GridBagConstraints.HORIZONTAL;
        c.gridx = 0;
        c.weightx = 1;

        txtAdminId = new JTextField();
        txtAdminId.setEditable(false);
        txtName = new JTextField();
        txtUsername = new JTextField();
        txtPassword = new JPasswordField();

        addField(form, c, 0, "Administrator ID", txtAdminId);
        addField(form, c, 2, "Name", txtName);
        addField(form, c, 4, "Username", txtUsername);
        addField(form, c, 6, "New Password (blank keeps current)", txtPassword);
        txtPassword.setToolTipText("Required when adding; leave blank when updating to keep the current password.");

        JPanel actions = new JPanel(new java.awt.GridLayout(2, 2, 8, 8));
        actions.setOpaque(false);
        btnAdd = UiTheme.createPrimaryButton("Add");
        btnUpdate = UiTheme.createUpdateButton("Update");
        btnDelete = UiTheme.createDangerButton("Delete");
        JButton btnClear = UiTheme.createSecondaryButton("Clear");
        JButton btnViewAll = UiTheme.createSecondaryButton("View All");
        JButton btnBack = UiTheme.createSecondaryButton("Back");

        actions.add(btnAdd);
        actions.add(btnUpdate);
        actions.add(btnDelete);
        actions.add(btnClear);

        c.gridy = 8;
        c.gridwidth = 2;
        form.add(actions, c);
        JPanel navigationActions = new JPanel(new java.awt.GridLayout(1, 2, 8, 8));
        navigationActions.setOpaque(false);
        navigationActions.add(btnViewAll);
        navigationActions.add(btnBack);
        c.gridy = 9;
        form.add(navigationActions, c);

        body.add(tablePanel, BorderLayout.WEST);
        body.add(form, BorderLayout.CENTER);
        root.add(body, BorderLayout.CENTER);
        setContentPane(root);

        btnAdd.addActionListener(evt -> addAdministrator());
        btnUpdate.addActionListener(evt -> updateAdministrator());
        btnDelete.addActionListener(evt -> deleteAdministrator());
        btnClear.addActionListener(evt -> clearFields());
        btnViewAll.addActionListener(evt -> {
            txtSearch.setText("");
            loadAdministrators();
        });
        btnBack.addActionListener(evt -> backToManager());

        adminTable.getSelectionModel().addListSelectionListener(
                (ListSelectionEvent event) -> {
                    if (!event.getValueIsAdjusting()
                            && adminTable.getSelectedRow() >= 0) {
                        int row = adminTable.convertRowIndexToModel(
                                adminTable.getSelectedRow());
                        formMode = FormMode.EDIT;
                        updateModeActions();
                        txtAdminId.setText(String.valueOf(tableModel.getValueAt(row, 0)));
                        txtName.setText(String.valueOf(tableModel.getValueAt(row, 1)));
                        txtUsername.setText(String.valueOf(tableModel.getValueAt(row, 2)));
                        txtPassword.setText("");
                    }
                });
        txtSearch.getDocument().addDocumentListener(
                new javax.swing.event.DocumentListener() {
                    public void insertUpdate(javax.swing.event.DocumentEvent event) {
                        filterAdministrators();
                    }
                    public void removeUpdate(javax.swing.event.DocumentEvent event) {
                        filterAdministrators();
                    }
                    public void changedUpdate(javax.swing.event.DocumentEvent event) {
                        filterAdministrators();
                    }
                });
        beginAddCycle(false);
    }

    private void addField(JPanel panel, GridBagConstraints c, int row,
            String labelText, JTextField field) {
        c.gridy = row;
        c.gridx = 0;
        c.gridwidth = 2;
        JLabel label = new JLabel(labelText);
        label.setForeground(UiTheme.TEXT);
        label.setFont(UiTheme.SEGOU_UI_BOLD);
        panel.add(label, c);
        c.gridy = row + 1;
        field.setPreferredSize(new Dimension(260, 38));
        panel.add(field, c);
    }

    private void addAdministrator() {
        if (!validateRequiredFields(true)) {
            return;
        }
        boolean added;
        try {
            added = new ManagerService().addAdministrator(session,
                    txtAdminId.getText().trim(),
                    txtName.getText().trim(),
                    txtUsername.getText().trim(),
                    new String(txtPassword.getPassword()));
        } catch (IllegalStateException | IllegalArgumentException ex) {
            JOptionPane.showMessageDialog(this,
                    "Administrator could not be added: " + ex.getMessage(),
                    "Administrator Not Added", JOptionPane.ERROR_MESSAGE);
            return;
        }
        if (added) {
            JOptionPane.showMessageDialog(this,
                    "Administrator added successfully.");
            loadAdministrators();
            beginAddCycle(true);
        } else {
            JOptionPane.showMessageDialog(this,
                    "ID or username already exists, or fields are invalid.",
                    "Administrator Not Added", JOptionPane.ERROR_MESSAGE);
        }
    }

    private void updateAdministrator() {
        if (formMode != FormMode.EDIT) {
            showAdministratorSelectionRequired();
            return;
        }
        if (!validateRequiredFields(false)) {
            return;
        }
        String administratorId = txtAdminId.getText().trim();
        boolean updated = new ManagerService().updateAdministrator(session,
                administratorId,
                txtName.getText().trim(),
                txtUsername.getText().trim(),
                new String(txtPassword.getPassword()));
        if (updated) {
            JOptionPane.showMessageDialog(this,
                    "Administrator updated successfully.");
            loadAdministrators();
            selectTableRow(administratorId);
        } else {
            JOptionPane.showMessageDialog(this,
                    "Administrator not found or username is already in use.",
                    "Update Failed", JOptionPane.ERROR_MESSAGE);
        }
    }

    private void deleteAdministrator() {
        String id = txtAdminId.getText().trim();
        if (formMode != FormMode.EDIT || id.isEmpty()) {
            showAdministratorSelectionRequired();
            return;
        }
        int result = JOptionPane.showConfirmDialog(this,
                "Delete administrator " + id + "? This cannot be undone.",
                "Confirm Delete", JOptionPane.YES_NO_OPTION,
                JOptionPane.WARNING_MESSAGE);
        if (result == JOptionPane.YES_OPTION) {
            if (new ManagerService().deleteAdministrator(session, id)) {
                JOptionPane.showMessageDialog(this,
                        "Administrator deleted successfully.");
                loadAdministrators();
                beginAddCycle(true);
            } else {
                JOptionPane.showMessageDialog(this,
                        "Administrator was not deleted. It may no longer exist, or the file could not be updated.",
                        "Delete Failed", JOptionPane.ERROR_MESSAGE);
            }
        }
    }

    private boolean validateRequiredFields(boolean passwordRequired) {
        if (txtAdminId.getText().trim().isEmpty()
                || txtName.getText().trim().isEmpty()
                || txtUsername.getText().trim().isEmpty()
                || (passwordRequired && txtPassword.getPassword().length == 0)) {
            JOptionPane.showMessageDialog(this,
                    passwordRequired ? "All fields are required."
                            : "Administrator ID, name and username are required.",
                    "Validation", JOptionPane.WARNING_MESSAGE);
            return false;
        }
        return true;
    }

    private void selectTableRow(String id) {
        for (int row = 0; row < tableModel.getRowCount(); row++) {
            if (id.equals(String.valueOf(tableModel.getValueAt(row, 0)))) {
                int viewRow = adminTable.convertRowIndexToView(row);
                if (viewRow >= 0) {
                    adminTable.setRowSelectionInterval(viewRow, viewRow);
                    adminTable.scrollRectToVisible(
                            adminTable.getCellRect(viewRow, 0, true));
                }
                return;
            }
        }
    }

    private void clearFields() {
        boolean wasEditing = formMode == FormMode.EDIT;
        formMode = FormMode.ADD;
        updateModeActions();
        txtSearch.setText("");
        adminTable.clearSelection();
        clearEditableFields();
        if (wasEditing) {
            generateProposedId();
        }
        txtAdminId.setText(proposedAdminId);
        txtName.requestFocus();
    }

    private void loadAdministrators() {
        tableModel.setRowCount(0);
        ArrayList<User> users = new FileManager().readUsers();
        for (User user : users) {
            if (user.getRole() != null
                    && "Administrator".equalsIgnoreCase(user.getRole().trim())) {
                tableModel.addRow(new Object[]{
                    user.getUserId(), user.getName(), user.getUsername()
                });
            }
        }
        filterAdministrators();
    }

    private void filterAdministrators() {
        String query = txtSearch.getText().trim();
        if (query.isEmpty()) {
            sorter.setRowFilter(null);
            adminTable.clearSelection();
            formMode = FormMode.ADD;
            updateModeActions();
            clearEditableFields();
            txtAdminId.setText(proposedAdminId);
            lblSearchResults.setText(tableModel.getRowCount()
                    + " administrator"
                    + (tableModel.getRowCount() == 1 ? "" : "s"));
            return;
        }

        sorter.setRowFilter(RowFilter.regexFilter(
                "(?i)" + java.util.regex.Pattern.quote(query)));
        int matches = adminTable.getRowCount();
        lblSearchResults.setText(matches == 0
                ? "No matching records found"
                : matches + " match" + (matches == 1 ? "" : "es"));
        if (matches > 0) {
            adminTable.setRowSelectionInterval(0, 0);
            adminTable.scrollRectToVisible(adminTable.getCellRect(0, 0, true));
        } else {
            adminTable.clearSelection();
            formMode = FormMode.ADD;
            updateModeActions();
            clearEditableFields();
            txtAdminId.setText(proposedAdminId);
        }
    }

    private void beginAddCycle(boolean generateId) {
        formMode = FormMode.ADD;
        updateModeActions();
        txtSearch.setText("");
        adminTable.clearSelection();
        clearEditableFields();
        if (generateId || proposedAdminId.isEmpty()) {
            generateProposedId();
        }
        txtAdminId.setText(proposedAdminId);
    }

    private void generateProposedId() {
        try {
            proposedAdminId = IdGenerator.nextId("ADM");
        } catch (IllegalStateException ex) {
            proposedAdminId = "";
            txtAdminId.setText("");
            JOptionPane.showMessageDialog(this,
                    "An administrator ID could not be generated: "
                            + ex.getMessage(),
                    "ID Generation Failed", JOptionPane.ERROR_MESSAGE);
        }
    }

    private void clearEditableFields() {
        txtName.setText("");
        txtUsername.setText("");
        txtPassword.setText("");
    }

    private void updateModeActions() {
        if (btnAdd != null) {
            btnAdd.setEnabled(formMode == FormMode.ADD);
            btnUpdate.setEnabled(formMode == FormMode.EDIT);
            btnDelete.setEnabled(formMode == FormMode.EDIT);
        }
    }

    private void showAdministratorSelectionRequired() {
        JOptionPane.showMessageDialog(this,
                "Select an administrator record first.",
                "Selection Required", JOptionPane.WARNING_MESSAGE);
    }

    private void backToManager() {
        new ManagerMenuForm().setVisible(true);
        dispose();
    }
}
