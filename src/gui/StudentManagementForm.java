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
import service.StudentService;

public class StudentManagementForm extends javax.swing.JFrame {

    private final SessionContext session;
    private JTextField txtStudentId;
    private JTextField txtName;
    private JTextField txtUsername;
    private JPasswordField txtPassword;
    private JTable studentTable;
    private DefaultTableModel tableModel;
    private TableRowSorter<DefaultTableModel> sorter;
    private JTextField txtSearch;
    private JLabel lblSearchResults;
    private JButton btnAdd;
    private JButton btnUpdate;
    private JButton btnDelete;
    private FormMode formMode = FormMode.ADD;
    private String proposedStudentId = "";

    public StudentManagementForm() {
        this(null);
    }

    public StudentManagementForm(SessionContext session) {
        this.session = session;
        UiTheme.applyDefaults();
        initComponents();
        setTitle("SDAMS - Student Management");
        setSize(1180, 720);
        setMinimumSize(new Dimension(1000, 620));
        setLocationRelativeTo(null);
        loadStudents();
    }

    private void initComponents() {
        setDefaultCloseOperation(javax.swing.WindowConstants.DISPOSE_ON_CLOSE);

        JPanel root = new JPanel(new BorderLayout());
        root.setBackground(UiTheme.CONTENT);
        root.add(UiTheme.createHeader("Student Management",
                "Add, search, update and remove student accounts"),
                BorderLayout.NORTH);

        JPanel body = new JPanel(new BorderLayout(18, 0));
        body.setOpaque(false);
        body.setBorder(BorderFactory.createEmptyBorder(24, 24, 24, 24));

        tableModel = new DefaultTableModel(
                new Object[]{"Student ID", "Name", "Username"}, 0) {
            @Override
            public boolean isCellEditable(int row, int column) {
                return false;
            }
        };
        studentTable = new JTable(tableModel);
        UiTheme.styleTable(studentTable);
        sorter = new TableRowSorter<>(tableModel);
        studentTable.setRowSorter(sorter);
        JScrollPane tableScroll = new JScrollPane(studentTable);
        tableScroll.setBorder(BorderFactory.createLineBorder(UiTheme.BORDER));
        tableScroll.setPreferredSize(new Dimension(590, 0));
        JPanel searchRow = new JPanel(new BorderLayout(8, 8));
        searchRow.setOpaque(false);
        txtSearch = new JTextField();
        UiTheme.styleField(txtSearch);
        lblSearchResults = new JLabel();
        lblSearchResults.setForeground(UiTheme.MUTED);
        searchRow.add(UiTheme.createFieldLabel("Search students"), BorderLayout.WEST);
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

        txtStudentId = new JTextField();
        txtStudentId.setEditable(false);
        txtName = new JTextField();
        txtUsername = new JTextField();
        txtPassword = new JPasswordField();
        addField(form, c, 0, "Student ID", txtStudentId);
        addField(form, c, 2, "Name", txtName);
        addField(form, c, 4, "Username", txtUsername);
        addField(form, c, 6, "Password", txtPassword);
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

        btnAdd.addActionListener(evt -> addStudent());
        btnUpdate.addActionListener(evt -> updateStudent());
        btnDelete.addActionListener(evt -> deleteStudent());
        btnClear.addActionListener(evt -> clearFields());
        btnViewAll.addActionListener(evt -> {
            txtSearch.setText("");
            loadStudents();
        });
        btnBack.addActionListener(evt -> backToAdministrator());

        studentTable.getSelectionModel().addListSelectionListener(
                (ListSelectionEvent event) -> {
                    if (!event.getValueIsAdjusting()
                            && studentTable.getSelectedRow() >= 0) {
                        int row = studentTable.convertRowIndexToModel(
                                studentTable.getSelectedRow());
                        formMode = FormMode.EDIT;
                        updateModeActions();
                        txtStudentId.setText(String.valueOf(tableModel.getValueAt(row, 0)));
                        txtName.setText(String.valueOf(tableModel.getValueAt(row, 1)));
                        txtUsername.setText(String.valueOf(tableModel.getValueAt(row, 2)));
                        txtPassword.setText("");
                    }
                });
        txtSearch.getDocument().addDocumentListener(
                new javax.swing.event.DocumentListener() {
                    public void insertUpdate(javax.swing.event.DocumentEvent event) {
                        filterStudents();
                    }
                    public void removeUpdate(javax.swing.event.DocumentEvent event) {
                        filterStudents();
                    }
                    public void changedUpdate(javax.swing.event.DocumentEvent event) {
                        filterStudents();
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

    private void addStudent() {
        if (!validateRequiredFields(true)) {
            return;
        }
        boolean added;
        try {
            added = new StudentService().addStudent(session,
                    txtStudentId.getText().trim(),
                    txtName.getText().trim(),
                    txtUsername.getText().trim(),
                    new String(txtPassword.getPassword()));
        } catch (IllegalStateException | IllegalArgumentException ex) {
            JOptionPane.showMessageDialog(this,
                    "Student could not be added: " + ex.getMessage(),
                    "Student Not Added", JOptionPane.ERROR_MESSAGE);
            return;
        }
        if (added) {
            JOptionPane.showMessageDialog(this,
                    "Student added successfully.");
            loadStudents();
            beginAddCycle(true);
        } else {
            JOptionPane.showMessageDialog(this,
                    "Student could not be added.",
                    "Error", JOptionPane.ERROR_MESSAGE);
        }
    }

    private void updateStudent() {
        if (formMode != FormMode.EDIT) {
            showStudentSelectionRequired();
            return;
        }
        if (!validateRequiredFields(false)) {
            return;
        }
        String studentId = txtStudentId.getText().trim();
        boolean updated = new StudentService().updateStudent(session,
                studentId,
                txtName.getText().trim(),
                txtUsername.getText().trim(),
                new String(txtPassword.getPassword()));
        if (updated) {
            JOptionPane.showMessageDialog(this,
                    "Student updated successfully.");
            loadStudents();
            selectTableRow(studentId);
        } else {
            JOptionPane.showMessageDialog(this,
                    "Student not found.", "Error",
                    JOptionPane.ERROR_MESSAGE);
        }
    }

    private void deleteStudent() {
        String id = txtStudentId.getText().trim();
        if (formMode != FormMode.EDIT || id.isEmpty()) {
            showStudentSelectionRequired();
            return;
        }
        int result = JOptionPane.showConfirmDialog(this,
                "Delete student " + id + "? This cannot be undone.",
                "Confirm Delete", JOptionPane.YES_NO_OPTION,
                JOptionPane.WARNING_MESSAGE);
        if (result == JOptionPane.YES_OPTION) {
            try {
                boolean deleted = new StudentService().deleteStudent(session, id);
                if (deleted) {
                    JOptionPane.showMessageDialog(this,
                            "Student deleted successfully.");
                    loadStudents();
                    beginAddCycle(true);
                } else {
                    JOptionPane.showMessageDialog(this,
                            "Student was not deleted.",
                            "Delete Failed", JOptionPane.ERROR_MESSAGE);
                }
            } catch (IllegalArgumentException | IllegalStateException ex) {
                JOptionPane.showMessageDialog(this,
                        ex.getMessage(), "Delete Restricted",
                        JOptionPane.ERROR_MESSAGE);
            }
        }
    }

    private boolean validateRequiredFields(boolean passwordRequired) {
        if (txtStudentId.getText().trim().isEmpty()
                || txtName.getText().trim().isEmpty()
                || txtUsername.getText().trim().isEmpty()
                || (passwordRequired && txtPassword.getPassword().length == 0)) {
            JOptionPane.showMessageDialog(this,
                    passwordRequired ? "All fields are required."
                            : "Student ID, name and username are required.",
                    "Validation", JOptionPane.WARNING_MESSAGE);
            return false;
        }
        return true;
    }

    private void selectTableRow(String id) {
        for (int row = 0; row < tableModel.getRowCount(); row++) {
            if (id.equals(String.valueOf(tableModel.getValueAt(row, 0)))) {
                int viewRow = studentTable.convertRowIndexToView(row);
                if (viewRow >= 0) {
                    studentTable.setRowSelectionInterval(viewRow, viewRow);
                    studentTable.scrollRectToVisible(
                            studentTable.getCellRect(viewRow, 0, true));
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
        studentTable.clearSelection();
        clearEditableFields();
        if (wasEditing) {
            generateProposedId();
        }
        txtStudentId.setText(proposedStudentId);
        txtName.requestFocus();
    }

    private void loadStudents() {
        tableModel.setRowCount(0);
        try {
            for (User user : new StudentService().getStudents(session)) {
                tableModel.addRow(new Object[]{
                    user.getUserId(), user.getName(), user.getUsername()
                });
            }
        } catch (IllegalArgumentException | IllegalStateException ex) {
            JOptionPane.showMessageDialog(this,
                    "Could not load Student accounts: " + ex.getMessage(),
                    "Student Data Error", JOptionPane.ERROR_MESSAGE);
        }
        filterStudents();
    }

    private void filterStudents() {
        String query = txtSearch.getText().trim();
        if (query.isEmpty()) {
            sorter.setRowFilter(null);
            studentTable.clearSelection();
            formMode = FormMode.ADD;
            updateModeActions();
            clearEditableFields();
            txtStudentId.setText(proposedStudentId);
            lblSearchResults.setText(tableModel.getRowCount()
                    + " student" + (tableModel.getRowCount() == 1 ? "" : "s"));
            return;
        }

        sorter.setRowFilter(RowFilter.regexFilter(
                "(?i)" + java.util.regex.Pattern.quote(query)));
        int matches = studentTable.getRowCount();
        lblSearchResults.setText(matches == 0
                ? "No matching records found"
                : matches + " match" + (matches == 1 ? "" : "es"));
        if (matches > 0) {
            studentTable.setRowSelectionInterval(0, 0);
            studentTable.scrollRectToVisible(studentTable.getCellRect(0, 0, true));
        } else {
            studentTable.clearSelection();
            formMode = FormMode.ADD;
            updateModeActions();
            clearEditableFields();
            txtStudentId.setText(proposedStudentId);
        }
    }

    private void beginAddCycle(boolean generateId) {
        formMode = FormMode.ADD;
        updateModeActions();
        txtSearch.setText("");
        studentTable.clearSelection();
        clearEditableFields();
        if (generateId || proposedStudentId.isEmpty()) {
            generateProposedId();
        }
        txtStudentId.setText(proposedStudentId);
    }

    private void generateProposedId() {
        try {
            proposedStudentId = IdGenerator.nextId("S");
        } catch (IllegalStateException ex) {
            proposedStudentId = "";
            txtStudentId.setText("");
            JOptionPane.showMessageDialog(this,
                    "A student ID could not be generated: " + ex.getMessage(),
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

    private void showStudentSelectionRequired() {
        JOptionPane.showMessageDialog(this, "Select a student record first.",
                "Selection Required", JOptionPane.WARNING_MESSAGE);
    }

    private void backToAdministrator() {
        new AdminMenuForm().setVisible(true);
        dispose();
    }
}
