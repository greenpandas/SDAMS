package gui;

import java.awt.BorderLayout;
import java.awt.Dimension;
import java.awt.GridLayout;
import java.time.LocalDate;
import java.time.LocalTime;
import java.time.format.DateTimeFormatter;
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
import javax.swing.JTextArea;
import javax.swing.JTextField;
import javax.swing.RowFilter;
import javax.swing.table.DefaultTableModel;
import javax.swing.table.TableRowSorter;
import model.ClassSchedule;
import service.ClassCatalogue;
import service.InstructorService;
import service.DropdownService;

public final class InstructorScheduleDialog extends JDialog {

    private static final DateTimeFormatter DATE_LABEL =
            DateTimeFormatter.ofPattern("EEE, d MMM yyyy");
    private final InstructorService service;
    private final DefaultTableModel tableModel = new DefaultTableModel(
            new Object[]{"Class ID", "Class Name", "Discipline", "Instructor",
                "Date", "Start Time", "End Time", "Capacity", "Location",
                "Status"}, 0) {
        @Override
        public boolean isCellEditable(int row, int column) {
            return false;
        }
    };
    private final JTable table = new JTable(tableModel);
    private final TableRowSorter<DefaultTableModel> sorter =
            new TableRowSorter<>(tableModel);
    private final JTextField search = new JTextField();
    private final JLabel resultCount = new JLabel();
    private final JComboBox<String> statusFilter = new JComboBox<>(
            new String[]{"All statuses", "Scheduled", "Cancelled", "Completed"});
    private final JComboBox<String> disciplineFilter = new JComboBox<>();
    private final JComboBox<ComboItem> dateFilter = new JComboBox<>();
    private final JTextArea details = new JTextArea();

    public InstructorScheduleDialog(JFrame owner, InstructorService service) {
        super(owner, "Manage Class Schedules", true);
        this.service = service;
        setDefaultCloseOperation(DISPOSE_ON_CLOSE);
        setSize(1120, 680);
        setMinimumSize(new Dimension(900, 560));
        setLocationRelativeTo(owner);
        build();
        reload();
    }

    private void build() {
        JPanel root = new JPanel(new BorderLayout(12, 12));
        root.setBorder(BorderFactory.createEmptyBorder(18, 18, 18, 18));
        root.setBackground(UiTheme.CONTENT);
        JPanel top = new JPanel(new BorderLayout());
        top.setOpaque(false);
        top.add(UiTheme.createHeader("Class Schedules",
                "View and manage your schedules"),
                BorderLayout.NORTH);

        JPanel filters = new JPanel(new GridLayout(2, 3, 8, 8));
        filters.setOpaque(false);
        UiTheme.styleField(search);
        resultCount.setForeground(UiTheme.MUTED);
        filters.add(UiTheme.createFieldLabel("Search schedules"));
        filters.add(search);
        filters.add(resultCount);
        filters.add(disciplineFilter);
        filters.add(dateFilter);
        filters.add(statusFilter);
        JPanel filterPanel = new JPanel(new BorderLayout(0, 8));
        filterPanel.setOpaque(false);
        filterPanel.setBorder(BorderFactory.createEmptyBorder(8, 0, 0, 0));
        filterPanel.add(filters, BorderLayout.CENTER);
        top.add(filterPanel, BorderLayout.SOUTH);
        root.add(top, BorderLayout.NORTH);
        UiTheme.styleTable(table);
        table.setRowSorter(sorter);
        table.getColumnModel().removeColumn(
                table.getColumnModel().getColumn(0));
        table.setSelectionMode(javax.swing.ListSelectionModel.SINGLE_SELECTION);
        details.setEditable(false);
        details.setLineWrap(true);
        details.setWrapStyleWord(true);
        details.setFont(UiTheme.SEGOU_UI);
        details.setForeground(UiTheme.TEXT);
        details.setBackground(UiTheme.CARD);
        details.setBorder(BorderFactory.createEmptyBorder(12, 14, 12, 14));
        details.setText("Select a schedule to view its details.");
        JPanel detailPanel = new JPanel(new BorderLayout());
        detailPanel.setBorder(BorderFactory.createTitledBorder("Schedule details"));
        detailPanel.add(new JScrollPane(details), BorderLayout.CENTER);
        javax.swing.JSplitPane split = new javax.swing.JSplitPane(
                javax.swing.JSplitPane.VERTICAL_SPLIT,
                new JScrollPane(table), detailPanel);
        split.setResizeWeight(0.72);
        root.add(split, BorderLayout.CENTER);

        JPanel actions = new JPanel(new java.awt.GridLayout(1, 4, 8, 0));
        actions.setOpaque(false);
        actions.setPreferredSize(new Dimension(0, 48));
        javax.swing.JButton edit = UiTheme.createUpdateButton("Update / Reschedule");
        javax.swing.JButton cancel = UiTheme.createDangerButton("Cancel Schedule");
        javax.swing.JButton clear = UiTheme.createSecondaryButton("Clear Selection");
        javax.swing.JButton close = UiTheme.createSecondaryButton("Back");
        actions.add(edit);
        actions.add(cancel);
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
        populateFilterOptions();
        statusFilter.addActionListener(event -> filter());
        disciplineFilter.addActionListener(event -> filter());
        dateFilter.addActionListener(event -> filter());
        edit.addActionListener(event -> {
            ClassSchedule selected = selectedSchedule();
            if (selected == null) {
                warn("Select a schedule first.");
            } else if (confirmActiveBookingImpact(selected, "modify")
                    && showEditor(selected)) {
                reload();
            }
        });
        cancel.addActionListener(event -> {
            ClassSchedule selected = selectedSchedule();
            if (selected != null && JOptionPane.showConfirmDialog(this,
                    cancellationPrompt(selected),
                    "Confirm Cancellation", JOptionPane.YES_NO_OPTION)
                    == JOptionPane.YES_OPTION) {
                updateStatus();
            }
        });
        clear.addActionListener(event -> {
            table.clearSelection();
            details.setText("Select a schedule to view its details.");
        });
        close.addActionListener(event -> dispose());
        table.getSelectionModel().addListSelectionListener(event -> {
            if (!event.getValueIsAdjusting()) {
                updateDetails();
            }
        });
    }

    private boolean showEditor(ClassSchedule existing) {
        JComboBox<String> discipline = new JComboBox<>(
                ClassCatalogue.getDisciplines().toArray(new String[0]));
        discipline.setSelectedItem(ClassCatalogue.getDiscipline(
                existing.getClassName()));
        JComboBox<String> className = new JComboBox<>(
                ClassCatalogue.getClassNames(
                        (String) discipline.getSelectedItem()).toArray(new String[0]));
        JComboBox<ComboItem> date = new JComboBox<>();
        JComboBox<LocalTime> time = new JComboBox<>();
        JComboBox<Integer> duration = new JComboBox<>(
                new Integer[]{30, 60, 90, 120});
        duration.setSelectedItem(existing.getDurationMinutes());
        JTextField id = new JTextField();
        JTextField capacity = new JTextField(
                Integer.toString(existing.getCapacity()));
        JTextField location = new JTextField(existing.getLocation());
        id.setEditable(false);
        UiTheme.styleField(id);
        UiTheme.styleField(capacity);
        UiTheme.styleField(location);
        id.setText(existing.getClassId());
        className.setSelectedItem(existing.getClassName());
        if (existing.getDate().isBefore(LocalDate.now())
                || existing.getDate().isAfter(LocalDate.now().plusDays(7))) {
            warn("Only schedules within the next seven days can be changed.");
            return false;
        }
        for (int offset = 0; offset <= 7; offset++) {
            LocalDate value = LocalDate.now().plusDays(offset);
            date.addItem(new ComboItem(value.toString(),
                    DATE_LABEL.format(value) + " (" + value + ")"));
        }
        date.setSelectedIndex((int) java.time.temporal.ChronoUnit.DAYS
                .between(LocalDate.now(), existing.getDate()));

        Runnable loadTimes = () -> {
            ComboItem selected = (ComboItem) date.getSelectedItem();
            if (selected == null) {
                return;
            }
            LocalDate selectedDate = LocalDate.parse(selected.getId());
            Object old = time.getSelectedItem();
            time.removeAllItems();
            String selectedClassName = (String) className.getSelectedItem();
            Integer selectedDuration = (Integer) duration.getSelectedItem();
            if (selectedClassName == null || selectedDuration == null) {
                return;
            }
            for (LocalTime slot : service.getAvailableSlots(selectedDate,
                    selectedClassName, selectedDuration, existing.getClassId())) {
                time.addItem(slot);
            }
            if (old instanceof LocalTime) {
                time.setSelectedItem(old);
            }
            if (time.getSelectedIndex() < 0 && time.getItemCount() > 0) {
                time.setSelectedIndex(0);
            }
        };
        date.addActionListener(event -> loadTimes.run());
        duration.addActionListener(event -> loadTimes.run());
        className.addActionListener(event -> loadTimes.run());
        discipline.addActionListener(event -> {
            className.removeAllItems();
            for (String value : ClassCatalogue.getClassNames(
                    (String) discipline.getSelectedItem())) {
                className.addItem(value);
            }
            loadTimes.run();
        });
        loadTimes.run();
        time.setSelectedItem(existing.getStartTime());
        JPanel form = new JPanel(new GridLayout(0, 2, 10, 8));
        form.setBorder(BorderFactory.createEmptyBorder(10, 12, 10, 12));
        form.add(new JLabel("Generated class ID"));
        form.add(id);
        form.add(new JLabel("Discipline"));
        form.add(discipline);
        form.add(new JLabel("Class name"));
        form.add(className);
        form.add(new JLabel("Date"));
        form.add(date);
        form.add(new JLabel("Start time"));
        form.add(time);
        form.add(new JLabel("Duration (minutes)"));
        form.add(duration);
        form.add(new JLabel("Capacity"));
        form.add(capacity);
        form.add(new JLabel("Training room"));
        form.add(location);
        form.add(new JLabel("Instructor"));
        DropdownService lookups = new DropdownService();
        form.add(new JLabel(lookups.getInstructorName(service.getInstructorId())
                + " (" + service.getInstructorId() + ")"));

        while (true) {
            int result = JOptionPane.showConfirmDialog(this, form,
                    "Update / Reschedule Schedule",
                    JOptionPane.OK_CANCEL_OPTION, JOptionPane.PLAIN_MESSAGE);
            if (result != JOptionPane.OK_OPTION) {
                return false;
            }
            ComboItem selectedDate = (ComboItem) date.getSelectedItem();
            LocalTime selectedTime = (LocalTime) time.getSelectedItem();
            if (selectedDate == null || selectedTime == null) {
                warn("No valid time slots remain for this date. Select another date.");
                return false;
            }
            LocalDate selectedDay = LocalDate.parse(selectedDate.getId());
            int selectedCapacity;
            try {
                selectedCapacity = Integer.parseInt(capacity.getText().trim());
            } catch (NumberFormatException ex) {
                warn("Capacity must be a positive whole number.");
                continue;
            }
            if (selectedCapacity <= 0 || location.getText().trim().isEmpty()
                    || location.getText().contains(",")) {
                warn("Enter a positive capacity and a valid training room.");
                continue;
            }
            boolean saved = service.updateSchedule(existing.getClassId(),
                    (String) className.getSelectedItem(), selectedDay,
                    selectedTime, (Integer) duration.getSelectedItem(),
                    selectedCapacity, location.getText().trim());
            if (saved) {
                return true;
            }
            warn("Schedule is invalid, overlaps another class, or changed while editing.");
        }
    }

    private void updateStatus() {
        ClassSchedule selected = selectedSchedule();
        if (selected == null) {
            warn("Select a schedule first.");
            return;
        }
        boolean updated = service.cancelSchedule(selected.getClassId());
        if (!updated) {
            warn("Only your currently scheduled classes can be changed.");
        }
        reload();
    }

    private ClassSchedule selectedSchedule() {
        int view = table.getSelectedRow();
        if (view < 0) {
            return null;
        }
        int modelRow = table.convertRowIndexToModel(view);
        String id = String.valueOf(tableModel.getValueAt(modelRow, 0));
        return service.getSchedule(id);
    }

    private void reload() {
        tableModel.setRowCount(0);
        List<ClassSchedule> schedules = service.listSchedules(
                service.getInstructorId());
        DropdownService lookups = new DropdownService();
        for (ClassSchedule schedule : schedules) {
            tableModel.addRow(new Object[]{schedule.getClassId(),
                schedule.getClassName(),
                ClassCatalogue.getDiscipline(schedule.getClassName()),
                schedule.getInstructorId().isEmpty() ? "Not assigned"
                        : lookups.getInstructorName(schedule.getInstructorId()),
                schedule.getDate(), schedule.getStartTime(),
                schedule.getEndTime(), schedule.getCapacity(),
                schedule.getLocation(), schedule.getStatus()});
        }
        populateFilterOptions();
        filter();
    }

    private void populateFilterOptions() {
        String oldDiscipline = (String) disciplineFilter.getSelectedItem();
        disciplineFilter.removeAllItems();
        disciplineFilter.addItem("All disciplines");
        for (String value : ClassCatalogue.getDisciplines()) {
            disciplineFilter.addItem(value);
        }
        if (oldDiscipline != null) {
            disciplineFilter.setSelectedItem(oldDiscipline);
        }

        String oldDate = dateFilter.getSelectedItem() instanceof ComboItem
                ? ((ComboItem) dateFilter.getSelectedItem()).getId() : "";
        dateFilter.removeAllItems();
        dateFilter.addItem(new ComboItem("", "All dates"));
        java.util.Set<LocalDate> dates = new java.util.TreeSet<>();
        for (ClassSchedule schedule : service.listSchedules(
                service.getInstructorId())) {
            dates.add(schedule.getDate());
        }
        for (LocalDate day : dates) {
            dateFilter.addItem(new ComboItem(day.toString(),
                    DATE_LABEL.format(day)));
        }
        dateFilter.setSelectedIndex(0);
        if (!oldDate.isEmpty()) {
            for (int i = 1; i < dateFilter.getItemCount(); i++) {
                if (oldDate.equals(dateFilter.getItemAt(i).getId())) {
                    dateFilter.setSelectedIndex(i);
                    break;
                }
            }
        }
    }

    private void filter() {
        java.util.List<RowFilter<Object, Object>> filters = new java.util.ArrayList<>();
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
        String discipline = (String) disciplineFilter.getSelectedItem();
        if (discipline != null && !"All disciplines".equals(discipline)) {
            filters.add(RowFilter.regexFilter("^"
                    + java.util.regex.Pattern.quote(discipline) + "$", 2));
        }
        ComboItem selectedDate = (ComboItem) dateFilter.getSelectedItem();
        if (selectedDate != null && !selectedDate.getId().isEmpty()) {
            filters.add(RowFilter.regexFilter("^"
                    + java.util.regex.Pattern.quote(selectedDate.getId()) + "$", 4));
        }
        sorter.setRowFilter(filters.isEmpty() ? null : RowFilter.andFilter(filters));
        int matches = table.getRowCount();
        resultCount.setText(matches == 0 ? "No matching records found"
                : matches + " schedule" + (matches == 1 ? "" : "s"));
        if (matches > 0) {
            table.setRowSelectionInterval(0, 0);
            table.scrollRectToVisible(table.getCellRect(0, 0, true));
        } else {
            table.clearSelection();
            details.setText("No matching schedules.");
        }
    }

    private void updateDetails() {
        ClassSchedule selected = selectedSchedule();
        if (selected == null) {
            details.setText("Select a schedule to view its details.");
            return;
        }
        DropdownService lookups = new DropdownService();
        String instructor = selected.getInstructorId().isEmpty()
                ? "Not assigned"
                : lookups.getInstructorName(selected.getInstructorId());
        details.setText("Class: " + selected.getClassName()
                + "\nDiscipline: "
                + ClassCatalogue.getDiscipline(selected.getClassName())
                + "\nInstructor: " + instructor
                + "\nDate: " + DATE_LABEL.format(selected.getDate())
                + "\nTime: " + selected.getStartTime() + " - "
                + selected.getEndTime()
                + "\nDuration: " + selected.getDurationMinutes() + " minutes"
                + "\nCapacity: " + selected.getCapacity()
                + "\nLocation: " + selected.getLocation()
                + "\nStatus: " + selected.getStatus());
        details.setCaretPosition(0);
    }

    private boolean confirmActiveBookingImpact(ClassSchedule schedule,
            String operation) {
        int activeBookings = service.getActiveBookingCount(schedule.getClassId());
        if (activeBookings == 0) {
            return true;
        }
        return JOptionPane.showConfirmDialog(this,
                "This schedule has " + activeBookings
                        + " active booking(s). " + operation
                        + " may affect enrolled students. Continue?",
                "Active Bookings", JOptionPane.YES_NO_OPTION,
                JOptionPane.WARNING_MESSAGE) == JOptionPane.YES_OPTION;
    }

    private String cancellationPrompt(ClassSchedule schedule) {
        int activeBookings = service.getActiveBookingCount(schedule.getClassId());
        return "Cancel " + schedule.getClassName() + " on "
                + DATE_LABEL.format(schedule.getDate()) + "?\n"
                + "This preserves the schedule as Cancelled."
                + (activeBookings == 0 ? ""
                        : "\n" + activeBookings
                        + " active booking(s) will be affected.");
    }

    private void warn(String message) {
        JOptionPane.showMessageDialog(this, message, "Class Schedules",
                JOptionPane.WARNING_MESSAGE);
    }
}
