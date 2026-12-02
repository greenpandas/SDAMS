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
import javax.swing.SwingUtilities;

public final class ManagementFormBehaviorTest {

    private ManagementFormBehaviorTest() {
    }

    public static void main(String[] args) throws Exception {
        SwingUtilities.invokeAndWait(() -> {
            try {
                testStudentManagement();
                testAdministratorManagement();
                testPaymentManagement();
            } catch (Exception ex) {
                throw new AssertionError(ex);
            }
        });
        System.out.println("ManagementFormBehaviorTest: PASS");
    }

    private static void testStudentManagement() throws ReflectiveOperationException {
        StudentManagementForm form = new StudentManagementForm();
        try {
            form.setVisible(false);
            JTextField id = field(form, "txtStudentId", JTextField.class);
            JTextField search = field(form, "txtSearch", JTextField.class);
            JTable table = field(form, "studentTable", JTable.class);
            String proposedId = id.getText();
            assertTrue(!id.isEditable(), "student ID must be read-only");
            assertTrue(button(form, "Update").isEnabled() == false,
                    "Update starts disabled in Add mode");

            search.setText("S001");
            assertEquals(1, table.getRowCount(), "exact student ID filters the table");
            assertEquals(0, table.getSelectedRow(), "first match is selected");
            assertEquals("S001", id.getText(), "selected existing ID populates form");
            assertTrue(button(form, "Update").isEnabled(),
                    "selecting a record enters Edit mode");

            search.setText("Aina");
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
            assertEquals(3, table.getRowCount(), "clearing search restores students");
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
        AdminManagementForm form = new AdminManagementForm();
        try {
            form.setVisible(false);
            JTextField id = field(form, "txtAdminId", JTextField.class);
            JTextField search = field(form, "txtSearch", JTextField.class);
            JTable table = field(form, "adminTable", JTable.class);
            String proposedId = id.getText();
            assertTrue(!id.isEditable(), "administrator ID must be read-only");

            search.setText("ADM001");
            assertEquals(1, table.getRowCount(), "exact admin ID filters the table");
            assertEquals("ADM001", id.getText(), "selected admin ID populates form");
            search.setText("Admin Two");
            assertEquals(1, table.getRowCount(), "partial administrator name filters live");
            assertEquals("ADM002", id.getText(),
                    "partial name search selects the matching administrator");
            search.setText("not-found");
            assertEquals(0, table.getRowCount(), "unknown admin shows no rows");
            assertEquals(proposedId, id.getText(),
                    "no-match search preserves proposed admin ID");
            search.setText("");
            assertEquals(2, table.getRowCount(), "clearing search restores admins");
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

    @SuppressWarnings("unchecked")
    private static void testPaymentManagement() throws Exception {
        PaymentManagementForm form = new PaymentManagementForm();
        try {
            form.setVisible(false);
            JComboBox<ComboItem> students =
                    field(form, "cmbStudent", JComboBox.class);
            JTextField search = field(form, "txtSearch", JTextField.class);
            JTable table = field(form, "paymentTable", JTable.class);
            assertEquals(3, students.getItemCount(),
                    "payment student selector includes placeholder and both students");
            assertEquals("", students.getItemAt(0).getId(),
                    "payment selector starts at its default option");
            assertEquals("S001", students.getItemAt(1).getId(),
                    "payment options retain the underlying student ID");
            assertTrue(students.getItemAt(1).toString().contains("Aina"),
                    "payment option displays a human-readable student name");

            students.setSelectedIndex(1);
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
            students.setSelectedIndex(1);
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

    private static void invoke(Object target, String methodName)
            throws ReflectiveOperationException {
        Method method = target.getClass().getDeclaredMethod(methodName);
        method.setAccessible(true);
        method.invoke(target);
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
