package gui;

import java.awt.Component;
import java.awt.Container;
import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import javax.swing.JButton;
import javax.swing.JComboBox;
import javax.swing.JFrame;
import javax.swing.JTable;
import javax.swing.JTextField;
import javax.swing.JScrollPane;
import javax.swing.JPanel;
import javax.swing.JLabel;
import javax.swing.SwingUtilities;
import javax.swing.border.Border;
import javax.swing.table.DefaultTableModel;
import java.awt.GridBagConstraints;
import java.awt.GridBagLayout;
import java.awt.GridLayout;
import model.ClassSchedule;
import model.User;
import service.ClassCatalogue;
import service.InstructorService;
import java.awt.Color;
import java.awt.event.FocusEvent;

public final class ManagementFormBehaviorTest {

    private ManagementFormBehaviorTest() {
    }

    public static void main(String[] args) throws Exception {
        SwingUtilities.invokeAndWait(() -> {
            try {
                testStudentManagement();
                testAdministratorManagement();
                testPaymentManagement();
                testScheduleForms();
                testLegacyFacilityIssues();
                testButtonStates();
                testOfficerButtonSizes();
                testReportsLayout();
                testManagementActionLayouts();
            } catch (Exception ex) {
                throw new AssertionError(ex);
            }
        });
        System.out.println("ManagementFormBehaviorTest: PASS");
    }

    private static void testStudentManagement() throws ReflectiveOperationException {
        StudentManagementForm form = new StudentManagementForm(
                sessionForRole("Administrator"));
        try {
            form.setVisible(false);
            JTextField id = field(form, "txtStudentId", JTextField.class);
            JTextField search = field(form, "txtSearch", JTextField.class);
            JTable table = field(form, "studentTable", JTable.class);
            int totalStudents = table.getRowCount();
            String proposedId = id.getText();
            assertTrue(!id.isEditable(), "student ID must be read-only");
            assertTrue(!hasButton(form, "Search"),
                    "student live filtering must not have a Search button");
            assertTrue(button(form, "Update").isEnabled() == false,
                    "Update starts disabled in Add mode");

            search.setText("S001");
            assertEquals(1, table.getRowCount(), "exact student ID filters the table");
            assertEquals(0, table.getSelectedRow(), "first match is selected");
            assertEquals("S001", id.getText(), "selected existing ID populates form");
            assertTrue(button(form, "Update").isEnabled(),
                    "selecting a record enters Edit mode");

            search.setText("Aiman");
            assertEquals(1, table.getRowCount(), "partial student name filters live");
            assertEquals("S001", id.getText(),
                    "partial name search populates the matching record");

            search.setText("No Such Student");
            assertEquals(0, table.getRowCount(), "unknown student shows no rows");
            assertEquals(proposedId, id.getText(),
                    "empty search result preserves the proposed ID");
            assertEquals(-1, table.getSelectedRow(),
                    "empty search result clears table selection");

            search.setText("");
            assertEquals(totalStudents, table.getRowCount(),
                    "clearing search restores students");
            assertEquals(proposedId, id.getText(),
                    "clearing search preserves the proposed ID");
            for (int i = 0; i < 5; i++) {
                button(form, "Clear").doClick();
            }
            assertEquals(proposedId, id.getText(),
                    "repeated Clear clicks do not generate or reserve IDs");
        } finally {
            form.dispose();
        }
    }

    private static void testAdministratorManagement()
            throws ReflectiveOperationException {
        AdminManagementForm form = new AdminManagementForm(
                sessionForRole("Manager"));
        try {
            form.setVisible(false);
            JTextField id = field(form, "txtAdminId", JTextField.class);
            JTextField search = field(form, "txtSearch", JTextField.class);
            JTable table = field(form, "adminTable", JTable.class);
            int totalAdministrators = table.getRowCount();
            String proposedId = id.getText();
            assertTrue(!id.isEditable(), "administrator ID must be read-only");
            assertTrue(!hasButton(form, "Search"),
                    "administrator live filtering must not have a Search button");

            search.setText("ADM001");
            assertEquals(1, table.getRowCount(), "exact admin ID filters the table");
            assertEquals("ADM001", id.getText(), "selected admin ID populates form");
            search.setText("Khairul");
            assertEquals(1, table.getRowCount(), "partial administrator name filters live");
            assertEquals("ADM002", id.getText(),
                    "partial name search selects the matching administrator");
            search.setText("not-found");
            assertEquals(0, table.getRowCount(), "unknown admin shows no rows");
            assertEquals(proposedId, id.getText(),
                    "no-match search preserves proposed admin ID");
            search.setText("");
            assertEquals(totalAdministrators, table.getRowCount(),
                    "clearing search restores admins");
            assertEquals(proposedId, id.getText(),
                    "clearing search preserves proposed admin ID");
            for (int i = 0; i < 5; i++) {
                button(form, "Clear").doClick();
            }

            assertEquals(proposedId, id.getText(),
                    "repeated Clear clicks preserve administrator ID");
        } finally {
            form.dispose();
        }
    }

    private static void testButtonStates() {
        JButton primary = UiTheme.createPrimaryButton("Save");
        assertReadable(primary, "primary button");
        primary.getModel().setRollover(true);
        assertReadable(primary, "hovered primary button");
        primary.getModel().setPressed(true);
        primary.getModel().setArmed(true);
        assertReadable(primary, "pressed primary button");
        primary.getModel().setPressed(false);
        primary.getModel().setArmed(false);
        primary.setEnabled(false);
        assertReadable(primary, "disabled primary button");
        primary.setEnabled(true);
        Border beforeFocus = primary.getBorder();
        FocusEvent focusGained = new FocusEvent(primary, FocusEvent.FOCUS_GAINED);
        for (java.awt.event.FocusListener listener : primary.getFocusListeners()) {
            listener.focusGained(focusGained);
        }

        assertTrue(beforeFocus != primary.getBorder(),
                "button keyboard focus must have a visible border change");
        FocusEvent focusLost = new FocusEvent(primary, FocusEvent.FOCUS_LOST);
        for (java.awt.event.FocusListener listener : primary.getFocusListeners()) {
            listener.focusLost(focusLost);
        }
        JButton changing = UiTheme.createPrimaryButton("Save");
        UiTheme.setActionButtonSize(changing);
        int originalWidth = changing.getPreferredSize().width;
        changing.setText("Update a significantly longer issue description");
        assertTrue(changing.getPreferredSize().width > originalWidth,
                "button preferred width follows its updated text");
        assertTrue(changing.getPreferredSize().width
                >= changing.getFontMetrics(changing.getFont())
                        .stringWidth(changing.getText()) + changing.getInsets().left
                        + changing.getInsets().right,
                "button text fits even after a label change");
        JPanel card = UiTheme.createStatCard("Revenue",
                "RM 123456789012345678901234567890.00", "Payments");
        JScrollPane valueScroll = findComponent(card, JScrollPane.class);
        assertTrue(valueScroll != null
                && valueScroll.getViewport().getView() instanceof JLabel,
                "long dashboard values remain accessible in a scroll pane");
    }

    private static void testReportsLayout() throws Exception {
        ReportsForm form = new ReportsForm(sessionForRole("Manager"));
        try {
            form.setSize(form.getMinimumSize());
            form.addNotify();
            form.validate();
            JTable table = field(form, "reportTable", JTable.class);
            assertTrue(table.getHeight() >= table.getRowHeight() * table.getRowCount(),
                    "report rows fit in the table viewport at minimum window size");
            for (String label : new String[]{"Revenue Report", "Staff Report",
                    "Export Filtered CSV", "Back"}) {
                JButton action = button(form, label);
                assertTrue(action.getWidth() >= action.getPreferredSize().width,
                        label + " fits at minimum report size");
            }
            DefaultTableModel model = field(form, "reportModel", DefaultTableModel.class);
            String longValue = "RM 1234567890123456789012345678901234567890.00";
            model.addRow(new Object[]{"Large amount", longValue});
            assertTrue(table.getColumnModel().getColumn(1).getPreferredWidth()
                    >= table.getFontMetrics(table.getFont()).stringWidth(longValue),
                    "long report values have a scrollable column wide enough for their text");
            assertEquals(JTable.AUTO_RESIZE_OFF, table.getAutoResizeMode(),
                    "large report values can be scrolled horizontally");
        } finally {
            form.dispose();
        }
    }

    private static void testManagementActionLayouts() {
        JFrame[] forms = {
            new ManagerMenuForm(sessionForRole("Manager")),
            new StaffManagementForm(sessionForRole("Administrator")),
            new EquipmentManagementForm(sessionForRole("Facilities Officer"))
        };
        String[][] labels = {
            {"Manage Administrators", "Reports"},
            {"Add New", "Save", "Update", "Delete", "Clear", "Back"},
            {"Add New", "Save", "Update", "Deactivate", "Delete", "Clear", "Back"}
        };
        try {
            for (int i = 0; i < forms.length; i++) {
                forms[i].setSize(forms[i].getMinimumSize());
                forms[i].addNotify();
                forms[i].validate();
                for (String label : labels[i]) {
                    JButton action = button(forms[i], label);
                    assertTrue(action.getWidth() >= action.getPreferredSize().width,
                            label + " fits in " + forms[i].getTitle());
                }
            }
        } finally {
            for (JFrame form : forms) {
                form.dispose();
            }
        }
    }

    private static void testOfficerButtonSizes()
            throws ReflectiveOperationException {
        AttendanceOfficerDashboard attendance = new AttendanceOfficerDashboard();
        FacilitiesMenuForm facilities = new FacilitiesMenuForm();
        FacilityIssueDialog issues = new FacilityIssueDialog(null);
        AttendanceTableDialog attendanceRecords =
                new AttendanceTableDialog(null, null, false);
        try {
            assertLargeNavigationButton(button(attendance, "View Attendance"),
                    "View Attendance navigation");
            assertLargeNavigationButton(button(attendance, "Record Attendance"),
                    "Record Attendance navigation");
            assertTrue(button(attendance, "Record Attendance")
                            .getPreferredSize().width
                            > button(attendance, "Overview").getPreferredSize().width,
                    "attendance navigation width scales with its longer label");
            Container attendanceNavigation =
                    button(attendance, "Record Attendance").getParent();
            Container attendanceSidebar = attendanceNavigation.getParent();
            assertTrue(attendanceSidebar.getPreferredSize().width
                            >= attendanceNavigation.getPreferredSize().width,
                    "attendance sidebar expands to fit its navigation labels");
            assertLargeNavigationButton(button(facilities, "Facility Issues"),
                    "Facility Issues navigation");
            assertLargeActionButton(button(issues, "New Issue"), "New Issue");
            assertLargeActionButton(button(issues, "Create Issue"), "Create Issue");
            assertLargeActionButton(button(issues, "Delete Issue"), "Delete Issue");
            assertLargeActionButton(button(issues, "Clear"), "Clear");
            assertLargeActionButton(button(issues, "Close"), "Close");
            assertLargeActionButton(button(attendanceRecords, "Record Attendance"),
                    "Record Attendance");
            assertLargeActionButton(button(attendanceRecords, "Correct Selected"),
                    "Correct Selected");
        } finally {
            attendance.dispose();
            facilities.dispose();
            issues.dispose();
            attendanceRecords.dispose();
        }
    }

    private static void assertLargeNavigationButton(JButton button, String label) {
        assertTrue(button.getPreferredSize().width >= 180
                        && button.getPreferredSize().height >= 50,
                label + " has room for its full label");
        int textWidth = button.getFontMetrics(button.getFont())
                .stringWidth(button.getText());
        java.awt.Insets insets = button.getInsets();
        java.awt.Insets margin = button.getMargin();
        assertTrue(button.getPreferredSize().width >= textWidth
                        + insets.left + insets.right + margin.left + margin.right,
                label + " preferred width includes its text and padding: preferred="
                        + button.getPreferredSize().width + ", required="
                        + (textWidth + insets.left + insets.right
                                + margin.left + margin.right));
    }

    private static void assertLargeActionButton(JButton button, String label) {
        assertTrue(button.getPreferredSize().width >= 140
                        && button.getPreferredSize().height >= 48,
                label + " has room for its full label");
        int textWidth = button.getFontMetrics(button.getFont())
                .stringWidth(button.getText());
        java.awt.Insets insets = button.getInsets();
        java.awt.Insets margin = button.getMargin();
        assertTrue(button.getPreferredSize().width >= textWidth
                        + insets.left + insets.right + margin.left + margin.right,
                label + " preferred width includes its text and padding");
    }

    private static void testLegacyFacilityIssues()
            throws ReflectiveOperationException {
        FacilityIssueDialog dialog = new FacilityIssueDialog(null,
                sessionForRole("Facilities Officer"));
        try {
            DefaultTableModel model = field(dialog, "model", DefaultTableModel.class);
            JTable table = field(dialog, "table", JTable.class);
            assertEquals(10, model.getRowCount(),
                    "legacy two-column facility issues load into the editor");
            assertEquals(13, model.getColumnCount(),
                    "facility issue view includes the complete persisted record");
            assertEquals(12, table.getColumnCount(),
                    "facility issue table retains the non-ID operational columns");
            assertEquals(0, table.getColumnModel().getColumn(0).getWidth(),
                    "facilities officer table hides reporter IDs");
            assertEquals(9, table.getColumnModel().getColumn(8).getModelIndex(),
                    "status styling targets the Status column after hiding IDs");
            assertEquals(0, table.getSelectedRow(),
                    "opening issue management selects and loads a record");
        } finally {
            dialog.dispose();
        }
    }

    private static void testScheduleForms() throws Exception {
            User instructor = new filehandling.FileManager().readUsers().stream()
                    .filter(user -> "Instructor".equalsIgnoreCase(user.getRole()))
                    .findFirst().orElseThrow(AssertionError::new);
            InstructorService service = new InstructorService(
                    model.SessionContext.fromUser(instructor));
            InstructorScheduleCreateDialog create =
                    new InstructorScheduleCreateDialog(null, service, () -> { });
            InstructorScheduleDialog manage = new InstructorScheduleDialog(null, service);
            try {
                JTextField classId = field(create, "classId", JTextField.class);
                JTextField instructorId = field(create, "instructorId", JTextField.class);
                JTextField instructorName = field(create, "instructorName", JTextField.class);
                JComboBox<String> classNameSelector =
                        field(create, "className", JComboBox.class);
                assertTrue(!classId.isEditable() && classId.getText().startsWith("CLS"),
                        "create schedule uses an automatically generated read-only ID");
                assertTrue(!instructorId.isEditable()
                                && instructor.getUserId().equals(instructorId.getText()),
                        "create schedule assigns the signed-in instructor");
                assertTrue(!instructorName.isEditable()
                                && instructor.getName().equals(instructorName.getText()),
                        "create schedule displays the instructor name read-only");
                assertTrue(!containsComponent(create, JTable.class),
                        "create schedule is a dedicated form without a management table");
                create.pack();
                create.setSize(create.getMinimumSize());
                create.validate();
                GridBagLayout formLayout =
                        (GridBagLayout) classNameSelector.getParent().getLayout();
                GridBagConstraints classNameConstraints =
                        formLayout.getConstraints(classNameSelector);
                assertTrue(classNameConstraints.weightx > 0
                                && classNameConstraints.fill == GridBagConstraints.HORIZONTAL,
                        "class name selector expands to show its full value");
                assertTrue(classNameSelector.getWidth() >= 350,
                        "class name selector remains wide at the minimum dialog size");
                JButton createButton = button(create, "Create Schedule");
                assertEquals(3, ((GridLayout) createButton.getParent().getLayout())
                        .getColumns(),
                        "create schedule actions receive equal, full-width buttons");
                assertTrue(createButton.getWidth()
                                >= createButton.getPreferredSize().width,
                        "Create Schedule button fits its full label");

                DefaultTableModel scheduleModel =
                        field(manage, "tableModel", DefaultTableModel.class);
                JTable table = field(manage, "table", JTable.class);
                JTextField search = field(manage, "search", JTextField.class);
                assertEquals(10, scheduleModel.getColumnCount(),
                        "schedule management shows all operational columns");
                assertEquals(service.listSchedules(instructor.getUserId()).size(),
                        scheduleModel.getRowCount(),
                        "schedule management is scoped to the logged-in instructor");
                assertTrue(!hasButton(manage, "Search") && !hasButton(manage, "Add Schedule"),
                        "schedule management has live search and does not create schedules");
                manage.pack();
                manage.setSize(manage.getMinimumSize());
                manage.validate();
                JButton updateSchedule = button(manage, "Update / Reschedule");
                assertEquals(2, ((GridLayout) updateSchedule.getParent().getLayout())
                        .getColumns(),
                        "management actions receive equal-width buttons for full labels");
                assertTrue(updateSchedule.getWidth()
                                >= updateSchedule.getPreferredSize().width,
                        "Update / Reschedule button fits its full label");
                String className = String.valueOf(scheduleModel.getValueAt(0, 1));
                search.setText(className);
                assertTrue(table.getRowCount() > 0 && table.getSelectedRow() == 0,
                        "schedule search filters live and selects the first result");
                int modelRow = table.convertRowIndexToModel(table.getSelectedRow());
                String selectedId = String.valueOf(scheduleModel.getValueAt(modelRow, 0));
                java.lang.reflect.Method selectedMethod =
                        manage.getClass().getDeclaredMethod("selectedSchedule");
                selectedMethod.setAccessible(true);
                ClassSchedule selected = (ClassSchedule) selectedMethod.invoke(manage);
                assertEquals(selectedId, selected.getClassId(),
                        "selected filtered schedule resolves through the model row");
                String selectedDiscipline = ClassCatalogue.getDiscipline(className);
                @SuppressWarnings("unchecked")
                JComboBox<String> disciplineFilter =
                        field(manage, "disciplineFilter", JComboBox.class);
                disciplineFilter.setSelectedItem(selectedDiscipline);
                for (int row = 0; row < table.getRowCount(); row++) {
                    int filteredModelRow = table.convertRowIndexToModel(row);
                    assertEquals(selectedDiscipline,
                            scheduleModel.getValueAt(filteredModelRow, 2),
                            "discipline filter updates the management table immediately");
                }
            } finally {
                create.dispose();
                manage.dispose();
            }
        }

    private static boolean containsComponent(Container root,
            Class<? extends Component> type) {
        for (Component component : root.getComponents()) {
            if (type.isInstance(component)) {
                return true;
            }
            if (component instanceof Container
                    && containsComponent((Container) component, type)) {
                return true;
            }
        }
        return false;
    }

    private static <T extends Component> T findComponent(Container root,
            Class<T> type) {
        for (Component component : root.getComponents()) {
            if (type.isInstance(component)) {
                return type.cast(component);
            }
            if (component instanceof Container) {
                T found = findComponent((Container) component, type);
                if (found != null) {
                    return found;
                }
            }
        }
        return null;
    }

    private static void assertReadable(JButton button, String message) {
        Color background = button.getBackground();
        Color foreground = button.getForeground();
        assertTrue(background.getRGB() != foreground.getRGB(),
                message + " must keep foreground and background distinct");
    }

    private static boolean hasButton(Container root, String text) {
        for (Component component : root.getComponents()) {
            if (component instanceof JButton
                    && text.equals(((JButton) component).getText())) {
                return true;
            }
            if (component instanceof Container
                    && hasButton((Container) component, text)) {
                return true;
            }
        }
        return false;
    }

    @SuppressWarnings("unchecked")
    private static void testPaymentManagement() throws Exception {
        PaymentManagementForm form = new PaymentManagementForm(
                sessionForRole("Administrator"));
        try {
            form.setVisible(false);
            JComboBox<ComboItem> students =
                    field(form, "cmbStudent", JComboBox.class);
            JTextField search = field(form, "txtSearch", JTextField.class);
            JTable table = field(form, "paymentTable", JTable.class);
            assertTrue(students.getItemCount() > 1,
                    "payment student selector includes a placeholder and eligible students");
            assertEquals("", students.getItemAt(0).getId(),
                    "payment selector starts at its default option");
            int s001Index = optionIndex(students, "S001");
            assertTrue(s001Index > 0,
                    "payment options retain the underlying student ID");
            assertTrue(students.getItemAt(s001Index).toString().contains("Aiman"),
                    "payment option displays a human-readable student name");
            assertTrue(!hasButton(form, "Search"),
                    "payment live filtering must not have a Search button");

            students.setSelectedIndex(s001Index);
            Path usersFile = Path.of("data", "users.txt");
            String originalUsers = Files.readString(usersFile, StandardCharsets.UTF_8);
            Files.writeString(usersFile,
                    "M001,manager,pw,Manager,Manager\n"
                    + "ADM001,admin1,pw,Admin One,Administrator\n",
                    StandardCharsets.UTF_8);
            invoke(form, "loadStudentOptions");
            assertEquals(1, students.getItemCount(),
                    "empty student data leaves only the default item");
            assertTrue(students.getItemAt(0).toString()
                            .contains("Select a student"),
                    "empty state keeps a useful placeholder");
            assertTrue(!button(form, "Add Payment").isEnabled(),
                    "payment submit is disabled when no students are eligible");
            Files.writeString(usersFile, originalUsers, StandardCharsets.UTF_8);
            invoke(form, "loadStudentOptions");
            students.setSelectedIndex(optionIndex(students, "S001"));
            invoke(form, "loadStudentOptions");
            assertEquals("S001",
                    students.getItemAt(students.getSelectedIndex()).getId(),
                    "a harmless dropdown refresh preserves its selected student");

            search.setText("S002");
            assertEquals(1, table.getRowCount(), "payment search filters live");
            assertEquals(0, table.getSelectedRow(), "first payment match is selected");
            assertEquals("S002",
                    students.getItemAt(students.getSelectedIndex()).getId(),
                    "selected payment populates the student selector");
            search.setText("absent-payment");
            assertEquals(0, table.getRowCount(), "no-match payment search is empty");
            assertEquals(0, students.getSelectedIndex(),
                    "no-match payment search clears stale student selection");
        } finally {
            form.dispose();
        }
    }

    private static <T> T field(Object target, String name, Class<T> type)
            throws ReflectiveOperationException {
        Field field = target.getClass().getDeclaredField(name);
        field.setAccessible(true);
        return type.cast(field.get(target));
    }

    private static model.SessionContext sessionForRole(String role) {
        return new filehandling.FileManager().readUsers().stream()
                .filter(user -> role.equalsIgnoreCase(user.getRole()))
                .findFirst()
                .map(model.SessionContext::fromUser)
                .orElseThrow(() -> new AssertionError(
                        "A " + role + " account is required for this GUI test"));
    }

    private static void invoke(Object target, String methodName)
            throws ReflectiveOperationException {
        Method method = target.getClass().getDeclaredMethod(methodName);
        method.setAccessible(true);
        method.invoke(target);
    }

    private static int optionIndex(JComboBox<ComboItem> combo, String id) {
        for (int i = 0; i < combo.getItemCount(); i++) {
            if (id.equals(combo.getItemAt(i).getId())) {
                return i;
            }
        }
        return -1;
    }

    private static JButton button(Container root, String text) {
        for (Component component : root.getComponents()) {
            if (component instanceof JButton
                    && text.equals(((JButton) component).getText())) {
                return (JButton) component;
            }
            if (component instanceof Container) {
                try {
                    return button((Container) component, text);
                } catch (IllegalArgumentException ex) {
                    // Continue searching sibling containers.
                }
            }
        }
        throw new IllegalArgumentException("Button not found: " + text);
    }

    private static void assertEquals(Object expected, Object actual, String message) {
        if (!expected.equals(actual)) {
            throw new AssertionError(message + ": expected " + expected
                    + ", got " + actual);
        }
    }

    private static void assertTrue(boolean value, String message) {
        if (!value) {
            throw new AssertionError(message);
        }
    }
}
