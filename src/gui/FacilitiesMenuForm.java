package gui;

import java.awt.BorderLayout;
import java.awt.Dimension;
import java.awt.GridLayout;
import javax.swing.BorderFactory;
import javax.swing.Box;
import javax.swing.BoxLayout;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTable;
import javax.swing.table.DefaultTableModel;
import model.FacilityIssue;
import model.SessionContext;
import service.FacilitiesService;
import service.EquipmentService;

public class FacilitiesMenuForm extends javax.swing.JFrame {

    private final SessionContext session;

    public FacilitiesMenuForm() {
        this(new SessionContext("", "", ""));
    }

    public FacilitiesMenuForm(SessionContext session) {
        this.session = session;
        UiTheme.applyDefaults();
        initComponents();
        setTitle("SDAMS - Facilities Officer Dashboard");
        setSize(1180, 720);
        setMinimumSize(new Dimension(1000, 620));
        setLocationRelativeTo(null);
    }

    private void initComponents() {
        setDefaultCloseOperation(javax.swing.WindowConstants.EXIT_ON_CLOSE);
        JPanel root = new JPanel(new BorderLayout());
        JPanel sidebar = UiTheme.createSidebar("Facilities Officer");
        JPanel navigation = new JPanel();
        navigation.setOpaque(false);
        navigation.setLayout(new BoxLayout(navigation, BoxLayout.Y_AXIS));
        navigation.setBorder(BorderFactory.createEmptyBorder(8, 12, 8, 12));

        javax.swing.JButton btnOverview = UiTheme.createLargeNavigationButton("Overview");
        javax.swing.JButton btnEquipment =
                UiTheme.createLargeNavigationButton("Equipment Management");
        javax.swing.JButton btnStockReport =
                UiTheme.createLargeNavigationButton("Stock Report");
        javax.swing.JButton btnIssues = UiTheme.createLargeNavigationButton("Facility Issues");
        javax.swing.JButton btnLogout = UiTheme.createLargeNavigationButton(
                "Logout", UiTheme.DANGER);
        navigation.add(btnOverview);
        navigation.add(Box.createRigidArea(new Dimension(0, 4)));
        navigation.add(btnEquipment);
        navigation.add(Box.createRigidArea(new Dimension(0, 4)));
        navigation.add(btnStockReport);
        navigation.add(Box.createRigidArea(new Dimension(0, 4)));
        navigation.add(btnIssues);
        UiTheme.fitSidebarToNavigation(sidebar, navigation);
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
        dashboardTop.add(UiTheme.createHeader("Facilities Dashboard",
                "Equipment and facility issue overview"), BorderLayout.NORTH);

        JPanel cards = new JPanel(new GridLayout(1, 2, 18, 18));
        cards.setOpaque(false);
        cards.setBorder(BorderFactory.createEmptyBorder(24, 24, 24, 24));
        cards.add(UiTheme.createStatCard("Total Equipment",
                String.valueOf(new EquipmentService().getAll().size()),
                "Equipment records"));
        cards.add(UiTheme.createStatCard("Open Issues",
                String.valueOf(getOpenIssueCount()),
                "Awaiting action"));
        dashboardTop.add(cards, BorderLayout.CENTER);
        content.add(dashboardTop, BorderLayout.NORTH);
        content.add(createRecentIssuePanel(),
                BorderLayout.CENTER);

        root.add(sidebar, BorderLayout.WEST);
        root.add(content, BorderLayout.CENTER);
        setContentPane(root);

        btnEquipment.addActionListener(evt ->
                new EquipmentManagementForm(session).setVisible(true));
        btnStockReport.addActionListener(evt ->
                new EquipmentStockReportForm().setVisible(true));
        btnIssues.addActionListener(evt ->
                new FacilityIssueDialog(this, session).setVisible(true));
        btnOverview.addActionListener(evt -> {
            FacilitiesMenuForm refreshed = new FacilitiesMenuForm(session);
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

    private JPanel createRecentIssuePanel() {
        JPanel panel = new JPanel(new BorderLayout());
        panel.setOpaque(false);
        panel.setBorder(BorderFactory.createEmptyBorder(0, 24, 24, 24));
        JLabel heading = new JLabel("Recent Facility Issues");
        heading.setFont(UiTheme.SEGOU_UI_BOLD);
        heading.setForeground(UiTheme.TEXT);
        heading.setBorder(BorderFactory.createEmptyBorder(0, 0, 10, 0));
        panel.add(heading, BorderLayout.NORTH);
        DefaultTableModel model = new DefaultTableModel(
                new Object[]{"Description", "Category", "Priority",
                    "Reported By", "Reported Date", "Status"}, 0) {
            @Override
            public boolean isCellEditable(int row, int column) {
                return false;
            }
        };
        java.util.List<FacilityIssue> issues;
        try {
            issues = new FacilitiesService()
                    .getIssues(session, null, null, null, null);
        } catch (IllegalArgumentException ex) {
            issues = java.util.Collections.emptyList();
        }
        for (int i = Math.max(0, issues.size() - 5); i < issues.size(); i++) {
            FacilityIssue issue = issues.get(i);
            model.addRow(new Object[]{issue.getDescription(), issue.getCategory(),
                issue.getPriority(), issue.getReportedBy(), issue.getReportedDate(),
                issue.getStatus()});
        }
        JTable table = new JTable(model);
        UiTheme.styleTable(table);
        panel.add(new JScrollPane(table), BorderLayout.CENTER);
        if (model.getRowCount() == 0) {
            JLabel empty = new JLabel("No facility issues have been reported.");
            empty.setForeground(UiTheme.MUTED);
            panel.add(empty, BorderLayout.SOUTH);
        }
        return panel;
    }

    private void refreshDashboard() {
        FacilitiesMenuForm refreshed = new FacilitiesMenuForm(session);
        refreshed.setBounds(getBounds());
        refreshed.setExtendedState(getExtendedState());
        refreshed.setVisible(true);
        dispose();
    }

    private int getOpenIssueCount() {
        try {
            return new FacilitiesService()
                    .getIssues(session, "Open", null, null, null).size();
        } catch (IllegalArgumentException ex) {
            return 0;
        }
    }

    public static void main(String args[]) {
        java.awt.EventQueue.invokeLater(() -> new LoginForm().setVisible(true));
    }
}
