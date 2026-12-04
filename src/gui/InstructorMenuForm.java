package gui;

import java.awt.BorderLayout;
import java.awt.Dimension;
import java.awt.GridLayout;
import java.time.LocalDateTime;
import javax.swing.BorderFactory;
import javax.swing.Box;
import javax.swing.BoxLayout;
import javax.swing.JButton;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTable;
import javax.swing.table.DefaultTableModel;
import model.ClassSchedule;
import model.User;
import service.InstructorService;
import service.RatingService;

public class InstructorMenuForm extends javax.swing.JFrame {

    private final User currentInstructor;
    private final InstructorService instructorService;
    private JPanel dashboardContent;
    private JPanel upcomingSchedules;

    public InstructorMenuForm() {
        this(null);
    }

    public InstructorMenuForm(User currentInstructor) {
        this.currentInstructor = currentInstructor;
        this.instructorService = new InstructorService(
                model.SessionContext.fromUser(currentInstructor));
        UiTheme.applyDefaults();
        initComponents();
        setTitle("SDAMS - Instructor Dashboard");
        setSize(1180, 720);
        setMinimumSize(new Dimension(1000, 620));
        setLocationRelativeTo(null);
    }

    private void initComponents() {
        setDefaultCloseOperation(javax.swing.WindowConstants.EXIT_ON_CLOSE);
        JPanel root = new JPanel(new BorderLayout());
        JPanel sidebar = UiTheme.createSidebar("Instructor");
        JPanel navigation = new JPanel();
        navigation.setOpaque(false);
        navigation.setLayout(new BoxLayout(navigation, BoxLayout.Y_AXIS));
        navigation.setBorder(BorderFactory.createEmptyBorder(8, 12, 8, 12));

        JButton btnOverview = UiTheme.createNavigationButton("Overview");
        JButton btnCreateSchedule = UiTheme.createNavigationButton("Create Schedule");
        JButton btnViewSchedule = UiTheme.createNavigationButton("View Schedule");
        JButton btnReportIssue = UiTheme.createNavigationButton("Report Issue");
        JButton btnRatings = UiTheme.createNavigationButton("View Ratings");
        JButton btnLogout = UiTheme.createNavigationButton("Logout", UiTheme.DANGER);

        navigation.add(btnOverview);
        navigation.add(Box.createRigidArea(new Dimension(0, 4)));
        navigation.add(btnCreateSchedule);
        navigation.add(Box.createRigidArea(new Dimension(0, 4)));
        navigation.add(btnViewSchedule);
        navigation.add(Box.createRigidArea(new Dimension(0, 4)));
        navigation.add(btnReportIssue);
        navigation.add(Box.createRigidArea(new Dimension(0, 4)));
        navigation.add(btnRatings);
        UiTheme.fitSidebarToNavigation(sidebar, navigation);
        sidebar.add(navigation, BorderLayout.CENTER);

        JPanel logoutPanel = new JPanel();
        logoutPanel.setOpaque(false);
        logoutPanel.setBorder(BorderFactory.createEmptyBorder(12, 12, 18, 12));
        logoutPanel.add(btnLogout);
        sidebar.add(logoutPanel, BorderLayout.SOUTH);

        JPanel content = new JPanel(new BorderLayout());
        content.setBackground(UiTheme.CONTENT);
        dashboardContent = content;
        JPanel dashboardTop = new JPanel(new BorderLayout());
        dashboardTop.setOpaque(false);
        dashboardTop.add(UiTheme.createHeader("Instructor Dashboard",
                "Signed in: " + (currentInstructor == null
                        ? "Instructor" : currentInstructor.getName())),
                BorderLayout.NORTH);

        JPanel cards = new JPanel(new GridLayout(1, 3, 18, 18));
        cards.setOpaque(false);
        cards.setBorder(BorderFactory.createEmptyBorder(24, 24, 24, 24));
        cards.add(UiTheme.createStatCard("Total Classes",
                String.valueOf(instructorService.listSchedules(
                        instructorService.getInstructorId()).size()),
                "Your scheduled and past classes"));
        cards.add(UiTheme.createStatCard("Total Ratings",
                String.valueOf(new RatingService().count(
                        model.SessionContext.fromUser(currentInstructor))),
                String.format(java.util.Locale.ROOT, "Average %.2f",
                        new RatingService().average(
                                model.SessionContext.fromUser(currentInstructor)))));
        cards.add(UiTheme.createStatCard("Reported Issues",
                String.valueOf(UiTheme.countLines("data/issues.txt")),
                "Facility issue records"));
        dashboardTop.add(cards, BorderLayout.CENTER);
        content.add(dashboardTop, BorderLayout.NORTH);
        upcomingSchedules = createUpcomingSchedules();
        content.add(upcomingSchedules, BorderLayout.CENTER);

        root.add(sidebar, BorderLayout.WEST);
        root.add(content, BorderLayout.CENTER);
        setContentPane(root);

        btnCreateSchedule.addActionListener(evt -> openScheduleCreator());
        btnViewSchedule.addActionListener(evt -> openScheduleManager());
        btnReportIssue.addActionListener(evt -> reportIssue());
        btnRatings.addActionListener(evt -> new InstructorRatingDialog(
                this, model.SessionContext.fromUser(currentInstructor))
                .setVisible(true));
        btnOverview.addActionListener(evt -> {
            InstructorMenuForm refreshed = new InstructorMenuForm(currentInstructor);
            refreshed.setBounds(getBounds());
            refreshed.setVisible(true);
            dispose();
        });
        btnLogout.addActionListener(evt -> {
            if (JOptionPane.showConfirmDialog(this,
                    "Are you sure you want to log out?", "Logout",
                    JOptionPane.YES_NO_OPTION, JOptionPane.QUESTION_MESSAGE)
                    == JOptionPane.YES_OPTION) {
                new LoginForm().setVisible(true);
                dispose();
            }
        });
    }

    private JPanel createUpcomingSchedules() {
        JPanel panel = new JPanel(new BorderLayout());
        panel.setOpaque(false);
        panel.setBorder(BorderFactory.createEmptyBorder(0, 24, 24, 24));
        JLabel heading = new JLabel("Upcoming Class Schedules");
        heading.setFont(UiTheme.SEGOU_UI_BOLD);
        heading.setForeground(UiTheme.TEXT);
        heading.setBorder(BorderFactory.createEmptyBorder(0, 0, 10, 0));
        panel.add(heading, BorderLayout.NORTH);

        DefaultTableModel model = new DefaultTableModel(
                new Object[]{"Class", "Date", "Start Time", "Status"}, 0) {
            @Override
            public boolean isCellEditable(int row, int column) {
                return false;
            }
        };
        LocalDateTime now = LocalDateTime.now();
        for (ClassSchedule schedule : instructorService.searchSchedules(
                "", ClassSchedule.SCHEDULED)) {
            if (LocalDateTime.of(schedule.getDate(), schedule.getStartTime())
                    .isAfter(now)) {
                model.addRow(new Object[]{schedule.getClassName(),
                    schedule.getDate(), schedule.getStartTime(),
                    schedule.getStatus()});
            }
        }
        JTable table = new JTable(model);
        UiTheme.styleTable(table);
        panel.add(new JScrollPane(table), BorderLayout.CENTER);
        if (model.getRowCount() == 0) {
            JLabel empty = new JLabel("No upcoming schedules.");
            empty.setForeground(UiTheme.MUTED);
            panel.add(empty, BorderLayout.SOUTH);
        }
        return panel;
    }

    private void refreshUpcomingSchedules() {
        dashboardContent.remove(upcomingSchedules);
        upcomingSchedules = createUpcomingSchedules();
        dashboardContent.add(upcomingSchedules, BorderLayout.CENTER);
        dashboardContent.revalidate();
        dashboardContent.repaint();
    }

    private void openScheduleCreator() {
        if (instructorService.getInstructorId().isEmpty()) {
            showError("Sign in as an instructor before creating schedules.");
            return;
        }
        new InstructorScheduleCreateDialog(this, instructorService,
                this::refreshUpcomingSchedules).setVisible(true);
    }

    private void openScheduleManager() {
        if (instructorService.getInstructorId().isEmpty()) {
            showError("Sign in as an instructor before managing schedules.");
            return;
        }
        new InstructorScheduleDialog(this, instructorService).setVisible(true);
    }

    private void reportIssue() {
        new InstructorIssueDialog(this,
                model.SessionContext.fromUser(currentInstructor)).setVisible(true);
    }

    private void showError(String message) {
        JOptionPane.showMessageDialog(this, message, "Instructor Dashboard",
                JOptionPane.ERROR_MESSAGE);
    }

    public static void main(String args[]) {
        java.awt.EventQueue.invokeLater(() -> new LoginForm().setVisible(true));
    }
}
