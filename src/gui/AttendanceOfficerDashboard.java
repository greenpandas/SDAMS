package gui;

import filehandling.FileManager;
import java.awt.BorderLayout;
import java.awt.Dimension;
import java.awt.GridBagConstraints;
import java.awt.GridBagLayout;
import java.awt.GridLayout;
import java.awt.Insets;
import java.io.BufferedReader;
import java.io.FileReader;
import java.util.List;
import java.time.LocalDate;
import java.time.format.DateTimeParseException;
import javax.swing.BorderFactory;
import javax.swing.Box;
import javax.swing.BoxLayout;
import javax.swing.JButton;
import javax.swing.JComboBox;
import javax.swing.JLabel;
import javax.swing.JDialog;
import javax.swing.JFrame;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTable;
import javax.swing.WindowConstants;
import javax.swing.table.DefaultTableModel;
import model.Attendance;
import model.ClassSchedule;
import model.SessionContext;
import service.AttendanceService;
import service.DataPaths;
import service.DropdownService;

public class AttendanceOfficerDashboard extends JFrame {

    private static final String ATTENDANCE_FILE =
            DataPaths.file("attendance.txt").toString();

    private JButton btnRecordAttendance;
    private JButton btnViewAttendance;
    private JButton btnLogout;
    private final SessionContext session;

    public AttendanceOfficerDashboard() {
        this(new SessionContext("", "", ""));
    }

    public AttendanceOfficerDashboard(SessionContext session) {
        this.session = session;
        UiTheme.applyDefaults();
        initComponents();
        setTitle("SDAMS - Attendance Officer Dashboard");
        setSize(1180, 720);
        setMinimumSize(new Dimension(1000, 620));
        setLocationRelativeTo(null);
    }

    private void initComponents() {
        setDefaultCloseOperation(WindowConstants.EXIT_ON_CLOSE);

        JPanel root = new JPanel(new BorderLayout());

        // ----- Sidebar with the three buttons -----
        JPanel sidebar = UiTheme.createSidebar("Attendance Officer");

        JButton btnOverview = UiTheme.createLargeNavigationButton("Overview");
        btnRecordAttendance = UiTheme.createLargeNavigationButton("Record Attendance");
        btnViewAttendance = UiTheme.createLargeNavigationButton("View Attendance");
        btnLogout = UiTheme.createLargeNavigationButton("Logout", UiTheme.DANGER);

        JPanel navigation = new JPanel();
        navigation.setOpaque(false);
        navigation.setLayout(new BoxLayout(navigation, BoxLayout.Y_AXIS));
        navigation.setBorder(BorderFactory.createEmptyBorder(8, 12, 8, 12));
        navigation.add(btnOverview);
        navigation.add(Box.createRigidArea(new Dimension(0, 4)));
        navigation.add(btnRecordAttendance);
        navigation.add(Box.createRigidArea(new Dimension(0, 4)));
        navigation.add(btnViewAttendance);
        UiTheme.fitSidebarToNavigation(sidebar, navigation);
        sidebar.add(navigation, BorderLayout.CENTER);

        JPanel logoutPanel = new JPanel(new BorderLayout());
        logoutPanel.setOpaque(false);
        logoutPanel.setBorder(BorderFactory.createEmptyBorder(12, 12, 18, 12));
        logoutPanel.add(btnLogout, BorderLayout.CENTER);
        sidebar.add(logoutPanel, BorderLayout.SOUTH);

        // ----- Main content -----
        JPanel content = new JPanel(new BorderLayout());
        content.setBackground(UiTheme.CONTENT);

        JPanel cards = new JPanel(new GridLayout(1, 3, 18, 18));
        cards.setOpaque(false);
        cards.setBorder(BorderFactory.createEmptyBorder(24, 24, 24, 24));
        cards.add(UiTheme.createStatCard("Total Records",
                String.valueOf(UiTheme.countLines(ATTENDANCE_FILE)),
                "All attendance entries"));
        cards.add(UiTheme.createStatCard("Present",
                String.valueOf(countStatus("Present")), "Marked present"));
        cards.add(UiTheme.createStatCard("Absent / Late",
                countStatus("Absent") + " / " + countStatus("Late"),
                "Needs follow-up"));

        JPanel top = new JPanel(new BorderLayout());
        top.setOpaque(false);
        top.add(UiTheme.createHeader("Attendance Officer Dashboard",
                "Record and review student attendance"), BorderLayout.NORTH);
        top.add(cards, BorderLayout.CENTER);
        content.add(top, BorderLayout.NORTH);
        content.add(createRecentAttendancePanel(), BorderLayout.CENTER);

        root.add(sidebar, BorderLayout.WEST);
        root.add(content, BorderLayout.CENTER);
        setContentPane(root);

        // ----- Actions -----
        btnOverview.addActionListener(evt -> refreshDashboard());
        btnRecordAttendance.addActionListener(evt -> showRecordDialog());
        btnViewAttendance.addActionListener(evt
                -> new AttendanceTableDialog(this, session, null, false).setVisible(true));
        btnLogout.addActionListener(evt -> logout());
    }

    private void logout() {
        int choice = JOptionPane.showConfirmDialog(this,
                "Are you sure you want to log out?", "Logout",
                JOptionPane.YES_NO_OPTION);
        if (choice == JOptionPane.YES_OPTION) {
            new LoginForm().setVisible(true);
            dispose();
        }
    }

    // ----- Record Attendance dialog -----
    private void showRecordDialog() {
        JDialog dialog = new JDialog(this, "Record Attendance", true);
        dialog.setDefaultCloseOperation(WindowConstants.DISPOSE_ON_CLOSE);

        DropdownService dropdownService = new DropdownService();
        List<ComboItem> classes;
        try {
            classes = dropdownService.getScheduledClassOptions();
        } catch (IllegalStateException ex) {
            showError(this, "Could not load scheduled classes: "
                    + ex.getMessage());
            return;
        }
        JComboBox<ComboItem> cmbClass = new JComboBox<>();
        cmbClass.addItem(new ComboItem("", "-- Select a scheduled class --"));
        for (ComboItem option : classes) {
            cmbClass.addItem(option);
        }
        cmbClass.setSelectedIndex(0);
        cmbClass.setEnabled(!classes.isEmpty());
        JComboBox<ComboItem> cmbStudent = new JComboBox<>();
        cmbStudent.addItem(new ComboItem("", "-- Select a booked student --"));
        cmbStudent.setEnabled(false);
        JLabel lblStudentState = new JLabel(classes.isEmpty()
                ? "No scheduled classes are available."
                : "Select a class to load its booked students.");
        JLabel lblDate = new JLabel("Select a class first");
        JComboBox<String> cmbStatus =
                new JComboBox<>(new String[]{"Present", "Absent", "Late"});
        cmbStatus.setPreferredSize(new Dimension(260, 38));

        JPanel form = new JPanel(new GridBagLayout());
        form.setBackground(UiTheme.CONTENT);
        form.setBorder(BorderFactory.createEmptyBorder(24, 24, 12, 24));
        GridBagConstraints gbc = new GridBagConstraints();
        gbc.insets = new Insets(8, 8, 8, 8);
        gbc.anchor = GridBagConstraints.WEST;

        gbc.gridx = 0;
        gbc.gridy = 0;
        form.add(UiTheme.createFieldLabel("Scheduled class"), gbc);
        gbc.gridx = 1;
        form.add(cmbClass, gbc);

        gbc.gridx = 0;
        gbc.gridy = 1;
        form.add(UiTheme.createFieldLabel("Booked student"), gbc);
        gbc.gridx = 1;
        form.add(cmbStudent, gbc);

        gbc.gridx = 0;
        gbc.gridy = 2;
        form.add(UiTheme.createFieldLabel("Eligible students"), gbc);
        gbc.gridx = 1;
        form.add(lblStudentState, gbc);

        gbc.gridx = 0;
        gbc.gridy = 3;
        form.add(UiTheme.createFieldLabel("Session date"), gbc);
        gbc.gridx = 1;
        form.add(lblDate, gbc);

        gbc.gridx = 0;
        gbc.gridy = 4;
        form.add(UiTheme.createFieldLabel("Status"), gbc);
        gbc.gridx = 1;
        form.add(cmbStatus, gbc);

        JButton btnSave = UiTheme.createButton("Save", UiTheme.SUCCESS);
        JButton btnCancel = UiTheme.createButton("Cancel", UiTheme.MUTED);
        btnSave.setEnabled(false);
        JPanel buttons = new JPanel();
        buttons.setBackground(UiTheme.CONTENT);
        buttons.setBorder(BorderFactory.createEmptyBorder(0, 24, 20, 24));
        buttons.add(btnSave);
        buttons.add(btnCancel);

        cmbClass.addActionListener(evt -> {
            ComboItem selectedClass = (ComboItem) cmbClass.getSelectedItem();
            cmbStudent.removeAllItems();
            cmbStudent.addItem(new ComboItem("", "-- Select a booked student --"));
            if (selectedClass == null || selectedClass.getId() == null
                    || selectedClass.getId().isEmpty()) {
                cmbStudent.setEnabled(false);
                lblStudentState.setText("Select a class to load its booked students.");
                lblDate.setText("Select a class first");
                btnSave.setEnabled(false);
                cmbStudent.revalidate();
                cmbStudent.repaint();
                return;
            }
            try {
                List<ComboItem> students =
                        dropdownService.getBookedStudentOptions(selectedClass.getId());
                for (ComboItem student : students) {
                    cmbStudent.addItem(student);
                }
                cmbStudent.setSelectedIndex(0);
                cmbStudent.setEnabled(!students.isEmpty());
                lblStudentState.setText(students.isEmpty()
                        ? "No active bookings exist for this class."
                        : students.size() + " booked student"
                                + (students.size() == 1 ? "" : "s"));
                lblDate.setText(dropdownService.getClassDate(selectedClass.getId()));
                btnSave.setEnabled(!students.isEmpty());
                cmbStudent.revalidate();
                cmbStudent.repaint();
            } catch (IllegalStateException | IllegalArgumentException ex) {
                cmbStudent.setEnabled(false);
                btnSave.setEnabled(false);
                lblStudentState.setText("Could not load eligible students.");
                showError(dialog, ex.getMessage());
            }
        });

        btnSave.addActionListener(evt -> {
            ComboItem selectedClass = (ComboItem) cmbClass.getSelectedItem();
            ComboItem selectedStudent = (ComboItem) cmbStudent.getSelectedItem();
            if (selectedClass == null || selectedClass.getId() == null
                    || selectedClass.getId().isEmpty()
                    || selectedStudent == null || selectedStudent.getId() == null
                    || selectedStudent.getId().isEmpty()) {
                showError(dialog, "Select a class and an eligible booked student.");
                return;
            }
            String studentId = selectedStudent.getId().trim().toUpperCase();
            String classId = selectedClass.getId();
            String date = lblDate.getText().trim();
            String status = (String) cmbStatus.getSelectedItem();

            try {
                LocalDate.parse(date);
            } catch (DateTimeParseException ex) {
                showError(dialog, "Select a valid scheduled class.");
                return;
            }

            boolean saved;
            try {
                saved = new AttendanceService().recordAttendance(session,
                        studentId, classId, date, status);
            } catch (IllegalStateException | IllegalArgumentException ex) {
                showError(dialog, "Attendance could not be recorded: "
                        + ex.getMessage());
                return;
            }
            if (!saved) {
                showError(dialog, "This student is not eligible or attendance already exists for the session.");
                return;
            }
            JOptionPane.showMessageDialog(dialog,
                    "Attendance recorded successfully.");
            dialog.dispose();
            refreshDashboard();
        });
        btnCancel.addActionListener(evt -> dialog.dispose());

        dialog.setLayout(new BorderLayout());
        dialog.add(form, BorderLayout.CENTER);
        dialog.add(buttons, BorderLayout.SOUTH);
        dialog.pack();
        dialog.setLocationRelativeTo(this);
        dialog.setVisible(true);
    }

    private void showError(java.awt.Component parent, String message) {
        JOptionPane.showMessageDialog(parent, message, "Invalid Input",
                JOptionPane.WARNING_MESSAGE);
    }

    private JPanel createRecentAttendancePanel() {
        JPanel panel = new JPanel(new BorderLayout());
        panel.setOpaque(false);
        panel.add(UiTheme.createHeader("Recent Attendance",
                "Readable class and student details"), BorderLayout.NORTH);
        DefaultTableModel model = new DefaultTableModel(new Object[]{
            "Student", "Class", "Discipline", "Instructor", "Date", "Time",
            "Status"}, 0) {
            @Override
            public boolean isCellEditable(int row, int column) {
                return false;
            }
        };
        DropdownService lookups = new DropdownService();
        List<Attendance> entries;
        try {
            entries = new AttendanceService().getAttendance(
                    session, null, null, null, null);
        } catch (IllegalArgumentException ex) {
            entries = java.util.Collections.emptyList();
        }
        for (int i = 0; i < entries.size() && i < 10; i++) {
            Attendance entry = entries.get(i);
            ClassSchedule schedule = entry.getClassId().isEmpty()
                    ? null : lookups.getClassSchedule(entry.getClassId());
            String className = schedule == null ? "Legacy / unresolved"
                    : schedule.getClassName();
            model.addRow(new Object[]{lookups.getStudentName(entry.getStudentId()),
                className, schedule == null ? "—"
                        : lookups.getDiscipline(schedule.getClassName()),
                schedule == null || schedule.getInstructorId().isEmpty() ? "—"
                        : lookups.getInstructorName(schedule.getInstructorId()),
                entry.getDate(), schedule == null ? "—"
                        : schedule.getStartTime(), entry.getStatus()});
        }
        JTable table = new JTable(model);
        UiTheme.styleTable(table);
        panel.add(new JScrollPane(table), BorderLayout.CENTER);
        return panel;
    }

    private void refreshDashboard() {
        // Reopen so the stat cards reflect the new record.
        AttendanceOfficerDashboard refreshed =
                new AttendanceOfficerDashboard(session);
        refreshed.setBounds(getBounds());
        refreshed.setExtendedState(getExtendedState());
        refreshed.setVisible(true);
        dispose();
    }

    // ----- File helpers -----
    private int countStatus(String status) {
        int count = 0;
        try (BufferedReader reader =
                new BufferedReader(new FileReader(ATTENDANCE_FILE))) {
            String line;
            while ((line = reader.readLine()) != null) {
                String[] data = line.split(",");
                int statusIndex = data.length >= 4 ? 3 : 2;
                if (data.length > statusIndex
                        && data[statusIndex].trim().equalsIgnoreCase(status)) {
                    count++;
                }
            }
        } catch (Exception ignored) {
        }
        return count;
    }

    public static void main(String[] args) {
        java.awt.EventQueue.invokeLater(()
                -> new LoginForm().setVisible(true));
    }
}
