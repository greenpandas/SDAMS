package gui;

import java.awt.BorderLayout;
import java.awt.Dimension;
import java.awt.GridBagConstraints;
import java.awt.GridBagLayout;
import java.awt.Insets;
import java.time.LocalDate;
import java.util.List;
import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JComboBox;
import javax.swing.JFrame;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTable;
import javax.swing.JTextField;
import javax.swing.table.DefaultTableModel;
import model.Payment;
import model.SessionContext;
import model.User;
import service.DropdownService;
import service.PaymentService;

public final class StudentPaymentForm extends JFrame {

    private final User student;
    private final PaymentService payments = new PaymentService();
    private final JComboBox<String> purpose = new JComboBox<>(new String[]{
        "Membership", "Class Fee", "Equipment Fee", "Other"
    });
    private final JComboBox<ComboItem> classChoice = new JComboBox<>();
    private final JComboBox<String> method = new JComboBox<>(new String[]{
        "Cash", "Card", "Bank Transfer", "E-Wallet"
    });
    private final JTextField studentName = new JTextField();
    private final JTextField amount = new JTextField();
    private final JTextField date = new JTextField(LocalDate.now().toString());
    private final JTextField reference = new JTextField();
    private final DefaultTableModel tableModel = new DefaultTableModel(
            new Object[]{"Payment ID", "Purpose", "Class", "Amount",
                "Date", "Method", "Reference"}, 0) {
        @Override
        public boolean isCellEditable(int row, int column) {
            return false;
        }
    };

    public StudentPaymentForm(User student) {
        this.student = student;
        UiTheme.applyDefaults();
        initComponents();
        setTitle("SDAMS - Record Payment");
        setSize(1050, 660);
        setMinimumSize(new Dimension(900, 560));
        setLocationRelativeTo(null);
        loadClassOptions();
        loadHistory();
    }

    private void initComponents() {
        setDefaultCloseOperation(JFrame.DISPOSE_ON_CLOSE);
        JPanel root = new JPanel(new BorderLayout());
        root.setBackground(UiTheme.CONTENT);
        root.add(UiTheme.createHeader("Record Payment",
                "Record a payment for your Student account"), BorderLayout.NORTH);

        JTable table = new JTable(tableModel);
        UiTheme.styleTable(table);
        JPanel body = new JPanel(new BorderLayout(16, 0));
        body.setBorder(BorderFactory.createEmptyBorder(20, 20, 20, 20));
        body.setOpaque(false);
        body.add(new JScrollPane(table), BorderLayout.CENTER);

        JPanel form = UiTheme.createCardPanel();
        form.setLayout(new GridBagLayout());
        GridBagConstraints c = new GridBagConstraints();
        c.gridx = 0;
        c.weightx = 1;
        c.fill = GridBagConstraints.HORIZONTAL;
        c.insets = new Insets(5, 6, 5, 6);
        studentName.setText(student == null ? "" : student.getName());
        studentName.setEditable(false);
        UiTheme.styleField(studentName);
        UiTheme.styleField(amount);
        UiTheme.styleField(date);
        UiTheme.styleField(reference);
        addField(form, c, 0, "Student name", studentName);
        addField(form, c, 2, "Payment purpose *", purpose);
        addField(form, c, 4, "Class (required for Class Fee)", classChoice);
        addField(form, c, 6, "Amount (RM) *", amount);
        addField(form, c, 8, "Payment date (yyyy-MM-dd) *", date);
        addField(form, c, 10, "Payment method *", method);
        addField(form, c, 12, "Reference / receipt note", reference);

        JButton submit = UiTheme.createPrimaryButton("Record Payment");
        JButton clear = UiTheme.createSecondaryButton("Clear");
        JButton back = UiTheme.createSecondaryButton("Back");
        JPanel actions = new JPanel(new java.awt.GridLayout(1, 2, 8, 8));
        actions.setOpaque(false);
        actions.add(submit);
        actions.add(clear);
        c.gridy = 14;
        c.insets = new Insets(12, 6, 6, 6);
        form.add(actions, c);
        c.gridy = 15;
        form.add(back, c);
        body.add(form, BorderLayout.EAST);
        root.add(body, BorderLayout.CENTER);
        setContentPane(root);

        submit.addActionListener(event -> recordPayment());
        clear.addActionListener(event -> clearForm());
        back.addActionListener(event -> dispose());
        purpose.addActionListener(event -> updateClassRequirement());
        updateClassRequirement();
    }

    private void addField(JPanel panel, GridBagConstraints c, int row,
            String label, java.awt.Component component) {
        c.gridy = row;
        panel.add(UiTheme.createFieldLabel(label), c);
        c.gridy = row + 1;
        panel.add(component, c);
    }

    private void loadClassOptions() {
        classChoice.removeAllItems();
        classChoice.addItem(new ComboItem("", "-- No class --"));
        try {
            List<ComboItem> classes = new DropdownService().getClassOptions();
            for (ComboItem item : classes) {
                classChoice.addItem(item);
            }
        } catch (IllegalStateException ex) {
            JOptionPane.showMessageDialog(this,
                    "Could not load classes: " + ex.getMessage(),
                    "Class Data Error", JOptionPane.ERROR_MESSAGE);
        }
    }

    private void updateClassRequirement() {
        boolean required = "Class Fee".equals(purpose.getSelectedItem());
        classChoice.setEnabled(classChoice.getItemCount() > 1);
        classChoice.setToolTipText(required
                ? "Select the class this fee applies to." : null);
    }

    private void recordPayment() {
        ComboItem selectedClass = (ComboItem) classChoice.getSelectedItem();
        String classId = selectedClass == null ? "" : selectedClass.getId();
        if (classId == null) {
            classId = "";
        }
        if (payments.addStudentPayment(SessionContext.fromUser(student),
                String.valueOf(purpose.getSelectedItem()), classId,
                amount.getText(), date.getText(),
                String.valueOf(method.getSelectedItem()), reference.getText())) {
            JOptionPane.showMessageDialog(this,
                    "Payment recorded successfully.",
                    "Payment Recorded", JOptionPane.INFORMATION_MESSAGE);
            clearForm();
            loadHistory();
        } else {
            JOptionPane.showMessageDialog(this,
                    "Payment was not recorded. Check the amount, date, "
                            + "purpose, class selection and account status.",
                    "Payment Not Recorded", JOptionPane.ERROR_MESSAGE);
        }
    }

    private void loadHistory() {
        tableModel.setRowCount(0);
        try {
            List<Payment> records = payments.getStudentPayments(
                    SessionContext.fromUser(student));
            for (int i = records.size() - 1; i >= 0; i--) {
                Payment payment = records.get(i);
                tableModel.addRow(new Object[]{payment.getPaymentId(),
                    payment.getPurpose(), payment.getClassId().isEmpty()
                            ? "None" : payment.getClassId(),
                    payment.getAmount().toPlainString(),
                    payment.getPaymentDate().toString(), payment.getMethod(),
                    payment.getReference()});
            }
        } catch (IllegalArgumentException | IllegalStateException ex) {
            JOptionPane.showMessageDialog(this,
                    "Could not load payment history: " + ex.getMessage(),
                    "Payment History", JOptionPane.ERROR_MESSAGE);
        }
    }

    private void clearForm() {
        purpose.setSelectedIndex(0);
        classChoice.setSelectedIndex(0);
        amount.setText("");
        date.setText(LocalDate.now().toString());
        method.setSelectedIndex(0);
        reference.setText("");
    }
}
