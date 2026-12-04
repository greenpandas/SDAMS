package gui;

import java.awt.BorderLayout;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.GridLayout;
import java.io.BufferedReader;
import java.io.FileReader;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.TreeSet;
import javax.swing.BorderFactory;
import javax.swing.Box;
import javax.swing.BoxLayout;
import javax.swing.JComboBox;
import javax.swing.JDialog;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTable;
import javax.swing.JTextField;
import javax.swing.RowFilter;
import javax.swing.table.DefaultTableModel;
import javax.swing.table.TableRowSorter;
import javax.swing.event.DocumentEvent;
import javax.swing.event.DocumentListener;
import model.ClassSchedule;
import model.Payment;
import model.Rating;
import model.SessionContext;
import service.PaymentService;
import model.User;
import service.StudentService;
import service.BookingService;
import service.DataPaths;
import service.DropdownService;
import service.RatingService;

public class StudentMenuForm extends javax.swing.JFrame {

    private static final DateTimeFormatter CLASS_DATE =
            DateTimeFormatter.ofPattern("EEEE, d MMM yyyy", Locale.ENGLISH);
    private static final DateTimeFormatter CLASS_TIME =
            DateTimeFormatter.ofPattern("h:mm a", Locale.ENGLISH);
    private static final DateTimeFormatter RATED_DATE =
            DateTimeFormatter.ofPattern("d MMM uuuu, h:mm a", Locale.ENGLISH);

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
        javax.swing.JButton btnReschedule =
                UiTheme.createNavigationButton("Reschedule Booking");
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
        navigation.add(btnReschedule);
        navigation.add(Box.createRigidArea(new Dimension(0, 4)));
        navigation.add(btnPayments);
        navigation.add(Box.createRigidArea(new Dimension(0, 4)));
        navigation.add(btnRating);
        navigation.add(Box.createRigidArea(new Dimension(0, 4)));
        javax.swing.JButton btnRatingHistory =
                UiTheme.createNavigationButton("Rating History");
        navigation.add(btnRatingHistory);
        navigation.add(Box.createRigidArea(new Dimension(0, 4)));
        navigation.add(btnAttendance);
        UiTheme.fitSidebarToNavigation(sidebar, navigation);
        JScrollPane navigationScroll = new JScrollPane(navigation,
                JScrollPane.VERTICAL_SCROLLBAR_AS_NEEDED,
                JScrollPane.HORIZONTAL_SCROLLBAR_NEVER);
        sidebar.setPreferredSize(new Dimension(sidebar.getPreferredSize().width
                + navigationScroll.getVerticalScrollBar().getPreferredSize().width, 0));
        navigationScroll.setBorder(null);
        navigationScroll.setOpaque(false);
        navigationScroll.getViewport().setOpaque(false);
        sidebar.add(navigationScroll, BorderLayout.CENTER);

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
        btnReschedule.addActionListener(evt -> showRescheduleDialog());
        btnPayments.addActionListener(evt -> showPayments());
        btnRating.addActionListener(evt -> showRatingDialog());
        btnRatingHistory.addActionListener(evt -> showRatingHistory());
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
                new Object[]{"Class", "Discipline", "Instructor", "Date",
                    "Time", "Places Remaining"}, 0) {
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
                    schedule.getStartTime().format(CLASS_TIME),
                    new BookingService().getRemainingPlaces(schedule.getClassId())});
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
                    .getStudentBookingOptions(
                            SessionContext.fromUser(currentStudent))) {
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
                new FileReader(DataPaths.file("bookings.txt").toFile()))) {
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
        if (currentStudent == null) {
            return 0;
        }
        try {
            return new PaymentService().getStudentPayments(
                    SessionContext.fromUser(currentStudent)).size();
        } catch (IllegalArgumentException | IllegalStateException ex) {
            return 0;
        }
    }

    private String totalStudentPayments() {
        if (currentStudent == null) {
            return "0.00";
        }
        try {
            java.math.BigDecimal total = new PaymentService()
                    .getStudentPayments(SessionContext.fromUser(currentStudent))
                    .stream().map(Payment::getAmount)
                    .reduce(java.math.BigDecimal.ZERO, java.math.BigDecimal::add);
            return total.setScale(2, java.math.RoundingMode.HALF_UP).toPlainString();
        } catch (Exception ignored) {
            return "0.00";
        }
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
                    SessionContext.fromUser(currentStudent), selected.getId());
            if (booked) {
                JOptionPane.showMessageDialog(this, "Class booked successfully.",
                        "Booking", JOptionPane.INFORMATION_MESSAGE);
                dialog.dispose();
                refreshDashboard();
            } else {
                boolean isFull = new BookingService()
                        .getRemainingPlaces(selected.getId()) == 0;
                JOptionPane.showMessageDialog(dialog,
                        isFull
                                ? "This class has reached its maximum capacity."
                                : "The class is no longer available or is already booked.",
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
                    SessionContext.fromUser(currentStudent));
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
                    SessionContext.fromUser(currentStudent), selected.getId());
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

    private void showRescheduleDialog() {
        if (currentStudent == null) {
            JOptionPane.showMessageDialog(this,
                    "Student account details unavailable.");
            return;
        }

        DropdownService lookups = new DropdownService();
        List<ComboItem> bookings;
        try {
            bookings = lookups.getActiveBookingOptions(
                    SessionContext.fromUser(currentStudent));
        } catch (IllegalStateException ex) {
            showDropdownError(ex);
            return;
        }
        JComboBox<ComboItem> currentChoice = new JComboBox<>();
        JComboBox<ComboItem> replacementChoice = new JComboBox<>();
        populateChoices(currentChoice, "-- Select a booking --", bookings);
        populateChoices(replacementChoice, "-- Select a replacement class --",
                java.util.Collections.emptyList());
        JLabel currentDetails = new JLabel("Select a booking to view its details.");
        currentChoice.addActionListener(event -> {
            ComboItem selected = (ComboItem) currentChoice.getSelectedItem();
            if (selected == null || selected.getId().isEmpty()) {
                currentDetails.setText("Select a booking to view its details.");
                populateChoices(replacementChoice,
                        "-- Select a replacement class --",
                        java.util.Collections.emptyList());
                return;
            }
            try {
                ClassSchedule schedule = lookups.getClassSchedule(selected.getId());
                if (schedule == null) {
                    currentDetails.setText("Class details are unavailable.");
                    return;
                }
                currentDetails.setText("<html><b>" + schedule.getClassName()
                        + "</b> (" + lookups.getDiscipline(schedule.getClassName())
                        + ")<br>Instructor: "
                        + lookups.getInstructorName(schedule.getInstructorId())
                        + "<br>Current date: " + schedule.getDate()
                        + "<br>Current time: "
                        + schedule.getStartTime().format(CLASS_TIME) + "</html>");
                populateChoices(replacementChoice,
                        "-- Select a replacement class --",
                        lookups.getReschedulableClassOptions(
                                SessionContext.fromUser(currentStudent),
                                selected.getId()));
            } catch (IllegalArgumentException | IllegalStateException ex) {
                showDropdownError(new IllegalStateException(ex.getMessage(), ex));
            }
        });

        JPanel form = new JPanel(new GridLayout(0, 2, 10, 8));
        form.setBorder(BorderFactory.createEmptyBorder(12, 12, 12, 12));
        form.add(new JLabel("Active booking"));
        form.add(currentChoice);
        form.add(new JLabel("Current class details"));
        form.add(currentDetails);
        form.add(new JLabel("Eligible replacement"));
        form.add(replacementChoice);
        if (bookings.isEmpty()) {
            form.add(new JLabel("You have no active bookings to reschedule."));
            form.add(new JLabel(""));
        }
        javax.swing.JButton btnReschedule = UiTheme.createButton(
                "Reschedule Booking", UiTheme.PRIMARY);
        btnReschedule.setEnabled(!bookings.isEmpty());
        showChoiceDialog("Reschedule Booking", form, btnReschedule, dialog -> {
            ComboItem current = (ComboItem) currentChoice.getSelectedItem();
            ComboItem replacement = (ComboItem) replacementChoice.getSelectedItem();
            if (current == null || current.getId().isEmpty()
                    || replacement == null || replacement.getId().isEmpty()) {
                JOptionPane.showMessageDialog(dialog,
                        "Select the current booking and an eligible replacement.",
                        "Reschedule Booking", JOptionPane.WARNING_MESSAGE);
                return;
            }
            if (JOptionPane.showConfirmDialog(dialog,
                    "Reschedule this booking to " + replacement + "?",
                    "Confirm Reschedule", JOptionPane.YES_NO_OPTION,
                    JOptionPane.QUESTION_MESSAGE) != JOptionPane.YES_OPTION) {
                return;
            }
            boolean rescheduled = new BookingService().rescheduleBooking(
                    SessionContext.fromUser(currentStudent), current.getId(),
                    replacement.getId());
            if (rescheduled) {
                JOptionPane.showMessageDialog(dialog,
                        "Booking rescheduled successfully.",
                        "Reschedule Booking", JOptionPane.INFORMATION_MESSAGE);
                dialog.dispose();
                refreshDashboard();
            } else {
                JOptionPane.showMessageDialog(dialog,
                        "The replacement is full, conflicts with another booking, "
                        + "or is no longer available.",
                        "Reschedule Booking", JOptionPane.ERROR_MESSAGE);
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
        new StudentPaymentForm(currentStudent).setVisible(true);
    }

    private void showRatingHistory() {
        if (currentStudent == null) {
            JOptionPane.showMessageDialog(this,
                    "Student account details unavailable.");
            return;
        }

        List<Rating> ratings;
        try {
            ratings = new RatingService().getStudentRatings(
                    currentStudent);
        } catch (IllegalArgumentException | IllegalStateException ex) {
            JOptionPane.showMessageDialog(this,
                    "Could not load your rating history: " + ex.getMessage(),
                    "Rating History", JOptionPane.ERROR_MESSAGE);
            return;
        }

        DefaultTableModel model = new DefaultTableModel(new Object[]{
            "Instructor", "Class", "Discipline", "Class Date",
            "Class Time", "Score", "Rated Date"
        }, 0) {
            @Override
            public boolean isCellEditable(int row, int column) {
                return false;
            }
        };
        DropdownService lookups = new DropdownService();
        TreeSet<String> disciplines = new TreeSet<>(
                String.CASE_INSENSITIVE_ORDER);
        try {
            for (Rating rating : ratings) {
                ClassSchedule schedule = rating.getClassId().isEmpty()
                        ? null : lookups.getClassSchedule(rating.getClassId());
                String className = schedule == null
                        ? "Class details unavailable" : schedule.getClassName();
                String discipline = schedule == null
                        ? "Unavailable" : lookups.getDiscipline(className);
                disciplines.add(discipline);
                model.addRow(new Object[]{
                    rating.getInstructorId().isEmpty() ? "Unavailable"
                            : lookups.getInstructorName(rating.getInstructorId()),
                    className,
                    discipline,
                    schedule == null ? "Unavailable"
                            : schedule.getDate().format(CLASS_DATE),
                    schedule == null ? "Unavailable"
                            : schedule.getStartTime().format(CLASS_TIME),
                    rating.getValue() + " / 5",
                    rating.getRatedAt().equals(LocalDateTime.MIN)
                            ? "Not recorded"
                            : rating.getRatedAt().format(RATED_DATE)
                });
            }
        } catch (IllegalArgumentException | IllegalStateException ex) {
            JOptionPane.showMessageDialog(this,
                    "Could not load rating details: " + ex.getMessage(),
                    "Rating History", JOptionPane.ERROR_MESSAGE);
            return;
        }

        JTable table = new JTable(model);
        UiTheme.styleTable(table);
        TableRowSorter<DefaultTableModel> sorter =
                new TableRowSorter<>(model);
        table.setRowSorter(sorter);
        JTextField search = new JTextField(22);
        JComboBox<String> disciplineFilter = new JComboBox<>();
        disciplineFilter.addItem("All disciplines");
        for (String discipline : disciplines) {
            disciplineFilter.addItem(discipline);
        }
        JComboBox<String> scoreFilter = new JComboBox<>();
        scoreFilter.addItem("All scores");
        for (int score = 1; score <= 5; score++) {
            scoreFilter.addItem(score + " / 5");
        }

        JLabel emptyState = new JLabel(model.getRowCount() == 0
                ? "You have not submitted any ratings yet."
                : "No ratings match the selected filters.");
        emptyState.setForeground(UiTheme.MUTED);
        Runnable applyFilters = () -> {
            List<RowFilter<Object, Object>> filters = new ArrayList<>();
            if (!search.getText().trim().isEmpty()) {
                filters.add(RowFilter.regexFilter("(?i)"
                        + java.util.regex.Pattern.quote(search.getText().trim())));
            }
            String discipline = (String) disciplineFilter.getSelectedItem();
            if (discipline != null && !"All disciplines".equals(discipline)) {
                filters.add(RowFilter.regexFilter("^"
                        + java.util.regex.Pattern.quote(discipline) + "$", 2));
            }
            String score = (String) scoreFilter.getSelectedItem();
            if (score != null && !"All scores".equals(score)) {
                filters.add(RowFilter.regexFilter("^"
                        + java.util.regex.Pattern.quote(score) + "$", 5));
            }
            sorter.setRowFilter(filters.isEmpty()
                    ? null : RowFilter.andFilter(filters));
            emptyState.setVisible(sorter.getViewRowCount() == 0);
        };
        search.getDocument().addDocumentListener(new DocumentListener() {
            @Override
            public void insertUpdate(DocumentEvent event) {
                applyFilters.run();
            }

            @Override
            public void removeUpdate(DocumentEvent event) {
                applyFilters.run();
            }

            @Override
            public void changedUpdate(DocumentEvent event) {
                applyFilters.run();
            }
        });
        disciplineFilter.addActionListener(event -> applyFilters.run());
        scoreFilter.addActionListener(event -> applyFilters.run());
        applyFilters.run();

        JPanel filters = new JPanel(new FlowLayout(FlowLayout.LEFT, 8, 4));
        filters.add(new JLabel("Search"));
        filters.add(search);
        filters.add(new JLabel("Discipline"));
        filters.add(disciplineFilter);
        filters.add(new JLabel("Score"));
        filters.add(scoreFilter);
        javax.swing.JButton close =
                UiTheme.createButton("Close", UiTheme.MUTED);
        close.addActionListener(event -> {
            java.awt.Window window = javax.swing.SwingUtilities
                    .getWindowAncestor(close);
            if (window != null) {
                window.dispose();
            }
        });
        JPanel actions = new JPanel(new FlowLayout(FlowLayout.RIGHT));
        actions.add(close);

        JPanel content = new JPanel(new BorderLayout(8, 8));
        content.setBorder(BorderFactory.createEmptyBorder(12, 12, 12, 12));
        content.add(filters, BorderLayout.NORTH);
        JPanel results = new JPanel(new BorderLayout(8, 8));
        results.add(UiTheme.createTableScroll(table), BorderLayout.CENTER);
        results.add(emptyState, BorderLayout.SOUTH);
        content.add(results, BorderLayout.CENTER);
        content.add(actions, BorderLayout.SOUTH);

        JDialog dialog = new JDialog(this, "My Rating History", true);
        dialog.setDefaultCloseOperation(JDialog.DISPOSE_ON_CLOSE);
        dialog.setContentPane(content);
        dialog.setSize(1000, 480);
        dialog.setLocationRelativeTo(this);
        dialog.setVisible(true);
    }

    private void showRatingDialog() {
        if (currentStudent == null) {
            JOptionPane.showMessageDialog(this, "Student account details unavailable.");
            return;
        }

        List<ComboItem> instructors;
        try {
            instructors = new DropdownService().getEligibleRatingOptions(
                    SessionContext.fromUser(currentStudent));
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
                    SessionContext.fromUser(currentStudent), instructorId,
                    selected.getId(),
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
        new AttendanceTableDialog(this,
                SessionContext.fromUser(currentStudent),
                currentStudent.getUserId(), true)
                .setVisible(true);
    }

    public static void main(String args[]) {
        java.awt.EventQueue.invokeLater(() -> new LoginForm().setVisible(true));
    }
}
