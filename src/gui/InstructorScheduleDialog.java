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
import javax.swing.JTextField;
import javax.swing.RowFilter;
import javax.swing.table.DefaultTableModel;
import javax.swing.table.TableRowSorter;
import model.ClassSchedule;
import service.ClassCatalogue;
import service.IdGenerator;
import service.InstructorService;
import service.DropdownService;

public final class InstructorScheduleDialog extends JDialog {

    private static final DateTimeFormatter DATE_LABEL =
            DateTimeFormatter.ofPattern("EEE, d MMM yyyy");
    private final InstructorService service;
    private final DefaultTableModel tableModel = new DefaultTableModel(
            new Object[]{"Class ID", "Class", "Date", "Start", "End",
                "Instructor", "Status"}, 0) {
        @Override
        public boolean isCellEditable(int row, int column) {
            return false;
        }
    };
    private final JTable table = new JTable(tableModel);
    private final TableRowSorter<DefaultTableModel> sorter =
            new TableRowSorter<>(tableModel);
    private final JTextField search = new JTextField();
    private final JComboBox<String> statusFilter = new JComboBox<>(
            new String[]{"Scheduled"});

    public InstructorScheduleDialog(JFrame owner, InstructorService service) {
        super(owner, "Manage Class Schedules", true);
        this.service = service;
        setDefaultCloseOperation(DISPOSE_ON_CLOSE);
        setSize(980, 560);
        setMinimumSize(new Dimension(820, 460));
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
                "Search, reschedule, complete or cancel your classes"),
                BorderLayout.NORTH);

        JPanel filters = new JPanel(new BorderLayout(8, 8));
        filters.setOpaque(false);
        UiTheme.styleField(search);
        filters.add(search, BorderLayout.CENTER);
        filters.add(statusFilter, BorderLayout.EAST);
        top.add(filters, BorderLayout.SOUTH);
        root.add(top, BorderLayout.NORTH);
        UiTheme.styleTable(table);
        table.setRowSorter(sorter);
        table.getColumnModel().removeColumn(
                table.getColumnModel().getColumn(0));
        root.add(new JScrollPane(table), BorderLayout.CENTER);

        JPanel actions = new JPanel();
        actions.setOpaque(false);
        javax.swing.JButton add = UiTheme.createButton("Add Schedule", UiTheme.PRIMARY);
        javax.swing.JButton edit = UiTheme.createButton("Edit / Reschedule", UiTheme.PRIMARY);
        javax.swing.JButton complete = UiTheme.createButton("Mark Completed", UiTheme.SUCCESS);
        javax.swing.JButton cancel = UiTheme.createButton("Cancel Schedule", UiTheme.DANGER);
        javax.swing.JButton close = UiTheme.createButton("Close", UiTheme.MUTED);
        actions.add(add);
        actions.add(edit);
        actions.add(complete);
        actions.add(cancel);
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
        statusFilter.addActionListener(event -> filter());
        add.addActionListener(event -> {
            if (showEditor(null)) {
                reload();
            }
        });
        edit.addActionListener(event -> {
            ClassSchedule selected = selectedSchedule();
            if (selected == null) {
                warn("Select a schedule first.");
            } else if (showEditor(selected)) {
                reload();
            }
        });
        complete.addActionListener(event -> updateStatus(ClassSchedule.COMPLETED));
        cancel.addActionListener(event -> {
            ClassSchedule selected = selectedSchedule();
            if (selected != null && JOptionPane.showConfirmDialog(this,
                    "Cancel " + selected.getClassId() + " - "
                            + selected.getClassName() + "?",
                    "Confirm Cancellation", JOptionPane.YES_NO_OPTION)
                    == JOptionPane.YES_OPTION) {
                updateStatus(ClassSchedule.CANCELLED);
            }
        });
        close.addActionListener(event -> dispose());
    }

    private boolean showEditor(ClassSchedule existing) {
        JComboBox<String> className = new JComboBox<>(
                ClassCatalogue.getClassNames().toArray(new String[0]));
        JComboBox<ComboItem> date = new JComboBox<>();
        JComboBox<LocalTime> time = new JComboBox<>();
        JComboBox<Integer> duration = new JComboBox<>(
                new Integer[]{30, 60, 90, 120});
        duration.setSelectedItem(existing == null ? 60
                : existing.getDurationMinutes());
        JTextField id = new JTextField();
        id.setEditable(false);
        UiTheme.styleField(id);
        if (existing == null) {
            try {
                id.setText(IdGenerator.nextId("CLS"));
            } catch (IllegalStateException ex) {
                warn("Could not generate a class ID: " + ex.getMessage());
                return false;
            }
        } else {
            id.setText(existing.getClassId());
            className.setSelectedItem(existing.getClassName());
            duration.setSelectedItem(existing.getDurationMinutes());
        }
        if (existing != null && (existing.getDate().isBefore(LocalDate.now())
                || existing.getDate().isAfter(LocalDate.now().plusDays(7)))) {
            warn("Only schedules within the next seven days can be changed.");
            return false;
        }
        for (int offset = 0; offset <= 7; offset++) {
            LocalDate value = LocalDate.now().plusDays(offset);
            date.addItem(new ComboItem(value.toString(),
                    DATE_LABEL.format(value) + " (" + value + ")"));
        }
        if (existing != null) {
            date.setSelectedIndex((int) java.time.temporal.ChronoUnit.DAYS
                    .between(LocalDate.now(), existing.getDate()));
        }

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
                    selectedClassName, selectedDuration,
                    existing == null ? null : existing.getClassId())) {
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
        loadTimes.run();
        if (existing != null) {
            time.setSelectedItem(existing.getStartTime());
        }
        JPanel form = new JPanel(new GridLayout(0, 2, 10, 8));
        form.setBorder(BorderFactory.createEmptyBorder(10, 12, 10, 12));
        form.add(new JLabel("Generated class ID"));
        form.add(id);
        form.add(new JLabel("Class catalogue"));
        form.add(className);
        form.add(new JLabel("Date"));
        form.add(date);
        form.add(new JLabel("Start time"));
        form.add(time);
        form.add(new JLabel("Duration (minutes)"));
        form.add(duration);
        form.add(new JLabel("Instructor"));
        DropdownService lookups = new DropdownService();
        form.add(new JLabel(service.getInstructorId().isEmpty()
                ? "Signed-in instructor"
                : lookups.getInstructorName(service.getInstructorId())));
        form.add(new JLabel("Specialization"));
        form.add(new JLabel(service.getInstructorId().isEmpty()
                ? "Not specified"
                : lookups.getInstructorSpecialisation(
                        service.getInstructorId())));

        while (true) {
            int result = JOptionPane.showConfirmDialog(this, form,
                    existing == null ? "Create Schedule" : "Update / Reschedule",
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
            boolean saved = existing == null
                    ? service.createSchedule(id.getText(),
                            (String) className.getSelectedItem(), selectedDay,
                            selectedTime, (Integer) duration.getSelectedItem())
                    : service.updateSchedule(existing.getClassId(),
                            (String) className.getSelectedItem(), selectedDay,
                            selectedTime, (Integer) duration.getSelectedItem());
            if (saved) {
                return true;
            }
            warn("Schedule is invalid, overlaps another class, or changed while editing.");
            if (existing == null) {
                try {
                    id.setText(IdGenerator.nextId("CLS"));
                } catch (IllegalStateException ex) {
                    return false;
                }
            }
        }
    }

    private void updateStatus(String status) {
        ClassSchedule selected = selectedSchedule();
        if (selected == null) {
            warn("Select a schedule first.");
            return;
        }
        boolean updated = ClassSchedule.COMPLETED.equals(status)
                ? service.completeSchedule(selected.getClassId())
                : service.cancelSchedule(selected.getClassId());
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
        List<ClassSchedule> schedules = service.searchSchedules("", "Scheduled");
        DropdownService lookups = new DropdownService();
        for (ClassSchedule schedule : schedules) {
            tableModel.addRow(new Object[]{schedule.getClassId(),
                schedule.getClassName(), schedule.getDate(),
                schedule.getStartTime(), schedule.getEndTime(),
                schedule.getInstructorId().isEmpty() ? "Not assigned"
                        : lookups.getInstructorName(schedule.getInstructorId()),
                schedule.getStatus()});
        }
        filter();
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
            filters.add(RowFilter.regexFilter("^" + status + "$", 6));
        }
        sorter.setRowFilter(filters.isEmpty() ? null : RowFilter.andFilter(filters));
    }

    private void warn(String message) {
        JOptionPane.showMessageDialog(this, message, "Class Schedules",
                JOptionPane.WARNING_MESSAGE);
    }
}
