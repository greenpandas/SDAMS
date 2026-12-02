package gui;

import java.awt.BorderLayout;
import java.awt.Dimension;
import java.awt.GridBagConstraints;
import java.awt.GridBagLayout;
import java.awt.GridLayout;
import java.awt.Insets;
import java.time.LocalDate;
import java.time.LocalTime;
import java.time.format.DateTimeFormatter;
import java.util.Locale;
import javax.swing.BorderFactory;
import javax.swing.DefaultListCellRenderer;
import javax.swing.JComboBox;
import javax.swing.JDialog;
import javax.swing.JFrame;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JTextField;
import model.ClassSchedule;
import service.ClassCatalogue;
import service.DropdownService;
import service.IdGenerator;
import service.InstructorService;

public final class InstructorScheduleCreateDialog extends JDialog {

    private static final DateTimeFormatter DATE_LABEL =
            DateTimeFormatter.ofPattern("EEEE, d MMM yyyy", Locale.ENGLISH);
    private static final DateTimeFormatter TIME_LABEL =
            DateTimeFormatter.ofPattern("h:mm a", Locale.ENGLISH);

    private final InstructorService service;
    private final Runnable onSaved;
    private final JTextField classId = new JTextField();
    private final JTextField instructorId = new JTextField();
    private final JTextField instructorName = new JTextField();
    private final JComboBox<String> discipline = new JComboBox<>(
            ClassCatalogue.getDisciplines().toArray(new String[0]));
    private final JComboBox<String> className = new JComboBox<>();
    private final JComboBox<ComboItem> date = new JComboBox<>();
    private final JComboBox<LocalTime> startTime = new JComboBox<>();
    private final JComboBox<Integer> duration = new JComboBox<>(
            new Integer[]{30, 60, 90, 120});
    private final JTextField capacity = new JTextField("20");
    private final JTextField location = new JTextField("Main Training Hall");
    private final JLabel availability = new JLabel();

    public InstructorScheduleCreateDialog(JFrame owner, InstructorService service,
            Runnable onSaved) {
        super(owner, "Create Class Schedule", true);
        this.service = service;
        this.onSaved = onSaved;
        setDefaultCloseOperation(DISPOSE_ON_CLOSE);
        setSize(780, 700);
        setMinimumSize(new Dimension(700, 650));
        setLocationRelativeTo(owner);
        build();
        resetEditableFields();
        refreshId();
    }

    private void build() {
        JPanel root = new JPanel(new BorderLayout(12, 12));
        root.setBorder(BorderFactory.createEmptyBorder(18, 18, 18, 18));
        root.setBackground(UiTheme.CONTENT);
        root.add(UiTheme.createHeader("Create Schedule",
                "Create a new class session for your students"), BorderLayout.NORTH);

        JPanel form = new JPanel(new GridBagLayout());
        form.setBackground(UiTheme.CARD);
        form.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(UiTheme.BORDER),
                BorderFactory.createEmptyBorder(18, 18, 18, 18)));
        styleReadOnly(classId);
        styleReadOnly(instructorId);
        styleReadOnly(instructorName);
        UiTheme.styleField(capacity);
        UiTheme.styleField(location);
        date.setRenderer(new DefaultListCellRenderer() {
            @Override
            public java.awt.Component getListCellRendererComponent(
                    javax.swing.JList<?> list, Object value, int index,
                    boolean selected, boolean focused) {
                return super.getListCellRendererComponent(list,
                        value == null ? "" : value.toString(),
                        index, selected, focused);
            }
        });
        startTime.setRenderer(new DefaultListCellRenderer() {
            @Override
            public java.awt.Component getListCellRendererComponent(
                    javax.swing.JList<?> list, Object value, int index,
                    boolean selected, boolean focused) {
                String display = value instanceof LocalTime
                        ? TIME_LABEL.format((LocalTime) value) : "";
                return super.getListCellRendererComponent(list, display,
                        index, selected, focused);
            }
        });

        int row = 0;
        addField(form, "Generated Class ID", classId, row++);
        addField(form, "Instructor ID", instructorId, row++);
        addField(form, "Instructor name", instructorName, row++);
        addField(form, "Discipline", discipline, row++);
        addField(form, "Class name", className, row++);
        addField(form, "Date", date, row++);
        addField(form, "Start time", startTime, row++);
        addField(form, "Duration (minutes)", duration, row++);
        addField(form, "Capacity", capacity, row++);
        addField(form, "Training room", location, row++);
        JPanel availabilityRow = new JPanel(new BorderLayout());
        availabilityRow.setOpaque(false);
        availabilityRow.add(availability, BorderLayout.CENTER);
        addField(form, "Available times", availabilityRow, row);

        JPanel buttons = new JPanel(new GridLayout(1, 3, 10, 0));
        buttons.setOpaque(false);
        buttons.setPreferredSize(new Dimension(0, 48));
        javax.swing.JButton create = UiTheme.createPrimaryButton("Create Schedule");
        javax.swing.JButton clear = UiTheme.createSecondaryButton("Clear");
        javax.swing.JButton cancel = UiTheme.createSecondaryButton("Cancel");
        buttons.add(create);
        buttons.add(clear);
        buttons.add(cancel);
        root.add(form, BorderLayout.CENTER);
        root.add(buttons, BorderLayout.SOUTH);
        setContentPane(root);

        discipline.addActionListener(event -> refreshClassOptions());
        className.addActionListener(event -> refreshTimes());
        date.addActionListener(event -> refreshTimes());
        duration.addActionListener(event -> refreshTimes());
        create.addActionListener(event -> createSchedule());
        clear.addActionListener(event -> resetEditableFields());
        cancel.addActionListener(event -> dispose());
    }

    private void addField(JPanel panel, String text, java.awt.Component field,
            int row) {
        JLabel label = UiTheme.createFieldLabel(text);
        if (field instanceof javax.swing.JComponent) {
            label.setLabelFor((javax.swing.JComponent) field);
        }
        GridBagConstraints labelConstraints = new GridBagConstraints();
        labelConstraints.gridx = 0;
        labelConstraints.gridy = row;
        labelConstraints.anchor = GridBagConstraints.WEST;
        labelConstraints.insets = new Insets(5, 4, 5, 12);
        panel.add(label, labelConstraints);

        GridBagConstraints fieldConstraints = new GridBagConstraints();
        fieldConstraints.gridx = 1;
        fieldConstraints.gridy = row;
        fieldConstraints.weightx = 1;
        fieldConstraints.fill = GridBagConstraints.HORIZONTAL;
        fieldConstraints.insets = new Insets(5, 4, 5, 4);
        panel.add(field, fieldConstraints);
    }

    private void styleReadOnly(JTextField field) {
        UiTheme.styleField(field);
        field.setEditable(false);
    }

    private void resetEditableFields() {
        discipline.setSelectedIndex(0);
        className.removeAllItems();
        populateClassNames();
        date.removeAllItems();
        for (int offset = 0; offset <= 7; offset++) {
            LocalDate value = LocalDate.now().plusDays(offset);
            date.addItem(new ComboItem(value.toString(), DATE_LABEL.format(value)));
        }
        date.setSelectedIndex(0);
        duration.setSelectedItem(60);
        capacity.setText("20");
        location.setText("Main Training Hall");
        refreshTimes();
    }

    private void populateClassNames() {
        for (String value : ClassCatalogue.getClassNames(
                (String) discipline.getSelectedItem())) {
            className.addItem(value);
        }
    }

    private void refreshClassOptions() {
        className.removeAllItems();
        populateClassNames();
        refreshTimes();
    }

    private void refreshTimes() {
        ComboItem selectedDate = (ComboItem) date.getSelectedItem();
        String selectedClass = (String) className.getSelectedItem();
        Integer selectedDuration = (Integer) duration.getSelectedItem();
        startTime.removeAllItems();
        if (selectedDate == null || selectedClass == null
                || selectedDuration == null) {
            availability.setText("Select a class and date.");
            return;
        }
        LocalDate day = LocalDate.parse(selectedDate.getId());
        for (LocalTime slot : service.getAvailableSlots(day, selectedClass,
                selectedDuration, null)) {
            startTime.addItem(slot);
        }
        availability.setText(startTime.getItemCount() == 0
                ? (day.equals(LocalDate.now())
                        ? "No additional schedule slots are available today."
                        : "No available times for this class, date and duration.")
                : startTime.getItemCount() + " available 30-minute start slots");
    }

    private void createSchedule() {
        ComboItem selectedDate = (ComboItem) date.getSelectedItem();
        LocalTime time = (LocalTime) startTime.getSelectedItem();
        int selectedCapacity;
        try {
            selectedCapacity = Integer.parseInt(capacity.getText().trim());
        } catch (NumberFormatException ex) {
            warn("Capacity must be a positive whole number.");
            return;
        }
        if (selectedCapacity <= 0) {
            warn("Capacity must be a positive whole number.");
            return;
        }
        if (selectedDate == null || time == null) {
            warn("Select an available date and start time.");
            return;
        }
        String id = classId.getText().trim();
        boolean saved;
        try {
            saved = service.createSchedule(id,
                    (String) className.getSelectedItem(),
                    LocalDate.parse(selectedDate.getId()), time,
                    (Integer) duration.getSelectedItem(), selectedCapacity,
                    location.getText().trim());
        } catch (IllegalStateException | IllegalArgumentException ex) {
            warn("Schedule could not be saved: " + ex.getMessage());
            return;
        }
        if (!saved) {
            warn("The schedule is invalid, conflicts with another class, or could not be saved.");
            refreshTimes();
            return;
        }
        JOptionPane.showMessageDialog(this, "Schedule created successfully.",
                "Create Schedule", JOptionPane.INFORMATION_MESSAGE);
        onSaved.run();
        refreshId();
        resetEditableFields();
    }

    private void refreshId() {
        try {
            classId.setText(IdGenerator.nextId("CLS"));
        } catch (IllegalStateException ex) {
            classId.setText("");
            warn("Could not generate a class ID: " + ex.getMessage());
        }
        instructorId.setText(service.getInstructorId());
        instructorName.setText(service.getInstructorId().isEmpty()
                ? "Not available"
                : new DropdownService().getInstructorName(service.getInstructorId()));
    }

    private void warn(String message) {
        JOptionPane.showMessageDialog(this, message, "Create Schedule",
                JOptionPane.WARNING_MESSAGE);
    }
}
