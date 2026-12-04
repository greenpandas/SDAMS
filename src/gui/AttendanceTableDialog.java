package gui;

import java.awt.BorderLayout;
import java.awt.Dimension;
import java.awt.GridLayout;
import java.time.DayOfWeek;
import java.time.LocalDate;
import java.time.YearMonth;
import java.time.format.DateTimeParseException;
import java.util.ArrayList;
import java.util.List;
import javax.swing.BorderFactory;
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
import javax.swing.table.DefaultTableModel;
import javax.swing.table.TableRowSorter;
import model.Attendance;
import model.ClassSchedule;
import model.SessionContext;
import service.AttendanceService;
import service.DropdownService;

public final class AttendanceTableDialog extends JDialog {

    private final String studentId;
    private final boolean studentView;
    private final SessionContext session;
    private final AttendanceService attendanceService = new AttendanceService();
    private final DropdownService lookups = new DropdownService();
    private final JTextField search = new JTextField();
    private final JTextField selectedDate = new JTextField(LocalDate.now().toString());
    private final JComboBox<String> period = new JComboBox<>(new String[]{
        "All dates", "This week", "This month", "Specific date"});
    private final JComboBox<String> status = new JComboBox<>(
            new String[]{"All statuses", "Present", "Absent", "Late"});
    private final JComboBox<ComboItem> classFilter = new JComboBox<>();
    private final JComboBox<ComboItem> studentFilter = new JComboBox<>();
    private final JLabel summary = new JLabel();
    private final DefaultTableModel model = new DefaultTableModel(
            new Object[]{"Student", "Class", "Discipline", "Instructor",
                "Date", "Time", "Status", "Student Key", "Class Key"}, 0) {
        @Override
        public boolean isCellEditable(int row, int column) {
            return false;
        }
    };
    private final JTable table = new JTable(model);
    private final TableRowSorter<DefaultTableModel> sorter =
            new TableRowSorter<>(model);

    public AttendanceTableDialog(JFrame owner, String studentId,
            boolean studentView) {
        this(owner, new SessionContext("", "", ""), studentId, studentView);
    }

    public AttendanceTableDialog(JFrame owner, SessionContext session,
            String studentId, boolean studentView) {
        super(owner, studentView ? "My Attendance History" : "Attendance Records", true);
        this.session = session;
        this.studentId = studentView && session != null
                ? session.getUserId() : studentId;
        this.studentView = studentView;
        setDefaultCloseOperation(DISPOSE_ON_CLOSE);
        setSize(1100, 620);
        setMinimumSize(new Dimension(820, 500));
        setLocationRelativeTo(owner);
        initializeFilters();
        build();
        reload();
    }

    private void initializeFilters() {
        classFilter.addItem(new ComboItem("", "All classes"));
        for (ComboItem item : lookups.getAttendanceClassOptions()) {
            classFilter.addItem(item);
        }
        studentFilter.addItem(new ComboItem("", "All students"));
        if (!studentView) {
            for (ComboItem item : lookups.getStudentOptions()) {
                studentFilter.addItem(item);
            }
        }
        selectedDate.setEnabled(false);
    }

    private void build() {
        JPanel root = new JPanel(new BorderLayout(10, 10));
        root.setBorder(BorderFactory.createEmptyBorder(18, 18, 18, 18));
        root.setBackground(UiTheme.CONTENT);
        JPanel top = new JPanel(new BorderLayout(8, 8));
        top.setOpaque(false);
        top.add(UiTheme.createHeader(studentView ? "My Attendance History"
                : "Attendance Records", studentView
                ? "Review class history and attendance summaries"
                : "Filter, review and correct attendance records"), BorderLayout.NORTH);

        JPanel filters = new JPanel(new GridLayout(0, 4, 8, 6));
        filters.setOpaque(false);
        UiTheme.styleField(search);
        UiTheme.styleField(selectedDate);
        filters.add(new JLabel("Search"));
        filters.add(search);
        if (!studentView) {
            filters.add(new JLabel("Student"));
            filters.add(studentFilter);
        }
        filters.add(new JLabel("Class"));
        filters.add(classFilter);
        filters.add(new JLabel("Date range"));
        filters.add(period);
        filters.add(new JLabel("Specific date (yyyy-MM-dd)"));
        filters.add(selectedDate);
        filters.add(new JLabel("Status"));
        filters.add(status);
        top.add(filters, BorderLayout.CENTER);
        summary.setBorder(BorderFactory.createEmptyBorder(6, 4, 2, 4));
        top.add(summary, BorderLayout.SOUTH);
        root.add(top, BorderLayout.NORTH);

        UiTheme.styleTable(table);
        table.setRowSorter(sorter);
        table.getColumnModel().removeColumn(table.getColumnModel().getColumn(8));
        table.getColumnModel().removeColumn(table.getColumnModel().getColumn(7));
        root.add(new JScrollPane(table), BorderLayout.CENTER);
        JPanel actions = new JPanel();
        actions.setOpaque(false);
        if (!studentView) {
            javax.swing.JButton record = UiTheme.createButton(
                    "Record Attendance", UiTheme.SUCCESS);
            javax.swing.JButton correct = UiTheme.createButton(
                    "Correct Selected", UiTheme.PRIMARY);
            UiTheme.setActionButtonSize(record);
            UiTheme.setActionButtonSize(correct);
            actions.add(record);
            actions.add(correct);
            record.addActionListener(event -> recordAttendance());
            correct.addActionListener(event -> correctSelected());
        }
        javax.swing.JButton close = UiTheme.createButton("Close", UiTheme.MUTED);
        UiTheme.setActionButtonSize(close);
        actions.add(close);
        close.addActionListener(event -> dispose());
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
        selectedDate.getDocument().addDocumentListener(
                new javax.swing.event.DocumentListener() {
                    @Override
                    public void insertUpdate(javax.swing.event.DocumentEvent event) { reload(); }
                    @Override
                    public void removeUpdate(javax.swing.event.DocumentEvent event) { reload(); }
                    @Override
                    public void changedUpdate(javax.swing.event.DocumentEvent event) { reload(); }
                });
        status.addActionListener(event -> filter());
        period.addActionListener(event -> {
            selectedDate.setEnabled("Specific date".equals(period.getSelectedItem()));
            reload();
        });
        classFilter.addActionListener(event -> reload());
        studentFilter.addActionListener(event -> reload());
    }

    private void recordAttendance() {
        JComboBox<ComboItem> classes = new JComboBox<>();
        for (ComboItem option : lookups.getScheduledClassOptions()) {
            ClassSchedule schedule = lookups.getClassSchedule(option.getId());
            if (schedule != null
                    && !ClassSchedule.CANCELLED.equals(schedule.getStatus())) {
                classes.addItem(option);
            }
        }
        if (classes.getItemCount() == 0) {
            JOptionPane.showMessageDialog(this,
                    "There are no scheduled classes available for attendance.",
                    "Attendance", JOptionPane.INFORMATION_MESSAGE);
            return;
        }

        JComboBox<ComboItem> students = new JComboBox<>();
        JComboBox<String> attendanceStatus = new JComboBox<>(
                new String[]{"Present", "Late", "Absent"});
        JLabel classDetails = new JLabel();
        Runnable refreshStudents = () -> {
            students.removeAllItems();
            ComboItem selectedClass = (ComboItem) classes.getSelectedItem();
            if (selectedClass == null) {
                classDetails.setText("Select a class.");
                return;
            }
            ClassSchedule schedule = lookups.getClassSchedule(selectedClass.getId());
            if (schedule != null) {
                String instructorName = schedule.getInstructorId().isEmpty()
                        ? "Instructor not assigned"
                        : lookups.getInstructorName(schedule.getInstructorId());
                classDetails.setText(schedule.getClassName() + " | "
                        + lookups.getDiscipline(schedule.getClassName()) + " | "
                        + instructorName + " | "
                        + schedule.getDate() + " | " + schedule.getStartTime());
            }
            for (ComboItem student : lookups.getBookedStudentOptions(
                    selectedClass.getId())) {
                students.addItem(new ComboItem(student.getId(),
                        lookups.getStudentName(student.getId())));
            }
        };
        classes.addActionListener(event -> refreshStudents.run());
        refreshStudents.run();

        JPanel form = new JPanel(new GridLayout(0, 2, 8, 8));
        form.add(new JLabel("Scheduled class"));
        form.add(classes);
        form.add(new JLabel("Class details"));
        form.add(classDetails);
        form.add(new JLabel("Booked student"));
        form.add(students);
        form.add(new JLabel("Attendance status"));
        form.add(attendanceStatus);
        if (JOptionPane.showConfirmDialog(this, form, "Record Attendance",
                JOptionPane.OK_CANCEL_OPTION, JOptionPane.PLAIN_MESSAGE)
                != JOptionPane.OK_OPTION) {
            return;
        }
        ComboItem selectedClass = (ComboItem) classes.getSelectedItem();
        ComboItem selectedStudent = (ComboItem) students.getSelectedItem();
        ClassSchedule schedule = selectedClass == null ? null
                : lookups.getClassSchedule(selectedClass.getId());
        if (schedule == null || selectedStudent == null) {
            JOptionPane.showMessageDialog(this,
                    "Select a class with a student who has an active booking.",
                    "Attendance", JOptionPane.WARNING_MESSAGE);
            return;
        }
        if (!attendanceService.recordAttendance(session, selectedStudent.getId(),
                schedule.getClassId(), schedule.getDate().toString(),
                String.valueOf(attendanceStatus.getSelectedItem()))) {
            JOptionPane.showMessageDialog(this,
                    "Attendance could not be saved. Check the booking and ensure "
                            + "this student does not already have a record for the session.",
                    "Attendance", JOptionPane.ERROR_MESSAGE);
            return;
        }
        JOptionPane.showMessageDialog(this, "Attendance recorded.",
                "Attendance", JOptionPane.INFORMATION_MESSAGE);
        reload();
    }

    private void reload() {
        model.setRowCount(0);
        LocalDate[] dates;
        try {
            dates = selectedDateRange();
        } catch (DateTimeParseException ex) {
            filter();
            summary.setText("Enter the specific date as yyyy-MM-dd.");
            return;
        }
        ComboItem selectedClass = (ComboItem) classFilter.getSelectedItem();
        ComboItem selectedStudent = (ComboItem) studentFilter.getSelectedItem();
        String classId = selectedClass == null ? "" : selectedClass.getId();
        String selectedStudentId = studentView ? studentId
                : selectedStudent == null ? "" : selectedStudent.getId();
        List<Attendance> entries;
        try {
            entries = attendanceService.getAttendance(
                    session, selectedStudentId, classId, dates[0], dates[1]);
        } catch (IllegalArgumentException ex) {
            entries = java.util.Collections.emptyList();
        }
        for (Attendance entry : entries) {
            String studentName = lookups.getStudentName(entry.getStudentId());
            ClassSchedule schedule = entry.getClassId().isEmpty()
                    ? null : lookups.getClassSchedule(entry.getClassId());
            String className = schedule == null
                    ? "Legacy / unresolved" : schedule.getClassName();
            String discipline = schedule == null ? "—"
                    : lookups.getDiscipline(schedule.getClassName());
            String instructorName = schedule == null
                    || schedule.getInstructorId().isEmpty() ? "—"
                    : lookups.getInstructorName(schedule.getInstructorId());
            String time = schedule == null ? "—"
                    : schedule.getStartTime().toString();
            model.addRow(new Object[]{studentName, className, discipline,
                instructorName, entry.getDate(), time, entry.getStatus(),
                entry.getStudentId(), entry.getClassId()});
        }
        filter();
    }

    private LocalDate[] selectedDateRange() {
        String selectedPeriod = (String) period.getSelectedItem();
        LocalDate today = LocalDate.now();
        if ("This week".equals(selectedPeriod)) {
            LocalDate monday = today.with(DayOfWeek.MONDAY);
            return new LocalDate[]{monday, monday.plusDays(6)};
        }
        if ("This month".equals(selectedPeriod)) {
            YearMonth month = YearMonth.now();
            return new LocalDate[]{month.atDay(1), month.atEndOfMonth()};
        }
        if ("Specific date".equals(selectedPeriod)) {
            LocalDate date = LocalDate.parse(selectedDate.getText().trim());
            return new LocalDate[]{date, date};
        }
        return new LocalDate[]{null, null};
    }

    private void filter() {
        List<RowFilter<Object, Object>> filters = new ArrayList<>();
        String query = search.getText().trim();
        if (!query.isEmpty()) {
            filters.add(RowFilter.regexFilter("(?i)"
                    + java.util.regex.Pattern.quote(query), 0, 1, 2, 3, 4, 5, 6));
        }
        String selectedStatus = (String) status.getSelectedItem();
        if (selectedStatus != null && !"All statuses".equals(selectedStatus)) {
            filters.add(RowFilter.regexFilter("^"
                    + java.util.regex.Pattern.quote(selectedStatus) + "$", 6));
        }
        sorter.setRowFilter(filters.isEmpty() ? null : RowFilter.andFilter(filters));
        updateSummary();
    }

    private void updateSummary() {
        int visible = sorter.getViewRowCount();
        int attended = 0;
        int late = 0;
        int absent = 0;
        for (int viewRow = 0; viewRow < visible; viewRow++) {
            int row = table.convertRowIndexToModel(viewRow);
            String value = String.valueOf(model.getValueAt(row, 6));
            if ("Present".equalsIgnoreCase(value)) {
                attended++;
            } else if ("Late".equalsIgnoreCase(value)) {
                attended++;
                late++;
            } else if ("Absent".equalsIgnoreCase(value)) {
                absent++;
            }
        }
        if (studentView) {
            summary.setText(String.format(java.util.Locale.ROOT,
                    "This week: %.1f%%  |  This month: %.1f%%  |  Visible records: %d",
                    attendanceService.weeklyPercentage(
                            session, studentId, LocalDate.now()),
                    attendanceService.monthlyPercentage(
                            session, studentId, YearMonth.now()),
                    visible));
        } else {
            double percentage = visible == 0 ? 0 : attended * 100.0 / visible;
            summary.setText(String.format(java.util.Locale.ROOT,
                    "Filtered: %d records  |  Present / Late: %d / %d  |  Absent: %d  |  Attendance: %.1f%%",
                    visible, attended - late, late, absent, percentage));
        }
    }

    private void correctSelected() {
        int selected = table.getSelectedRow();
        if (selected < 0) {
            JOptionPane.showMessageDialog(this, "Select an attendance record first.",
                    "Attendance", JOptionPane.WARNING_MESSAGE);
            return;
        }
        int row = table.convertRowIndexToModel(selected);
        String student = String.valueOf(model.getValueAt(row, 7));
        String classId = String.valueOf(model.getValueAt(row, 8));
        String date = String.valueOf(model.getValueAt(row, 4));
        if (classId.isEmpty()) {
            JOptionPane.showMessageDialog(this,
                    "This legacy record has no class/session link and cannot be corrected here.",
                    "Attendance", JOptionPane.WARNING_MESSAGE);
            return;
        }
        String current = String.valueOf(model.getValueAt(row, 6));
        Object choice = JOptionPane.showInputDialog(this,
                "Choose the corrected status:", "Correct Attendance",
                JOptionPane.QUESTION_MESSAGE, null,
                new String[]{"Present", "Absent", "Late"}, current);
        if (choice == null) {
            return;
        }
        if (attendanceService.correctAttendance(session, student, classId, date,
                String.valueOf(choice))) {
            reload();
        } else {
            JOptionPane.showMessageDialog(this,
                    "The attendance record could not be corrected.",
                    "Attendance", JOptionPane.ERROR_MESSAGE);
        }
    }
}
