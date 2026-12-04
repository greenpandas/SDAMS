package service;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.time.LocalDate;
import java.time.format.DateTimeParseException;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Locale;
import model.Equipment;
import model.SessionContext;
import filehandling.FileManager;

public final class EquipmentService {

    private static final Path EQUIPMENT_FILE =
            Paths.get("data", "equipment.txt");
    private static final Path ISSUES_FILE = Paths.get("data", "issues.txt");
    private static final List<String> CATEGORIES = Arrays.asList(
            "Protective Gear", "Training Equipment", "Mats and Flooring",
            "Fitness Equipment", "Cleaning Supplies", "Safety Equipment",
            "Other");
    private static final List<String> CONDITIONS = Arrays.asList(
            "Excellent", "Good", "Fair", "Damaged", "Out of Service");

    public static List<String> getCategories() {
        return CATEGORIES;
    }

    public static List<String> getConditions() {
        return CONDITIONS;
    }

    public List<Equipment> getAll() {
        if (!Files.exists(EQUIPMENT_FILE)) {
            return new ArrayList<>();
        }
        List<Equipment> equipment = new ArrayList<>();
        try {
            List<String> rows = Files.readAllLines(EQUIPMENT_FILE,
                    StandardCharsets.UTF_8);
            for (int index = 0; index < rows.size(); index++) {
                String[] fields = rows.get(index).split(",", -1);
                if (fields.length < 2) {
                    throw malformedRow(index);
                }
                equipment.add(parse(fields, index));
            }
            return equipment;
        } catch (IOException ex) {
            throw new IllegalStateException("Could not read equipment inventory.", ex);
        }
    }

    public Equipment add(String name, String category, int quantity,
            String condition, String location, int reorderLevel) {
        throw sessionRequired();
    }

    public Equipment addWithId(String id, String name, String category,
            int quantity, String condition, String location, int reorderLevel,
            boolean active) {
        throw sessionRequired();
    }

    public Equipment addWithId(SessionContext session, String id, String name,
            String category, int quantity, String condition, String location,
            int reorderLevel, boolean active) {
        requireFacilitiesOfficer(session);
        return addWithIdInternal(id, name, category, quantity, condition,
                location, reorderLevel, active);
    }

    private Equipment addWithIdInternal(String id, String name, String category,
            int quantity, String condition, String location, int reorderLevel,
            boolean active) {
        validate(id, name, category, quantity, condition, location, reorderLevel);
        List<Equipment> rows = getAll();
        if (rows.stream().anyMatch(row -> row.getEquipmentId()
                .equalsIgnoreCase(id.trim()))) {
            throw new IllegalArgumentException("Equipment ID already exists.");
        }
        IdGenerator.commitId("E", id.trim());
        Equipment added = new Equipment(id.trim(), name.trim(), category.trim(),
                quantity, condition.trim(), location.trim(), reorderLevel,
                LocalDate.now(), active);
        rows.add(added);
        write(rows);
        return added;
    }

    public boolean update(Equipment updated) {
        throw sessionRequired();
    }

    public boolean update(SessionContext session, Equipment updated) {
        requireFacilitiesOfficer(session);
        return updateInternal(updated);
    }

    private boolean updateInternal(Equipment updated) {
        if (updated == null) {
            return false;
        }
        validate(updated.getEquipmentId(), updated.getName(),
                updated.getCategory(), updated.getQuantity(),
                updated.getCondition(), updated.getLocation(),
                updated.getReorderLevel());
        List<Equipment> rows = getAll();
        boolean found = false;
        for (int index = 0; index < rows.size(); index++) {
            Equipment existing = rows.get(index);
            if (existing.getEquipmentId().equalsIgnoreCase(
                    updated.getEquipmentId().trim())) {
                rows.set(index, new Equipment(existing.getEquipmentId(),
                        updated.getName().trim(), updated.getCategory().trim(),
                        updated.getQuantity(), updated.getCondition().trim(),
                        updated.getLocation().trim(), updated.getReorderLevel(),
                        LocalDate.now(), updated.isActive()));
                found = true;
                break;
            }
        }
        if (found) {
            write(rows);
        }
        return found;
    }

    public boolean deactivate(String equipmentId) {
        throw sessionRequired();
    }

    public boolean deactivate(SessionContext session, String equipmentId) {
        requireFacilitiesOfficer(session);
        Equipment existing = find(equipmentId);
        if (existing == null) {
            return false;
        }
        return updateInternal(new Equipment(existing.getEquipmentId(), existing.getName(),
                existing.getCategory(), existing.getQuantity(),
                existing.getCondition(), existing.getLocation(),
                existing.getReorderLevel(), existing.getLastUpdated(), false));
    }

    public boolean delete(String equipmentId) {
        throw sessionRequired();
    }

    public boolean delete(SessionContext session, String equipmentId) {
        requireFacilitiesOfficer(session);
        if (blank(equipmentId)) {
            return false;
        }
        if (isReferencedByIssue(equipmentId)) {
            return false;
        }
        List<Equipment> rows = getAll();
        boolean removed = rows.removeIf(item -> item.getEquipmentId()
                .equalsIgnoreCase(equipmentId.trim()));
        if (removed) {
            write(rows);
        }
        return removed;
    }

    public boolean isReferencedByIssue(String equipmentId) {
        if (blank(equipmentId)) {
            return false;
        }
        if (!Files.exists(ISSUES_FILE)) {
            throw new IllegalStateException(
                    "Could not verify equipment references because issues.txt is missing.");
        }
        try {
            for (String line : Files.readAllLines(ISSUES_FILE,
                    StandardCharsets.UTF_8)) {
                String[] fields = line.split(",", -1);
                int equipmentColumn = fields.length >= 13 ? 5
                        : fields.length >= 10 ? 6 : -1;
                if (equipmentColumn >= 0
                        && fields[equipmentColumn].trim()
                                .equalsIgnoreCase(equipmentId.trim())) {
                    return true;
                }
            }
            return false;
        } catch (IOException ex) {
            throw new IllegalStateException(
                    "Could not verify equipment references.", ex);
        }
    }

    public Equipment find(String equipmentId) {
        if (blank(equipmentId)) {
            return null;
        }
        for (Equipment item : getAll()) {
            if (item.getEquipmentId().equalsIgnoreCase(equipmentId.trim())) {
                return item;
            }
        }
        return null;
    }

    public List<Equipment> filter(String query, String category,
            String condition, String location, String stockStatus) {
        String search = query == null ? "" : query.trim().toLowerCase(Locale.ROOT);
        List<Equipment> filtered = new ArrayList<>();
        for (Equipment item : getAll()) {
            if (!search.isEmpty()
                    && !item.getEquipmentId().toLowerCase(Locale.ROOT)
                            .contains(search)
                    && !item.getName().toLowerCase(Locale.ROOT).contains(search)
                    && !item.getLocation().toLowerCase(Locale.ROOT).contains(search)) {
                continue;
            }
            if (!matches(item.getCategory(), category)
                    || !matches(item.getCondition(), condition)
                    || !matches(item.getLocation(), location)
                    || !matches(item.getStockStatus(), stockStatus)) {
                continue;
            }
            filtered.add(item);
        }
        return filtered;
    }

    private Equipment parse(String[] fields, int row) {
        if (fields.length == 2) {
            return new Equipment(fields[0].trim(), fields[1].trim(), "Other",
                    0, "Good", "Not specified", 0, LocalDate.now(), true);
        }
        if (fields.length < 9) {
            throw malformedRow(row);
        }
        try {
            int quantity = Integer.parseInt(fields[3].trim());
            int reorderLevel = Integer.parseInt(fields[6].trim());
            LocalDate updated = LocalDate.parse(fields[7].trim());
            boolean active;
            if ("Active".equalsIgnoreCase(fields[8].trim())
                    || "true".equalsIgnoreCase(fields[8].trim())) {
                active = true;
            } else if ("Inactive".equalsIgnoreCase(fields[8].trim())
                    || "false".equalsIgnoreCase(fields[8].trim())) {
                active = false;
            } else {
                throw malformedRow(row);
            }
            if (quantity < 0 || reorderLevel < 0) {
                throw malformedRow(row);
            }
            if (!CATEGORIES.contains(fields[2].trim())
                    || !CONDITIONS.contains(fields[4].trim())) {
                throw malformedRow(row);
            }
            return new Equipment(fields[0].trim(), fields[1].trim(),
                    fields[2].trim(), quantity, fields[4].trim(),
                    fields[5].trim(), reorderLevel, updated, active);
        } catch (NumberFormatException | DateTimeParseException ex) {
            throw new IllegalStateException(
                    "equipment.txt contains invalid values on row "
                    + (row + 1) + ".", ex);
        }
    }

    private void write(List<Equipment> equipment) {
        List<String> rows = new ArrayList<>();
        for (Equipment item : equipment) {
            rows.add(String.join(",", item.getEquipmentId(), item.getName(),
                    item.getCategory(), Integer.toString(item.getQuantity()),
                    item.getCondition(), item.getLocation(),
                    Integer.toString(item.getReorderLevel()),
                    item.getLastUpdated().toString(),
                    item.isActive() ? "Active" : "Inactive"));
        }
        try {
            AtomicFileWriter.replaceLines(EQUIPMENT_FILE, rows);
        } catch (IOException ex) {
            throw new IllegalStateException("Could not save equipment inventory.", ex);
        }
    }

    private void validate(String id, String name, String category, int quantity,
            String condition, String location, int reorderLevel) {
        if (blank(id) || blank(name) || blank(category) || blank(condition)
                || blank(location) || containsComma(id) || containsComma(name)
                || containsComma(category) || containsComma(condition)
                || containsComma(location) || quantity < 0 || reorderLevel < 0
                || !CATEGORIES.contains(category.trim())
                || !CONDITIONS.contains(condition.trim())) {
            throw new IllegalArgumentException("Equipment details are invalid.");
        }
    }

    private IllegalStateException malformedRow(int row) {
        return new IllegalStateException(
                "equipment.txt contains a malformed record on row "
                + (row + 1) + ".");
    }

    private boolean containsComma(String value) {
        return value != null && value.contains(",");
    }

    private boolean matches(String value, String filter) {
        return blank(filter) || "All".equalsIgnoreCase(filter.trim())
                || value.equalsIgnoreCase(filter.trim());
    }

    private boolean blank(String value) {
        return value == null || value.trim().isEmpty();
    }

    private void requireFacilitiesOfficer(SessionContext session) {
        if (session == null || !(session.hasRole("Facilities Officer")
                || session.hasRole("FacilitiesOfficer"))) {
            throw new IllegalArgumentException(
                    "You are not authorised to manage equipment.");
        }
        boolean authenticated = new FileManager().readUsers().stream()
                .anyMatch(user -> ("Facilities Officer".equalsIgnoreCase(user.getRole())
                        || "FacilitiesOfficer".equalsIgnoreCase(user.getRole()))
                        && user.getUserId().equalsIgnoreCase(session.getUserId())
                        && user.getName().equals(session.getFullName()));
        if (!authenticated) {
            throw new IllegalArgumentException(
                    "You are not authorised to manage equipment.");
        }
    }

    private IllegalArgumentException sessionRequired() {
        return new IllegalArgumentException(
                "An authenticated Facilities Officer session is required.");
    }
}
