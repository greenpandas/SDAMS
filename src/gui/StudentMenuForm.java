package gui;

import java.awt.BorderLayout;
import java.awt.Dimension;
import java.awt.GridLayout;
import java.io.BufferedReader;
import java.io.FileReader;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.Locale;
import javax.swing.BorderFactory;
import javax.swing.Box;
import javax.swing.BoxLayout;
import javax.swing.JComboBox;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTable;
import javax.swing.JTextField;
import javax.swing.table.DefaultTableModel;
import model.ClassSchedule;
import service.PaymentService;
import model.User;
import service.StudentService;
import service.BookingService;
import service.DropdownService;

public class StudentMenuForm extends javax.swing.JFrame {

    private static final DateTimeFormatter CLASS_DATE =
            DateTimeFormatter.ofPattern("EEEE, d MMM yyyy", Locale.ENGLISH);
    private static final DateTimeFormatter CLASS_TIME =
            DateTimeFormatter.ofPattern("h:mm a", Locale.ENGLISH);

    private final User currentStudent;

    public StudentMenuForm() {
        this(null);
    }

    public StudentMenuForm(User currentStudent) {
        this.currentStudent = currentStudent;
        UiTheme.applyDefaults();
        initComponents();
        setTitle("SDAMS - Student Dashboard");
        setSize(1180, 720);
        setMinimumSize(new Dimension(1000, 620));
        setLocationRelativeTo(null);
    }

    private void initComponents() {
        setDefaultCloseOperation(javax.swing.WindowConstants.EXIT_ON_CLOSE);
        JPanel root = new JPanel(new BorderLayout());
        JPanel sidebar = UiTheme.createSidebar("Student");
        JPanel navigation = new JPanel();
        navigation.setOpaque(false);
        navigation.setLayout(new BoxLayout(navigation, BoxLayout.Y_AXIS));
        navigation.setBorder(BorderFactory.createEmptyBorder(8, 12, 8, 12));

        javax.swing.JButton btnOverview = UiTheme.createNavigationButton("Overview");
        javax.swing.JButton btnClasses = UiTheme.createNavigationButton("Available Classes");
        javax.swing.JButton btnBook = UiTheme.createNavigationButton("Book a Class");
        javax.swing.JButton btnBookings = UiTheme.createNavigationButton("My Bookings");
        javax.swing.JButton btnCancelBooking =
                UiTheme.createNavigationButton("Cancel Booking");
        javax.swing.JButton btnPayments = UiTheme.createNavigationButton("Payments");
        javax.swing.JButton btnRating = UiTheme.createNavigationButton("Submit Rating");
        javax.swing.JButton btnAttendance = UiTheme.createNavigationButton("Attendance History");
        javax.swing.JButton btnLogout = UiTheme.createNavigationButton(
                "Logout", UiTheme.DANGER);
        navigation.add(btnOverview);
        navigation.add(Box.createRigidArea(new Dimension(0, 4)));
        navigation.add(btnClasses);
        navigation.add(Box.createRigidArea(new Dimension(0, 4)));
        navigation.add(btnBook);
        navigation.add(Box.createRigidArea(new Dimension(0, 4)));
        navigation.add(btnBookings);
        navigation.add(Box.createRigidArea(new Dimension(0, 4)));
        navigation.add(btnCancelBooking);
        navigation.add(Box.createRigidArea(new Dimension(0, 4)));
        navigation.add(btnPayments);
        navigation.add(Box.createRigidArea(new Dimension(0, 4)));
        navigation.add(btnRating);
        navigation.add(Box.createRigidArea(new Dimension(0, 4)));
        navigation.add(btnAttendance);
        sidebar.add(navigation, BorderLayout.CENTER);

        JPanel logoutPanel = new JPanel();
        logoutPanel.setOpaque(false);
        logoutPanel.setBorder(BorderFactory.createEmptyBorder(12, 12, 18, 12));
        logoutPanel.add(btnLogout);
        sidebar.add(logoutPanel, BorderLayout.SOUTH);

        JPanel content = new JPanel(new BorderLayout());
        content.setBackground(UiTheme.CONTENT);
        JPanel dashboardTop = new JPanel(new BorderLayout());
        dashboardTop.setOpaque(false);
        dashboardTop.add(UiTheme.createHeader("Student Dashboard",
                "Classes, bookings and academy activity"), BorderLayout.NORTH);

        JPanel cards = new JPanel(new GridLayout(1, 3, 18, 18));
        cards.setOpaque(false);
        cards.setBorder(BorderFactory.createEmptyBorder(24, 24, 24, 24));
        cards.add(UiTheme.createStatCard("My Bookings",
                String.valueOf(countStudentBookings()),
                "Your booking records"));
        cards.add(UiTheme.createStatCard("Available Classes",
                String.valueOf(UiTheme.countLines("data/classes.txt")),
                "Academy class records"));
        cards.add(UiTheme.createStatCard("Payment Records",
                String.valueOf(countStudentPayments()),
                "Payment history entries"));
        dashboardTop.add(cards, BorderLayout.CENTER);
        content.add(dashboardTop, BorderLayout.NORTH);
        content.add(createUpcomingClassesPanel(),
                BorderLayout.CENTER);

        root.add(sidebar, BorderLayout.WEST);
        root.add(content, BorderLayout.CENTER);
        setContentPane(root);

        btnLogout.addActionListener(evt -> {
            if (JOptionPane.showConfirmDialog(this,
                    "Are you sure you want to log out?", "Logout",
                    JOptionPane.YES_NO_OPTION, JOptionPane.QUESTION_MESSAGE)
                    == JOptionPane.YES_OPTION) {
                new LoginForm().setVisible(true);
                dispose();
            }
        });
        btnBook.addActionListener(evt -> showBookingDialog());
        btnClasses.addActionListener(evt -> showAvailableClasses());
        btnBookings.addActionListener(evt -> showMyBookings());
        btnCancelBooking.addActionListener(evt -> showCancelBookingDialog());
        btnPayments.addActionListener(evt -> showPayments());
        btnRating.addActionListener(evt -> showRatingDialog());
        btnAttendance.addActionListener(evt -> showAttendanceHistory());
        btnOverview.addActionListener(evt -> {
            StudentMenuForm refreshed = new StudentMenuForm(currentStudent);
            refreshed.setBounds(getBounds());
            refreshed.setVisible(true);
            dispose();
        });
    }

    private DefaultTableModel createUpcomingClassesModel() {
        DefaultTableModel model = new DefaultTableModel(
                new Object[]{"Class", "Discipline", "Instructor", "Date", "Time"}, 0) {
            @Override
            public boolean isCellEditable(int row, int column) {
                return false;
            }
        };
        try {
            DropdownService lookups = new DropdownService();
            for (ComboItem option : lookups.getFutureClassOptions()) {
                ClassSchedule schedule = lookups.getClassSchedule(option.getId());
                if (schedule == null) {
                    continue;
                }
                String instructor = schedule.getInstructorId().isEmpty()
                        ? "Not assigned"
                        : lookups.getInstructorName(schedule.getInstructorId());
                model.addRow(new Object[]{schedule.getClassName(),
                    lookups.getDiscipline(schedule.getClassName()), instructor,
                    schedule.getDate().format(CLASS_DATE),
                    schedule.getStartTime().format(CLASS_TIME)});
            }
        } catch (IllegalStateException ex) {
            JOptionPane.showMessageDialog(this,
                    "Could not load upcoming classes: " + ex.getMessage(),
                    "Class Data Error", JOptionPane.ERROR_MESSAGE);
        }
        return model;
    }

    private JPanel createUpcomingClassesPanel() {
        JPanel panel = new JPanel(new BorderLayout());
        panel.setOpaque(false);
        panel.setBorder(BorderFactory.createEmptyBorder(0, 24, 24, 24));
        JLabel heading = new JLabel("Upcoming Classes");
        heading.setFont(UiTheme.SEGOU_UI_BOLD);
        heading.setForeground(UiTheme.TEXT);
        heading.setBorder(BorderFactory.createEmptyBorder(0, 0, 10, 0));
        panel.add(heading, BorderLayout.NORTH);
        DefaultTableModel model = createUpcomingClassesModel();
        JTable table = new JTable(model);
        UiTheme.styleTable(table);
        panel.add(new JScrollPane(table), BorderLayout.CENTER);
        if (model.getRowCount() == 0) {
            JLabel empty = new JLabel("No future classes are available.");
            empty.setForeground(UiTheme.MUTED);
            panel.add(empty, BorderLayout.SOUTH);
        }
        return panel;
    }

    private void showAvailableClasses() {
        JTable table = new JTable(createUpcomingClassesModel());
        UiTheme.styleTable(table);
        javax.swing.JDialog dialog = new javax.swing.JDialog(
                this, "Available Classes", true);
        dialog.setDefaultCloseOperation(javax.swing.WindowConstants.DISPOSE_ON_CLOSE);
        dialog.setLayout(new BorderLayout());
        dialog.add(new JScrollPane(table), BorderLayout.CENTER);
        dialog.setSize(820, 480);
        dialog.setLocationRelativeTo(this);
        dialog.setVisible(true);
    }

    private void showMyBookings() {
        if (currentStudent == null) {
            JOptionPane.showMessageDialog(this,
                    "Student account details unavailable.");
            return;
        }
        DefaultTableModel model = new DefaultTableModel(
                new Object[]{"Class and Booking Status"}, 0) {
            @Override
            public boolean isCellEditable(int row, int column) {
                return false;
            }
        };
        try {
            for (ComboItem option : new DropdownService()
                    .getStudentBookingOptions(currentStudent.getUserId())) {
                model.addRow(new Object[]{option.toString()});
            }
        } catch (IllegalStateException ex) {
            JOptionPane.showMessageDialog(this,
                    "Could not load booking history: " + ex.getMessage(),
                    "Booking Data Error", JOptionPane.ERROR_MESSAGE);
            return;
        }
        if (model.getRowCount() == 0) {
            model.addRow(new Object[]{"No booking records"});
        }
        JTable table = new JTable(model);
        UiTheme.styleTable(table);
        JOptionPane.showMessageDialog(this, new JScrollPane(table),
                "My Booking History", JOptionPane.PLAIN_MESSAGE);
    }

    private int countStudentBookings() {
        int count = 0;
        if (currentStudent == null) {
            return 0;
        }
        try (BufferedReader reader = new BufferedReader(
                new FileReader("data/bookings.txt"))) {
            String line;
            while ((line = reader.readLine()) != null) {
                String[] data = line.split(",", -1);
                if (data.length >= 3
                        && data[0].trim().equalsIgnoreCase(currentStudent.getUserId())
                        && "Booked".equalsIgnoreCase(data[2].trim())) {
                    count++;
                }
            }
        } catch (Exception ignored) {
        }
        return count;
    }

    private int countStudentPayments() {
        int count = 0;
        if (currentStudent == null) {
            return 0;
        }
        try (BufferedReader reader = new BufferedReader(
                new FileReader("data/payments.txt"))) {
            String line;
            while ((line = reader.readLine()) != null) {
                String[] data = line.split(",", -1);
                if (data.length >= 1
                        && data[0].trim().equalsIgnoreCase(currentStudent.getUserId())) {
                    count++;
                }
            }
        } catch (Exception ignored) {
        }
        return count;
    }

    private String totalStudentPayments() {
        java.math.BigDecimal total = java.math.BigDecimal.ZERO;
        if (currentStudent == null) {
            return "0.00";
        }
        try (BufferedReader reader = new BufferedReader(
                new FileReader("data/payments.txt"))) {
            String line;
            while ((line = reader.readLine()) != null) {
                String[] data = line.split(",", -1);
                if (data.length >= 2
                        && data[0].trim().equalsIgnoreCase(currentStudent.getUserId())) {
                    try {
                        total = total.add(new java.math.BigDecimal(data[1].trim()));
                    } catch (NumberFormatException ignored) {
                    }
                }
            }
        } catch (Exception ignored) {
        }
        return total.setScale(2, java.math.RoundingMode.HALF_UP).toPlainString();
    }

    private void showBookingDialog() {
        if (currentStudent == null) {
            JOptionPane.showMessageDialog(this, "Student account details unavailable.");
            return;
        }
        DropdownService dropdownService = new DropdownService();
        List<ComboItem> classes;
        try {
            classes = dropdownService.getFutureClassOptions();
        } catch (IllegalStateException ex) {
            showDropdownError(ex);
            return;
        }
        JComboBox<ComboItem> classChoice = new JComboBox<>();
        populateChoices(classChoice, "-- Select a class --", classes);
        JPanel form = new JPanel(new GridLayout(0, 2, 10, 8));
        form.setBorder(BorderFactory.createEmptyBorder(12, 12, 12, 12));
        form.add(new JLabel("Available future class"));
        form.add(classChoice);
        if (classes.isEmpty()) {
            form.add(new JLabel("No future classes are available for booking."));
            form.add(new JLabel(""));
        }
        javax.swing.JButton btnSave = UiTheme.createButton("Book", UiTheme.PRIMARY);
        btnSave.setEnabled(!classes.isEmpty());
        showChoiceDialog("Book a Class", form, btnSave, (dialog) -> {
            ComboItem selected = (ComboItem) classChoice.getSelectedItem();
            if (selected == null || selected.getId() == null
                    || selected.getId().isEmpty()) {
                JOptionPane.showMessageDialog(dialog,
                        "Select a class first.", "Booking",
                        JOptionPane.WARNING_MESSAGE);
                return;
            }
            boolean booked = new BookingService().bookClass(
                    currentStudent.getUserId(), selected.getId());
            if (booked) {
                JOptionPane.showMessageDialog(this, "Class booked successfully.",
                        "Booking", JOptionPane.INFORMATION_MESSAGE);
                dialog.dispose();
                refreshDashboard();
            } else {
                JOptionPane.showMessageDialog(dialog,
                        "The class is no longer available or is already booked.",
                        "Booking", JOptionPane.ERROR_MESSAGE);
            }
        });
    }

    private void showCancelBookingDialog() {
        if (currentStudent == null) {
            JOptionPane.showMessageDialog(this,
                    "Student account details unavailable.");
            return;
        }

        List<ComboItem> bookings;
        try {
            bookings = new DropdownService().getActiveBookingOptions(
                    currentStudent.getUserId());
        } catch (IllegalStateException ex) {
            showDropdownError(ex);
            return;
        }
        JComboBox<ComboItem> classChoice = new JComboBox<>();
        populateChoices(classChoice, "-- Select an active booking --", bookings);
        JPanel form = new JPanel(new GridLayout(0, 2, 10, 8));
        form.setBorder(BorderFactory.createEmptyBorder(12, 12, 12, 12));
        form.add(new JLabel("Your active booking"));
        form.add(classChoice);
        if (bookings.isEmpty()) {
            form.add(new JLabel("You have no active bookings to cancel."));
            form.add(new JLabel(""));
        }
        javax.swing.JButton btnCancelBooking =
                UiTheme.createButton("Cancel Booking", UiTheme.DANGER);
        btnCancelBooking.setEnabled(!bookings.isEmpty());
        showChoiceDialog("Cancel Booking", form, btnCancelBooking, (dialog) -> {
            ComboItem selected = (ComboItem) classChoice.getSelectedItem();
            if (selected == null || selected.getId() == null
                    || selected.getId().isEmpty()) {
                JOptionPane.showMessageDialog(dialog,
                        "Select an active booking first.", "Cancellation",
                        JOptionPane.WARNING_MESSAGE);
                return;
            }
            int confirmation = JOptionPane.showConfirmDialog(dialog,
                    "Cancel " + selected + "?",
                    "Confirm Cancellation", JOptionPane.YES_NO_OPTION,
                    JOptionPane.WARNING_MESSAGE);
            if (confirmation != JOptionPane.YES_OPTION) {
                return;
            }
            boolean cancelled = new BookingService().cancelBooking(
                    currentStudent.getUserId(), selected.getId());
            if (cancelled) {
                JOptionPane.showMessageDialog(dialog,
                        "Booking cancelled successfully.", "Cancellation",
                        JOptionPane.INFORMATION_MESSAGE);
                dialog.dispose();
                refreshDashboard();
            } else {
                JOptionPane.showMessageDialog(dialog,
                        "The booking could not be cancelled. Refresh and try again.",
                        "Cancellation", JOptionPane.ERROR_MESSAGE);
            }
        });
    }

    private void populateChoices(JComboBox<ComboItem> combo,
            String placeholder, List<ComboItem> options) {
        combo.removeAllItems();
        combo.addItem(new ComboItem("", placeholder));
        for (ComboItem option : options) {
            combo.addItem(option);
        }
        combo.setSelectedIndex(0);
        combo.setEnabled(!options.isEmpty());
        combo.revalidate();
        combo.repaint();
    }

    private void showChoiceDialog(String title, JPanel form,
            javax.swing.JButton saveButton,
            java.util.function.Consumer<javax.swing.JDialog> saveAction) {
        javax.swing.JDialog dialog = new javax.swing.JDialog(this, title, true);
        dialog.setDefaultCloseOperation(javax.swing.WindowConstants.DISPOSE_ON_CLOSE);
        javax.swing.JButton closeButton = UiTheme.createButton("Close", UiTheme.MUTED);
        JPanel buttons = new JPanel();
        buttons.add(saveButton);
        buttons.add(closeButton);
        saveButton.addActionListener(event -> saveAction.accept(dialog));
        closeButton.addActionListener(event -> dialog.dispose());
        dialog.setLayout(new BorderLayout());
        dialog.add(form, BorderLayout.CENTER);
        dialog.add(buttons, BorderLayout.SOUTH);
        dialog.pack();
        dialog.setLocationRelativeTo(this);
        dialog.setVisible(true);
    }

    private void showDropdownError(IllegalStateException ex) {
        JOptionPane.showMessageDialog(this,
                "Could not load selection data: " + ex.getMessage(),
                "Data Read Error", JOptionPane.ERROR_MESSAGE);
    }

    private void refreshDashboard() {
        StudentMenuForm refreshed = new StudentMenuForm(currentStudent);
        refreshed.setBounds(getBounds());
        refreshed.setExtendedState(getExtendedState());
        refreshed.setVisible(true);
        dispose();
    }

    private void showPayments() {
        if (currentStudent == null) {
            JOptionPane.showMessageDialog(this, "Student account details unavailable.");
            return;
        }
        DefaultTableModel model = new DefaultTableModel(
                new Object[]{"Amount", "Payment Date"}, 0) {
            @Override
            public boolean isCellEditable(int row, int column) {
                return false;
            }
        };
        int records = 0;
        for (String[] payment : new PaymentService().readPayments()) {
            if (payment[0].trim().equalsIgnoreCase(currentStudent.getUserId())) {
                model.addRow(new Object[]{payment[1], payment[2]});
                records++;
            }
        }
        if (records == 0) {
            model.addRow(new Object[]{"No payment records", ""});
        }

        JTable table = new JTable(model);
        UiTheme.styleTable(table);
        JScrollPane scroll = UiTheme.createTableScroll(table);
        scroll.setPreferredSize(new java.awt.Dimension(520, 300));
        JOptionPane.showMessageDialog(this, scroll, "My Payment History",
                JOptionPane.PLAIN_MESSAGE);
    }

    private void showRatingDialog() {
        if (currentStudent == null) {
            JOptionPane.showMessageDialog(this, "Student account details unavailable.");
            return;
        }

        List<ComboItem> instructors;
        try {
            instructors = new DropdownService().getEligibleRatingOptions(
                    currentStudent.getUserId());
        } catch (IllegalStateException | IllegalArgumentException ex) {
            JOptionPane.showMessageDialog(this,
                    "Could not load eligible instructor/class ratings: "
                            + ex.getMessage(),
                    "Data Read Error", JOptionPane.ERROR_MESSAGE);
            return;
        }
        JComboBox<ComboItem> instructorChoice = new JComboBox<>();
        populateChoices(instructorChoice, "-- Select an instructor/class --",
                instructors);
        JComboBox<Integer> rating = new JComboBox<>(new Integer[]{1, 2, 3, 4, 5});
        JPanel form = new JPanel(new GridLayout(0, 2, 10, 8));
        form.setBorder(BorderFactory.createEmptyBorder(12, 12, 12, 12));
        form.add(new JLabel("Eligible instructor and class"));
        form.add(instructorChoice);
        form.add(new JLabel("Rating"));
        form.add(rating);
        if (instructors.isEmpty()) {
            form.add(new JLabel("No eligible instructor/class ratings are available."));
            form.add(new JLabel("Current class records do not link classes to instructors."));
        }
        javax.swing.JButton btnSubmit = UiTheme.createButton(
                "Submit Rating", UiTheme.SUCCESS);
        btnSubmit.setEnabled(!instructors.isEmpty());
        showChoiceDialog("Submit Rating", form, btnSubmit, (dialog) -> {
            ComboItem selected = (ComboItem) instructorChoice.getSelectedItem();
            if (selected == null || selected.getId() == null
                    || selected.getId().isEmpty()) {
                JOptionPane.showMessageDialog(dialog,
                        "Select an eligible instructor/class first.",
                        "Submit Rating", JOptionPane.WARNING_MESSAGE);
                return;
            }
            String instructorId;
            try {
                instructorId = new DropdownService()
                        .getClassInstructorId(selected.getId());
            } catch (IllegalArgumentException ex) {
                JOptionPane.showMessageDialog(dialog,
                        "This class no longer has an instructor assignment.",
                        "Submit Rating", JOptionPane.ERROR_MESSAGE);
                return;
            }
            boolean saved = new StudentService().submitRating(
                    currentStudent.getUserId(), instructorId, selected.getId(),
                    String.valueOf(rating.getSelectedItem()));
            if (saved) {
                JOptionPane.showMessageDialog(dialog, "Rating submitted successfully.",
                        "Submit Rating", JOptionPane.INFORMATION_MESSAGE);
                dialog.dispose();
            } else {
                JOptionPane.showMessageDialog(dialog,
                        "The selected rating could not be saved.",
                        "Submit Rating", JOptionPane.ERROR_MESSAGE);
            }
        });
    }

    private void showAttendanceHistory() {
        if (currentStudent == null) {
            JOptionPane.showMessageDialog(this,
                    "Student account details unavailable.");
            return;
        }
        new AttendanceTableDialog(this, currentStudent.getUserId(), true)
                .setVisible(true);
    }

    public static void main(String args[]) {
        java.awt.EventQueue.invokeLater(() -> new StudentMenuForm().setVisible(true));
    }
}
