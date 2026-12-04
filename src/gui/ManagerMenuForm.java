package gui;

import filehandling.FileManager;
import java.awt.BorderLayout;
import java.awt.Dimension;
import java.awt.GridLayout;
import java.util.ArrayList;
import javax.swing.BorderFactory;
import javax.swing.Box;
import javax.swing.BoxLayout;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import model.SessionContext;
import model.User;

public class ManagerMenuForm extends javax.swing.JFrame {

    private final SessionContext session;

    public ManagerMenuForm() {
        this(null);
    }

    public ManagerMenuForm(SessionContext session) {
        this.session = session;
        UiTheme.applyDefaults();
        initComponents();
        setTitle("SDAMS - Manager Dashboard");
        setSize(1180, 720);
        setMinimumSize(new Dimension(1000, 620));
        setLocationRelativeTo(null);
    }

    private void initComponents() {
        setDefaultCloseOperation(javax.swing.WindowConstants.EXIT_ON_CLOSE);

        JPanel root = new JPanel(new BorderLayout());
        JPanel sidebar = UiTheme.createSidebar("Manager");
        JPanel navigation = new JPanel();
        navigation.setOpaque(false);
        navigation.setLayout(new BoxLayout(navigation, BoxLayout.Y_AXIS));
        navigation.setBorder(BorderFactory.createEmptyBorder(8, 12, 8, 12));

        javax.swing.JButton btnOverview = UiTheme.createNavigationButton("Overview");
        javax.swing.JButton btnManageAdmins = UiTheme.createNavigationButton("Manage Administrators");
        javax.swing.JButton btnViewStaff = UiTheme.createNavigationButton("View Staff");
        javax.swing.JButton btnReports = UiTheme.createNavigationButton("Reports");
        javax.swing.JButton btnLogout = UiTheme.createNavigationButton(
                "Logout", UiTheme.DANGER);

        navigation.add(btnOverview);
        navigation.add(Box.createRigidArea(new Dimension(0, 4)));
        navigation.add(btnManageAdmins);
        navigation.add(Box.createRigidArea(new Dimension(0, 4)));
        navigation.add(btnViewStaff);
        navigation.add(Box.createRigidArea(new Dimension(0, 4)));
        navigation.add(btnReports);
        UiTheme.fitSidebarToNavigation(sidebar, navigation);
        sidebar.add(navigation, BorderLayout.CENTER);

        JPanel logoutPanel = new JPanel();
        logoutPanel.setOpaque(false);
        logoutPanel.setBorder(BorderFactory.createEmptyBorder(12, 12, 18, 12));
        btnLogout.setAlignmentX(LEFT_ALIGNMENT);
        logoutPanel.add(btnLogout);
        sidebar.add(logoutPanel, BorderLayout.SOUTH);

        JPanel content = new JPanel(new BorderLayout());
        content.setBackground(UiTheme.CONTENT);
        content.add(UiTheme.createHeader("Manager Dashboard",
                "Overview of academy operations"), BorderLayout.NORTH);

        JPanel cards = new JPanel(new GridLayout(1, 3, 18, 18));
        cards.setOpaque(false);
        cards.setBorder(BorderFactory.createEmptyBorder(24, 24, 24, 24));

        ArrayList<User> users = new FileManager().readUsers();
        int administrators = 0;
        int staff = 0;
        int students = 0;
        for (User user : users) {
            if ("Administrator".equals(user.getRole())) {
                administrators++;
            } else if ("Student".equals(user.getRole())) {
                students++;
            } else {
                staff++;
            }
        }

        java.math.BigDecimal revenue =
                UiTheme.readPaymentRevenueExact("data/payments.txt");
        cards.add(UiTheme.createStatCard("Total Administrators",
                String.valueOf(administrators), "Active administrator accounts"));
        cards.add(UiTheme.createStatCard("Total Students",
                String.valueOf(students), "Registered student accounts"));
        cards.add(UiTheme.createStatCard("Total Revenue",
                "RM " + revenue.toPlainString(), "Payment records"));

        content.add(cards, BorderLayout.NORTH);
        content.add(UiTheme.createRecentTablePanel("Recent Activity",
                "data/payments.txt",
                new String[]{"Payment ID", "Student ID", "Amount"}),
                BorderLayout.CENTER);

        root.add(sidebar, BorderLayout.WEST);
        root.add(content, BorderLayout.CENTER);
        setContentPane(root);

        btnManageAdmins.addActionListener(evt -> {
            new AdminManagementForm(session).setVisible(true);
            dispose();
        });
        btnViewStaff.addActionListener(evt
                -> new StaffViewForm().setVisible(true));
        btnReports.addActionListener(evt
                -> new ReportsForm(session).setVisible(true));
        btnOverview.addActionListener(evt -> {
            ManagerMenuForm refreshed = new ManagerMenuForm(session);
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

    public static void main(String args[]) {
        java.awt.EventQueue.invokeLater(() -> new LoginForm().setVisible(true));
    }
}
