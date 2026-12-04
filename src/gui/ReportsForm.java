package gui;

import filehandling.FileManager;
import java.awt.BorderLayout;
import java.awt.Dimension;
import java.awt.GridLayout;
import java.time.LocalDate;
import java.time.Month;
import java.time.format.TextStyle;
import java.util.ArrayList;
import java.util.Locale;
import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JComboBox;
import javax.swing.JFrame;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTable;
import javax.swing.table.DefaultTableModel;
import model.RevenueReport;
import model.SessionContext;
import model.User;
import service.RevenueReportService;

public class ReportsForm extends JFrame {

    private final SessionContext session;
    private final RevenueReportService reports = new RevenueReportService();
    private final JComboBox<String> periodChoice = new JComboBox<>(
            new String[]{"Monthly", "Yearly", "All Time"});
    private final JComboBox<String> monthChoice = new JComboBox<>();
    private final JComboBox<Integer> yearChoice = new JComboBox<>();
    private final JLabel periodLabel = new JLabel("Report period");
    private final JLabel monthLabel = new JLabel("Month");
    private final JLabel yearLabel = new JLabel("Year");
    private final DefaultTableModel reportModel = new DefaultTableModel(
            new Object[]{"Report", "Value"}, 0) {
        @Override
        public boolean isCellEditable(int row, int column) {
            return false;
        }
    };
    private final JTable reportTable = new JTable(reportModel);
    private final JButton exportButton =
            UiTheme.createPrimaryButton("Export Filtered CSV");
    private boolean periodOptionsLoaded;

    public ReportsForm() {
        this(null);
    }

    public ReportsForm(SessionContext session) {
        this.session = session;
        UiTheme.applyDefaults();
        initComponents();
        setTitle("SDAMS - Reports");
        setSize(980, 620);
        setMinimumSize(new Dimension(820, 540));
        setLocationRelativeTo(null);
        loadPeriodOptions();
        updatePeriodControls();
        showRevenueReport();
    }

    private void initComponents() {
        setDefaultCloseOperation(JFrame.DISPOSE_ON_CLOSE);
        JPanel root = new JPanel(new BorderLayout());
        root.setBackground(UiTheme.CONTENT);
        root.add(UiTheme.createHeader("Manager Reports",
                "Revenue and registration summaries by reporting period"),
                BorderLayout.NORTH);

        JPanel filters = new JPanel(new GridLayout(2, 3, 10, 6));
        filters.setOpaque(false);
        filters.setBorder(BorderFactory.createEmptyBorder(18, 24, 10, 24));
        filters.add(periodLabel);
        filters.add(monthLabel);
        filters.add(yearLabel);
        filters.add(periodChoice);
        filters.add(monthChoice);
        filters.add(yearChoice);
        UiTheme.styleTable(reportTable);
        reportTable.setAutoResizeMode(JTable.AUTO_RESIZE_OFF);
        reportModel.addTableModelListener(event -> resizeReportColumns());
        JPanel results = new JPanel(new BorderLayout(0, 12));
        results.setOpaque(false);
        results.setBorder(BorderFactory.createEmptyBorder(0, 24, 20, 24));
        results.add(new JScrollPane(reportTable), BorderLayout.CENTER);

        JPanel actions = new JPanel(new GridLayout(2, 2, 10, 10));
        actions.setOpaque(false);
        JButton revenueButton = UiTheme.createPrimaryButton("Revenue Report");
        JButton staffButton = UiTheme.createSecondaryButton("Staff Report");
        JButton backButton = UiTheme.createSecondaryButton("Back");
        actions.add(revenueButton);
        actions.add(staffButton);
        actions.add(exportButton);
        actions.add(backButton);
        results.add(actions, BorderLayout.SOUTH);
        JPanel body = new JPanel(new BorderLayout());
        body.setOpaque(false);
        body.add(filters, BorderLayout.NORTH);
        body.add(results, BorderLayout.CENTER);
        root.add(body, BorderLayout.CENTER);
        setContentPane(root);

        periodChoice.addActionListener(event -> {
            updatePeriodControls();
            if (periodOptionsLoaded) {
                showRevenueReport();
            }
        });
        monthChoice.addActionListener(event -> {
            if (periodOptionsLoaded) {
                showRevenueReport();
            }
        });
        yearChoice.addActionListener(event -> {
            if (periodOptionsLoaded) {
                showRevenueReport();
            }
        });
        revenueButton.addActionListener(event -> showRevenueReport());
        staffButton.addActionListener(event -> showStaffReport());
        exportButton.addActionListener(event -> exportPaymentsCsv());
        backButton.addActionListener(event -> dispose());
    }

    private void resizeReportColumns() {
        for (int column = 0; column < reportTable.getColumnCount(); column++) {
            int width = reportTable.getFontMetrics(reportTable.getFont())
                    .stringWidth(reportTable.getColumnName(column)) + 32;
            for (int row = 0; row < reportModel.getRowCount(); row++) {
                Object value = reportModel.getValueAt(row, column);
                width = Math.max(width, reportTable.getFontMetrics(
                        reportTable.getFont()).stringWidth(String.valueOf(value))
                        + 32);
            }
            reportTable.getColumnModel().getColumn(column)
                    .setPreferredWidth(Math.max(width, 180));
        }
    }

    private void loadPeriodOptions() {
        LocalDate today = LocalDate.now();
        for (Month month : Month.values()) {
            monthChoice.addItem(month.getDisplayName(TextStyle.FULL,
                    Locale.ENGLISH));
        }
        monthChoice.setSelectedIndex(today.getMonthValue() - 1);
        for (int year = today.getYear() - 10; year <= today.getYear() + 2; year++) {
            yearChoice.addItem(year);
        }
        yearChoice.setSelectedItem(today.getYear());
        periodOptionsLoaded = true;
    }

    private void updatePeriodControls() {
        String period = String.valueOf(periodChoice.getSelectedItem());
        boolean monthly = "Monthly".equals(period);
        boolean yearly = "Yearly".equals(period);
        monthLabel.setVisible(monthly);
        monthChoice.setVisible(monthly);
        yearLabel.setVisible(monthly || yearly);
        yearChoice.setVisible(monthly || yearly);
    }

    private int selectedMonth() {
        return monthChoice.getSelectedIndex() + 1;
    }

    private int selectedYear() {
        Integer selected = (Integer) yearChoice.getSelectedItem();
        return selected == null ? LocalDate.now().getYear() : selected;
    }

    private void showRevenueReport() {
        reportModel.setRowCount(0);
        try {
            RevenueReport report = reports.createReport(session,
                    String.valueOf(periodChoice.getSelectedItem()),
                    selectedMonth(), selectedYear());
            reportModel.addRow(new Object[]{"Selected Period", report.getPeriod()});
            reportModel.addRow(new Object[]{"Payment Transactions",
                report.getPaymentCount()});
            reportModel.addRow(new Object[]{"Class Registrations",
                report.getRegistrationCount()});
            reportModel.addRow(new Object[]{"Total Revenue",
                "RM " + report.getTotalRevenue().toPlainString()});
            reportModel.addRow(new Object[]{"Average Payment",
                "RM " + report.getAveragePayment().toPlainString()});
            reportModel.addRow(new Object[]{"Malformed Payment Rows",
                report.getMalformedPaymentCount()});
            exportButton.setEnabled(true);
        } catch (IllegalArgumentException | IllegalStateException ex) {
            reportModel.addRow(new Object[]{"Report unavailable", ex.getMessage()});
            exportButton.setEnabled(false);
        }
    }

    private void exportPaymentsCsv() {
        try {
            java.nio.file.Path output = reports.exportCsv(session,
                    String.valueOf(periodChoice.getSelectedItem()),
                    selectedMonth(), selectedYear());
            JOptionPane.showMessageDialog(this,
                    "Filtered payments CSV exported:\n" + output,
                    "CSV Export", JOptionPane.INFORMATION_MESSAGE);
        } catch (IllegalArgumentException | IllegalStateException ex) {
            JOptionPane.showMessageDialog(this,
                    "CSV export failed: " + ex.getMessage(),
                    "CSV Export", JOptionPane.ERROR_MESSAGE);
        }
    }

    private void showStaffReport() {
        reportModel.setRowCount(0);
        try {
            reports.createReport(session, "All Time", 1,
                    LocalDate.now().getYear());
        } catch (IllegalArgumentException | IllegalStateException ex) {
            reportModel.addRow(new Object[]{"Report unavailable", ex.getMessage()});
            return;
        }
        int staff = 0;
        int administrators = 0;
        int instructors = 0;
        int attendanceOfficers = 0;
        int facilitiesOfficers = 0;
        ArrayList<User> users = new FileManager().readUsers();
        for (User user : users) {
            String role = user.getRole();
            if ("Administrator".equalsIgnoreCase(role)) {
                administrators++;
                staff++;
            } else if ("Instructor".equalsIgnoreCase(role)) {
                instructors++;
                staff++;
            } else if ("AttendanceOfficer".equalsIgnoreCase(role)
                    || "Attendance Officer".equalsIgnoreCase(role)) {
                attendanceOfficers++;
                staff++;
            } else if ("FacilitiesOfficer".equalsIgnoreCase(role)
                    || "Facilities Officer".equalsIgnoreCase(role)) {
                facilitiesOfficers++;
                staff++;
            } else if ("Manager".equalsIgnoreCase(role)) {
                staff++;
            }
        }
        reportModel.addRow(new Object[]{"Total Staff", staff});
        reportModel.addRow(new Object[]{"Total Administrators", administrators});
        reportModel.addRow(new Object[]{"Total Instructors", instructors});
        reportModel.addRow(new Object[]{"Total Attendance Officers",
            attendanceOfficers});
        reportModel.addRow(new Object[]{"Total Facilities Officers",
            facilitiesOfficers});
    }
}
