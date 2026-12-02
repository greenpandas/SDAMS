package gui;

import java.awt.BorderLayout;
import java.awt.Dimension;
import java.util.List;
import javax.swing.BorderFactory;
import javax.swing.JDialog;
import javax.swing.JFrame;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTable;
import javax.swing.JTextField;
import javax.swing.table.DefaultTableModel;
import javax.swing.table.TableRowSorter;
import model.Rating;
import model.ClassSchedule;
import service.DropdownService;
import service.RatingService;

public final class InstructorRatingDialog extends JDialog {

    private final String instructorId;
    private final JTextField search = new JTextField();
    private final JLabel summary = new JLabel();
    private final DefaultTableModel model = new DefaultTableModel(
            new Object[]{"Student", "Class", "Discipline", "Class Date",
                "Class Time", "Score", "Submitted"}, 0) {
        @Override
        public boolean isCellEditable(int row, int column) {
            return false;
        }
    };
    private final JTable table = new JTable(model);
    private final TableRowSorter<DefaultTableModel> sorter =
            new TableRowSorter<>(model);

    public InstructorRatingDialog(JFrame owner, String instructorId) {
        super(owner, "Instructor Ratings", true);
        this.instructorId = instructorId == null ? "" : instructorId;
        setDefaultCloseOperation(DISPOSE_ON_CLOSE);
        setSize(780, 480);
        setMinimumSize(new Dimension(620, 380));
        setLocationRelativeTo(owner);
        build();
        loadRows("");
    }

    private void build() {
        JPanel root = new JPanel(new BorderLayout(10, 10));
        root.setBorder(BorderFactory.createEmptyBorder(18, 18, 18, 18));
        root.setBackground(UiTheme.CONTENT);
        JPanel top = new JPanel(new BorderLayout());
        top.setOpaque(false);
        top.add(UiTheme.createHeader("Student Ratings",
                "Instructor-scoped results, newest first"), BorderLayout.NORTH);
        JPanel filters = new JPanel(new BorderLayout(8, 8));
        filters.setOpaque(false);
        filters.add(new JLabel("Filter"), BorderLayout.WEST);
        UiTheme.styleField(search);
        filters.add(search, BorderLayout.CENTER);
        top.add(filters, BorderLayout.CENTER);
        summary.setBorder(BorderFactory.createEmptyBorder(8, 4, 4, 4));
        top.add(summary, BorderLayout.SOUTH);
        root.add(top, BorderLayout.NORTH);
        UiTheme.styleTable(table);
        table.setRowSorter(sorter);
        root.add(new JScrollPane(table), BorderLayout.CENTER);
        javax.swing.JButton close = UiTheme.createButton("Close", UiTheme.MUTED);
        JPanel actions = new JPanel();
        actions.setOpaque(false);
        actions.add(close);
        root.add(actions, BorderLayout.SOUTH);
        setContentPane(root);

        search.getDocument().addDocumentListener(new javax.swing.event.DocumentListener() {
            @Override
            public void insertUpdate(javax.swing.event.DocumentEvent event) {
                loadRows(search.getText());
            }
            @Override
            public void removeUpdate(javax.swing.event.DocumentEvent event) {
                loadRows(search.getText());
            }
            @Override
            public void changedUpdate(javax.swing.event.DocumentEvent event) {
                loadRows(search.getText());
            }
        });
        close.addActionListener(event -> dispose());
    }

    private void loadRows(String query) {
        model.setRowCount(0);
        List<Rating> ratings = instructorId.trim().isEmpty()
                ? java.util.Collections.emptyList()
                : new RatingService().getRatings(instructorId, "");
        DropdownService lookups = new DropdownService();
        for (Rating rating : ratings) {
            String student = lookups.getStudentName(rating.getStudentId());
            ClassSchedule schedule = rating.getClassId().isEmpty()
                    ? null : lookups.getClassSchedule(rating.getClassId());
            String classLabel = schedule == null ? "Legacy / unresolved"
                    : schedule.getClassName();
            String discipline = schedule == null ? "—"
                    : lookups.getDiscipline(schedule.getClassName());
            String classDate = schedule == null ? "—"
                    : schedule.getDate().toString();
            String classTime = schedule == null ? "—"
                    : schedule.getStartTime().toString();
            String submitted = rating.getRatedAt() == null
                    || rating.getRatedAt().equals(java.time.LocalDateTime.MIN)
                    ? "Legacy" : rating.getRatedAt().toString();
            model.addRow(new Object[]{student, classLabel, discipline,
                classDate, classTime, rating.getValue(), submitted});
        }
        String filter = query == null ? "" : query.trim();
        sorter.setRowFilter(filter.isEmpty() ? null
                : javax.swing.RowFilter.regexFilter("(?i)"
                        + java.util.regex.Pattern.quote(filter)));
        double sum = 0;
        int count = sorter.getViewRowCount();
        for (int viewRow = 0; viewRow < count; viewRow++) {
            int modelRow = table.convertRowIndexToModel(viewRow);
            sum += ((Number) model.getValueAt(modelRow, 5)).doubleValue();
        }
        summary.setText("Ratings: " + count + "  |  Average: "
                + (count == 0 ? "N/A"
                : String.format(java.util.Locale.ROOT, "%.2f", sum / count)));
    }
}
