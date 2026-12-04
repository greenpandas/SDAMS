package gui;

import service.PaymentService;

import java.awt.BorderLayout;
import java.awt.Dimension;
import java.awt.GridBagConstraints;
import java.awt.GridBagLayout;
import java.awt.GridLayout;
import java.awt.Insets;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.time.format.DateTimeParseException;
import java.util.ArrayList;
import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JFrame;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTable;
import javax.swing.JTextField;
import javax.swing.JComboBox;
import javax.swing.RowFilter;
import javax.swing.table.DefaultTableModel;
import javax.swing.table.TableRowSorter;
import java.awt.event.WindowAdapter;
import java.awt.event.WindowEvent;
import filehandling.FileManager;
import model.User;
import java.util.List;
import service.DropdownService;
import gui.ComboItem;
import model.Payment;
import model.SessionContext;

public class PaymentManagementForm extends JFrame {

    private final PaymentService paymentService = new PaymentService();
    private final SessionContext session;
    private final DefaultTableModel tableModel;
    private final JTable paymentTable;
    private final TableRowSorter<DefaultTableModel> sorter;
    private final JComboBox<ComboItem> cmbStudent = new JComboBox<>();
    private final JTextField txtAmount = new JTextField();
    private final JTextField txtPaymentDate = new JTextField();
    private final JTextField txtSearch = new JTextField();
    private final JLabel lblSearchResults = new JLabel();
    private final JLabel lblStudentOptions = new JLabel();
    private JButton btnAddPayment;

    public PaymentManagementForm() {
        this(null);
    }

    public PaymentManagementForm(SessionContext session) {
        this.session = session;
        UiTheme.applyDefaults();

        tableModel = new DefaultTableModel(
                new Object[]{"Payment ID", "Student ID", "Student Name",
                    "Amount", "Payment Date"}, 0) {
            @Override
            public boolean isCellEditable(int row, int column) {
                return false;
            }
        };
        paymentTable = new JTable(tableModel);
        UiTheme.styleTable(paymentTable);
        sorter = new TableRowSorter<>(tableModel);
        paymentTable.setRowSorter(sorter);

        initComponents();
        setTitle("SDAMS - Payment Management");
        setSize(1180, 720);
        setMinimumSize(new Dimension(1000, 620));
        setLocationRelativeTo(null);
        setResizable(true);
        loadStudentOptions();
        loadPayments();
        addWindowListener(new WindowAdapter() {
            @Override
            public void windowActivated(WindowEvent event) {
                loadStudentOptions();
            }
        });
    }

    private void initComponents() {
        setDefaultCloseOperation(JFrame.DISPOSE_ON_CLOSE);

        JPanel root = new JPanel(new BorderLayout());
        root.setBackground(UiTheme.CONTENT);
        root.add(UiTheme.createHeader("Payment Management",
                "Add, search, view and remove payment records"),
                BorderLayout.NORTH);

        JPanel body = new JPanel(new BorderLayout(18, 0));
        body.setBorder(BorderFactory.createEmptyBorder(24, 24, 24, 24));
        body.setOpaque(false);

        JScrollPane tableScroll = UiTheme.createTableScroll(paymentTable);
        JPanel searchRow = new JPanel(new BorderLayout(8, 8));
        searchRow.setOpaque(false);
        UiTheme.styleField(txtSearch);
        lblSearchResults.setForeground(UiTheme.MUTED);
        searchRow.add(UiTheme.createFieldLabel("Search payments"),
                BorderLayout.WEST);
        searchRow.add(txtSearch, BorderLayout.CENTER);
        searchRow.add(lblSearchResults, BorderLayout.SOUTH);
        JPanel tablePanel = new JPanel(new BorderLayout(0, 10));
        tablePanel.setOpaque(false);
        tablePanel.setPreferredSize(new Dimension(590, 0));
        tablePanel.add(searchRow, BorderLayout.NORTH);
        tablePanel.add(tableScroll, BorderLayout.CENTER);
        body.add(tablePanel, BorderLayout.WEST);

        JPanel form = UiTheme.createCardPanel();
        form.setLayout(new GridBagLayout());

        GridBagConstraints c = new GridBagConstraints();
        c.gridx = 0;
        c.weightx = 1;
        c.fill = GridBagConstraints.HORIZONTAL;
        c.insets = new Insets(6, 6, 6, 6);

        lblStudentOptions.setForeground(UiTheme.MUTED);
        UiTheme.styleField(txtAmount);
        UiTheme.styleField(txtPaymentDate);
        txtPaymentDate.setToolTipText("Use yyyy-MM-dd, for example 2026-11-19");

        addField(form, c, 0, "Student account *", cmbStudent);
        c.gridy = 2;
        form.add(lblStudentOptions, c);
        addField(form, c, 3, "Amount *", txtAmount);
        addField(form, c, 5, "Payment Date *", txtPaymentDate);

        JPanel actions = new JPanel(new GridLayout(2, 2, 8, 8));
        actions.setOpaque(false);
        btnAddPayment = UiTheme.createPrimaryButton("Add Payment");
        JButton btnDelete = UiTheme.createDangerButton("Delete Payment");
        JButton btnClear = UiTheme.createSecondaryButton("Clear");
        JButton btnViewAll = UiTheme.createSecondaryButton("View All");
        JButton btnBack = UiTheme.createSecondaryButton("Back");

        actions.add(btnAddPayment);
        actions.add(btnDelete);
        actions.add(btnClear);
        actions.add(btnViewAll);

        c.gridy = 7;
        c.insets = new Insets(14, 6, 6, 6);
        form.add(actions, c);
        c.gridy = 8;
        form.add(btnBack, c);
        body.add(form, BorderLayout.CENTER);

        root.add(body, BorderLayout.CENTER);
        setContentPane(root);

        btnAddPayment.addActionListener(evt -> addPayment());
        btnDelete.addActionListener(evt -> deletePayment());
        btnClear.addActionListener(evt -> clearForm());
        btnViewAll.addActionListener(evt -> {
            loadStudentOptions();
            loadPayments();
        });
        btnBack.addActionListener(evt -> dispose());
        txtSearch.getDocument().addDocumentListener(
                new javax.swing.event.DocumentListener() {
                    public void insertUpdate(javax.swing.event.DocumentEvent event) {
                        searchPayments();
                    }
                    public void removeUpdate(javax.swing.event.DocumentEvent event) {
                        searchPayments();
                    }
                    public void changedUpdate(javax.swing.event.DocumentEvent event) {
                        searchPayments();
                    }
                });

        paymentTable.getSelectionModel().addListSelectionListener(evt -> {
            if (!evt.getValueIsAdjusting()
                    && paymentTable.getSelectedRow() >= 0) {
                int row = paymentTable.convertRowIndexToModel(
                        paymentTable.getSelectedRow());
                selectStudent(String.valueOf(tableModel.getValueAt(row, 1)));
                txtAmount.setText(String.valueOf(tableModel.getValueAt(row, 3)));
                txtPaymentDate.setText(String.valueOf(tableModel.getValueAt(row, 4)));
            }
        });
    }

    private void addField(JPanel panel, GridBagConstraints c, int gridY,
                          String labelText, java.awt.Component field) {
        c.gridy = gridY;
        c.insets = new Insets(6, 6, 2, 6);
        panel.add(UiTheme.createFieldLabel(labelText), c);
        c.gridy = gridY + 1;
        c.insets = new Insets(2, 6, 10, 6);
        panel.add(field, c);
    }

    private void addPayment() {
        ComboItem student = (ComboItem) cmbStudent.getSelectedItem();
        String studentId = student == null || student.getId() == null
                ? "" : student.getId().trim();
        String amount = txtAmount.getText().trim();
        String date = txtPaymentDate.getText().trim();

        if (studentId.isEmpty() || amount.isEmpty() || date.isEmpty()) {
            showError("Student ID, Amount and Payment Date are required.");
            return;
        }

        try {
            BigDecimal value = new BigDecimal(amount);
            if (value.compareTo(BigDecimal.ZERO) <= 0) {
                showError("Amount must be greater than zero.");
                return;
            }
            if (value.stripTrailingZeros().scale() > 2) {
                showError("Amount must have no more than two decimal places.");
                return;
            }
            amount = value.setScale(2, RoundingMode.UNNECESSARY).toPlainString();
            LocalDate.parse(date);
        } catch (NumberFormatException ex) {
            showError("Amount must be a valid number.");
            return;
        } catch (DateTimeParseException ex) {
            showError("Payment Date must use yyyy-MM-dd.");
            return;
        }

        if (paymentService.addAdminPayment(session, studentId, amount, date)) {
            JOptionPane.showMessageDialog(this,
                    "Payment added successfully.",
                    "Payment Added",
                    JOptionPane.INFORMATION_MESSAGE);
            loadPayments();
            clearForm();
        } else {
            showError("The payment could not be added.");
        }
    }

    private void searchPayments() {
        String query = txtSearch.getText().trim();
        sorter.setRowFilter(query.isEmpty() ? null
                : RowFilter.regexFilter("(?i)"
                        + java.util.regex.Pattern.quote(query)));
        int matches = paymentTable.getRowCount();
        lblSearchResults.setText(matches == 0
                ? (query.isEmpty() ? "No payment records" : "No matching records found")
                : matches + " match" + (matches == 1 ? "" : "es"));
        if (!query.isEmpty() && matches > 0) {
            paymentTable.setRowSelectionInterval(0, 0);
            paymentTable.scrollRectToVisible(
                    paymentTable.getCellRect(0, 0, true));
        } else {
            paymentTable.clearSelection();
            if (!query.isEmpty()) {
                resetPaymentFields();
            }
        }
        setTitle("SDAMS - Payment Management (" + matches + " found)");
    }

    private void deletePayment() {
        int selectedRow = paymentTable.getSelectedRow();
        if (selectedRow < 0) {
            showError("Select the payment transaction you want to delete.");
            return;
        }
        int row = paymentTable.convertRowIndexToModel(selectedRow);
        String paymentId = String.valueOf(tableModel.getValueAt(row, 0));
        String studentId = String.valueOf(tableModel.getValueAt(row, 1));
        String studentName = String.valueOf(tableModel.getValueAt(row, 2));
        String amount = String.valueOf(tableModel.getValueAt(row, 3));
        String date = String.valueOf(tableModel.getValueAt(row, 4));

        int confirmed = JOptionPane.showConfirmDialog(this,
                "Delete this payment for " + studentName + " ("
                        + studentId + "), RM " + amount + " on " + date + "?",
                "Confirm Delete",
                JOptionPane.YES_NO_OPTION,
                JOptionPane.WARNING_MESSAGE);
        if (confirmed != JOptionPane.YES_OPTION) {
            return;
        }

        if (paymentService.deletePayment(session, paymentId)) {
            JOptionPane.showMessageDialog(this,
                    "Payment transaction deleted.",
                    "Payment Deleted",
                    JOptionPane.INFORMATION_MESSAGE);
            clearForm();
            loadPayments();
        } else {
            showError("No matching payment record was found.");
        }
    }

    private void loadPayments() {
        tableModel.setRowCount(0);
        try {
            for (Payment payment : paymentService.getAdminPayments(session)) {
                tableModel.addRow(new Object[]{payment.getPaymentId(),
                    payment.getStudentId(), findStudentName(payment.getStudentId()),
                    payment.getAmount().toPlainString(),
                    payment.getPaymentDate().toString()});
            }
        } catch (IllegalArgumentException | IllegalStateException ex) {
            showError(ex.getMessage());
        }
        searchPayments();
    }

    private void loadStudentOptions() {
        ComboItem previousSelection = (ComboItem) cmbStudent.getSelectedItem();
        String previousStudentId = previousSelection == null
                ? null : previousSelection.getId();
        List<ComboItem> students;
        try {
            students = new DropdownService().getStudentOptions();
        } catch (IllegalStateException ex) {
            cmbStudent.removeAllItems();
            cmbStudent.addItem(new ComboItem("", "-- Student data unavailable --"));
            cmbStudent.setEnabled(false);
            btnAddPayment.setEnabled(false);
            lblStudentOptions.setText("Could not load students: " + ex.getMessage());
            return;
        }
        cmbStudent.removeAllItems();
        cmbStudent.addItem(new ComboItem("", "-- Select a student --"));
        for (ComboItem student : students) {
            cmbStudent.addItem(student);
        }
        cmbStudent.setSelectedIndex(0);
        if (previousStudentId != null && !previousStudentId.isEmpty()) {
            selectStudent(previousStudentId);
        }
        cmbStudent.setEnabled(!students.isEmpty());
        btnAddPayment.setEnabled(!students.isEmpty()
                && session != null
                && (session.hasRole("Administrator") || session.hasRole("Manager")));
        lblStudentOptions.setText(students.isEmpty()
                ? "No active Student accounts are available."
                : students.size() + " student account"
                        + (students.size() == 1 ? "" : "s") + " available");
        cmbStudent.revalidate();
        cmbStudent.repaint();
    }

    private void selectStudent(String studentId) {
        for (int i = 0; i < cmbStudent.getItemCount(); i++) {
            ComboItem item = cmbStudent.getItemAt(i);
            if (item.getId() != null
                    && item.getId().equalsIgnoreCase(studentId)) {
                cmbStudent.setSelectedIndex(i);
                return;
            }
        }
        cmbStudent.setSelectedIndex(0);
    }

    private String findStudentName(String studentId) {
        for (User user : new FileManager().readUsers()) {
            if ("Student".equals(user.getRole())
                    && user.getUserId().equalsIgnoreCase(studentId)) {
                return user.getName();
            }
        }
        return "Unknown Student";
    }

    private void clearForm() {
        txtSearch.setText("");
        paymentTable.clearSelection();
        resetPaymentFields();
    }

    private void resetPaymentFields() {
        if (cmbStudent.getItemCount() > 0) {
            cmbStudent.setSelectedIndex(0);
        }
        txtAmount.setText("");
        txtPaymentDate.setText("");
        cmbStudent.requestFocusInWindow();
    }

    private void showError(String message) {
        JOptionPane.showMessageDialog(this,
                message,
                "Validation Error",
                JOptionPane.ERROR_MESSAGE);
    }

    public static void main(String[] args) {
        java.awt.EventQueue.invokeLater(() ->
                new PaymentManagementForm().setVisible(true));
    }
}
