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
import javax.swing.JTextField;
import javax.swing.table.DefaultTableModel;
import model.FacilityIssue;
import service.DropdownService;
import service.FacilitiesService;
import service.IdGenerator;

public class FacilitiesMenuForm extends javax.swing.JFrame {

    public FacilitiesMenuForm() {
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
        javax.swing.JButton btnEquipment = UiTheme.createLargeNavigationButton("Equipment");
        javax.swing.JButton btnAddEquipment = UiTheme.createLargeNavigationButton("Add Equipment");
        javax.swing.JButton btnIssues = UiTheme.createLargeNavigationButton("Facility Issues");
        javax.swing.JButton btnLogout = UiTheme.createLargeNavigationButton(
                "Logout", UiTheme.DANGER);
        navigation.add(btnOverview);
        navigation.add(Box.createRigidArea(new Dimension(0, 4)));
        navigation.add(btnEquipment);
        navigation.add(Box.createRigidArea(new Dimension(0, 4)));
        navigation.add(btnAddEquipment);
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
                String.valueOf(UiTheme.countLines("data/equipment.txt")),
                "Equipment records"));
        cards.add(UiTheme.createStatCard("Open Issues",
                String.valueOf(new FacilitiesService()
                        .getIssues("Open", null).size()),
                "Awaiting action"));
        dashboardTop.add(cards, BorderLayout.CENTER);
        content.add(dashboardTop, BorderLayout.NORTH);
        content.add(createRecentIssuePanel(),
                BorderLayout.CENTER);

        root.add(sidebar, BorderLayout.WEST);
        root.add(content, BorderLayout.CENTER);
        setContentPane(root);

        btnEquipment.addActionListener(evt -> showEquipmentRecords());
        btnAddEquipment.addActionListener(evt -> showAddEquipmentDialog());
        btnIssues.addActionListener(evt -> new FacilityIssueDialog(this).setVisible(true));
        btnOverview.addActionListener(evt -> {
            FacilitiesMenuForm refreshed = new FacilitiesMenuForm();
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
        java.util.List<FacilityIssue> issues = new FacilitiesService()
                .getIssues(null, null);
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

    private void showEquipmentRecords() {
        DefaultTableModel model = new DefaultTableModel(
                new Object[]{"Equipment"}, 0) {
            @Override
            public boolean isCellEditable(int row, int column) {
                return false;
            }
        };
        for (gui.ComboItem equipment : new DropdownService().getEquipmentOptions()) {
            model.addRow(new Object[]{equipment.toString()});
        }
        JTable table = new JTable(model);
        UiTheme.styleTable(table);
        JOptionPane.showMessageDialog(this, new JScrollPane(table),
                "Equipment Records", JOptionPane.INFORMATION_MESSAGE);
    }

    private void showAddEquipmentDialog() {
        JTextField equipmentId = new JTextField();
        equipmentId.setEditable(false);
        JTextField equipmentName = new JTextField();
        UiTheme.styleField(equipmentId);
        UiTheme.styleField(equipmentName);
        try {
            equipmentId.setText(IdGenerator.nextId("E"));
        } catch (IllegalStateException ex) {
            JOptionPane.showMessageDialog(this,
                    "An equipment ID could not be generated. Check that the data folder is writable.",
                    "ID Generation Failed", JOptionPane.ERROR_MESSAGE);
            return;
        }
        JPanel form = new JPanel(new GridLayout(0, 2, 10, 8));
        form.setBorder(BorderFactory.createEmptyBorder(12, 12, 12, 12));
        form.add(new JLabel("Equipment ID"));
        form.add(equipmentId);
        form.add(new JLabel("Equipment Name"));
        form.add(equipmentName);
        if (JOptionPane.showConfirmDialog(this, form, "Add Equipment",
                JOptionPane.OK_CANCEL_OPTION, JOptionPane.PLAIN_MESSAGE)
                == JOptionPane.OK_OPTION) {
            boolean saved;
            try {
                saved = new FacilitiesService().addEquipment(
                        equipmentId.getText(), equipmentName.getText());
            } catch (IllegalStateException | IllegalArgumentException ex) {
                JOptionPane.showMessageDialog(this,
                        "Equipment could not be added: " + ex.getMessage(),
                        "Equipment", JOptionPane.ERROR_MESSAGE);
                return;
            }
            if (saved) {
                JOptionPane.showMessageDialog(this, "Equipment added successfully.",
                        "Equipment", JOptionPane.INFORMATION_MESSAGE);
                refreshDashboard();
            } else {
                JOptionPane.showMessageDialog(this,
                        "Equipment ID already exists or input is invalid.",
                        "Equipment", JOptionPane.ERROR_MESSAGE);
            }
        }
    }

    private void refreshDashboard() {
        FacilitiesMenuForm refreshed = new FacilitiesMenuForm();
        refreshed.setBounds(getBounds());
        refreshed.setExtendedState(getExtendedState());
        refreshed.setVisible(true);
        dispose();
    }

    public static void main(String args[]) {
        java.awt.EventQueue.invokeLater(() -> new FacilitiesMenuForm().setVisible(true));
    }
}
