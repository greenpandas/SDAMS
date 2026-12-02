package gui;

import filehandling.FileManager;
import java.awt.BorderLayout;
import java.awt.Dimension;
import java.awt.GridLayout;
import java.util.ArrayList;
import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JFrame;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTable;
import javax.swing.JTextField;
import javax.swing.RowFilter;
import javax.swing.table.DefaultTableModel;
import javax.swing.table.TableRowSorter;
import model.User;

public class StaffViewForm extends JFrame {

    private final JTable staffTable;
    private final DefaultTableModel staffModel;
    private final JTextField txtSearch;
    private final TableRowSorter<DefaultTableModel> sorter;
    private final JLabel lblCount;

    public StaffViewForm() {
        UiTheme.applyDefaults();

        staffModel = new DefaultTableModel(
                new Object[]{"Staff ID", "Name", "Username", "Role"}, 0) {
            @Override
            public boolean isCellEditable(int row, int column) {
                return false;
            }
        };
        staffTable = new JTable(staffModel);
        UiTheme.styleTable(staffTable);
        sorter = new TableRowSorter<>(staffModel);
        staffTable.setRowSorter(sorter);
        txtSearch = new JTextField();
        lblCount = new JLabel();

        initComponents();
        setTitle("SDAMS - Staff Information");
        setSize(900, 560);
        setMinimumSize(new Dimension(760, 480));
        setLocationRelativeTo(null);
        loadStaff();
    }

    private void initComponents() {
        setDefaultCloseOperation(JFrame.DISPOSE_ON_CLOSE);
        JPanel root = new JPanel(new BorderLayout());
        root.setBackground(UiTheme.CONTENT);
        root.add(UiTheme.createHeader("Staff Information",
                "Search and refresh non-student accounts"), BorderLayout.NORTH);

        JScrollPane scroll = new JScrollPane(staffTable);
        scroll.setBorder(BorderFactory.createLineBorder(UiTheme.BORDER));

        JPanel body = new JPanel(new BorderLayout());
        body.setOpaque(false);
        body.setBorder(BorderFactory.createEmptyBorder(24, 24, 24, 24));
        body.add(scroll, BorderLayout.CENTER);

        JPanel top = new JPanel(new BorderLayout(12, 12));
        top.setOpaque(false);
        top.setBorder(BorderFactory.createEmptyBorder(0, 0, 12, 0));
        JLabel searchLabel = UiTheme.createFieldLabel("Search staff");
        UiTheme.styleField(txtSearch);
        JButton btnSearch = UiTheme.createButton("Search", UiTheme.PRIMARY);
        JButton btnRefresh = UiTheme.createButton("Refresh", UiTheme.SUCCESS);
        JButton btnBack = UiTheme.createButton("Back", new java.awt.Color(71, 85, 105));

        JPanel searchRow = new JPanel(new GridLayout(1, 6, 10, 10));
        searchRow.setOpaque(false);
        searchRow.add(searchLabel);
        searchRow.add(txtSearch);
        searchRow.add(btnSearch);
        searchRow.add(btnRefresh);
        searchRow.add(btnBack);
        searchRow.add(lblCount);
        top.add(searchRow, BorderLayout.NORTH);
        top.add(UiTheme.createStatCard("Total Staff",
                String.valueOf(countStaff()), "Non-student accounts"),
                BorderLayout.CENTER);
        body.add(top, BorderLayout.NORTH);

        root.add(body, BorderLayout.CENTER);
        setContentPane(root);

        btnSearch.addActionListener(evt -> searchStaff());
        btnRefresh.addActionListener(evt -> loadStaff());
        btnBack.addActionListener(evt -> dispose());
        txtSearch.addActionListener(evt -> searchStaff());
        txtSearch.getDocument().addDocumentListener(
                new javax.swing.event.DocumentListener() {
                    public void insertUpdate(javax.swing.event.DocumentEvent event) {
                        filterStaff();
                    }
                    public void removeUpdate(javax.swing.event.DocumentEvent event) {
                        filterStaff();
                    }
                    public void changedUpdate(javax.swing.event.DocumentEvent event) {
                        filterStaff();
                    }
                });
    }

    private void loadStaff() {
        staffModel.setRowCount(0);
        ArrayList<User> users = new FileManager().readUsers();
        for (User user : users) {
            if (!"Student".equals(user.getRole())) {
                staffModel.addRow(new Object[]{
                    user.getUserId(), user.getName(),
                    user.getUsername(), user.getRole()
                });
            }
        }
        filterStaff();
        setTitle("SDAMS - Staff Information (" + staffModel.getRowCount() + ")");
    }

    private int countStaff() {
        int count = 0;
        for (User user : new FileManager().readUsers()) {
            if (!"Student".equals(user.getRole())) {
                count++;
            }
        }
        return count;
    }

    private void searchStaff() {
        filterStaff();
    }

    private void filterStaff() {
        String query = txtSearch.getText().trim();
        sorter.setRowFilter(query.isEmpty() ? null
                : RowFilter.regexFilter("(?i)"
                        + java.util.regex.Pattern.quote(query)));
        int matches = staffTable.getRowCount();
        lblCount.setForeground(UiTheme.MUTED);
        lblCount.setText(matches == 0 ? "No matching records found"
                : matches + " match" + (matches == 1 ? "" : "es"));
        if (!query.isEmpty() && matches > 0) {
            staffTable.setRowSelectionInterval(0, 0);
            staffTable.scrollRectToVisible(staffTable.getCellRect(0, 0, true));
        } else {
            staffTable.clearSelection();
        }
        setTitle("SDAMS - Staff Information (" + matches + " found)");
    }
}
