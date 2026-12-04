package service;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.AtomicMoveNotSupportedException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.nio.file.StandardCopyOption;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

public final class IdGenerator {

    private static final Path SEQUENCE_FILE =
            Paths.get("data", "id-sequences.txt");
    private static final Path[] RECORD_FILES = {
        Paths.get("data", "users.txt"),
        Paths.get("data", "classes.txt"),
        Paths.get("data", "payments.txt"),
        Paths.get("data", "equipment.txt"),
        Paths.get("data", "issues.txt")
    };

    private IdGenerator() {
    }

    public static synchronized String nextId(String prefix) {
        String normalizedPrefix = normalizePrefix(prefix);
        Map<String, Integer> highWaterMarks = readHighWaterMarks();
        int highest = Math.max(highWaterMarks.containsKey(normalizedPrefix)
                ? highWaterMarks.get(normalizedPrefix) : 0,
                highestExistingId(normalizedPrefix));
        if (highest >= 999999) {
            throw new IllegalStateException("No IDs remain for prefix "
                    + normalizedPrefix + ".");
        }
        int next = highest + 1;
        return normalizedPrefix + String.format(Locale.ROOT, "%03d", next);
    }

    public static synchronized void commitId(String prefix, String id) {
        String normalizedPrefix = normalizePrefix(prefix);
        if (id == null) {
            throw new IllegalArgumentException("ID is required.");
        }
        String normalizedId = id.trim().toUpperCase(Locale.ROOT);
        int suffix = numericSuffix(normalizedId, normalizedPrefix);
        if (suffix == 0) {
            throw new IllegalArgumentException("ID does not match prefix "
                    + normalizedPrefix + ".");
        }

        Map<String, Integer> highWaterMarks = readHighWaterMarks();
        int reserved = highWaterMarks.containsKey(normalizedPrefix)
                ? highWaterMarks.get(normalizedPrefix) : 0;
        int existing = highestExistingId(normalizedPrefix);
        if (idExists(normalizedId)) {
            throw new IllegalStateException("ID " + normalizedId
                    + " is already in use.");
        }
        if (suffix == reserved && reserved > existing) {
            return;
        }
        if (suffix < Math.max(reserved, existing)
                || suffix > Math.max(reserved, existing) + 1) {
            throw new IllegalStateException("ID " + normalizedId
                    + " is no longer the next available ID.");
        }

        highWaterMarks.put(normalizedPrefix, Math.max(reserved, suffix));
        writeHighWaterMarks(highWaterMarks);
    }

    private static String normalizePrefix(String prefix) {
        if (prefix == null || !prefix.matches("[A-Za-z]{1,6}")) {
            throw new IllegalArgumentException(
                    "ID prefix must contain 1-6 letters.");
        }
        return prefix.toUpperCase(Locale.ROOT);
    }

    private static int highestExistingId(String prefix) {
        int highest = 0;
        try {
            for (Path records : RECORD_FILES) {
                if (!Files.exists(records)) {
                    continue;
                }
                for (String line : Files.readAllLines(records,
                        StandardCharsets.UTF_8)) {
                    String[] fields = line.split(",", -1);
                    if (fields.length > 0) {
                        highest = Math.max(highest,
                                numericSuffix(fields[0].trim(), prefix));
                    }
                }
            }
            return highest;
        } catch (IOException ex) {
            throw new IllegalStateException("Could not inspect existing IDs.", ex);
        }
    }

    private static boolean idExists(String id) {
        try {
            for (Path records : RECORD_FILES) {
                if (!Files.exists(records)) {
                    continue;
                }
                for (String line : Files.readAllLines(records,
                        StandardCharsets.UTF_8)) {
                    String[] fields = line.split(",", -1);
                    if (fields.length > 0
                            && fields[0].trim().equalsIgnoreCase(id)) {
                        return true;
                    }
                }
            }
            return false;
        } catch (IOException ex) {
            throw new IllegalStateException("Could not inspect existing IDs.", ex);
        }
    }

    private static Map<String, Integer> readHighWaterMarks() {
        Map<String, Integer> values = new LinkedHashMap<>();
        if (!Files.exists(SEQUENCE_FILE)) {
            return values;
        }

        try {
            for (String line : Files.readAllLines(SEQUENCE_FILE,
                    StandardCharsets.UTF_8)) {
                String[] fields = line.split(",", -1);
                if (fields.length != 2 || !fields[0].matches("[A-Z]{1,6}")) {
                    continue;
                }
                try {
                    int number = Integer.parseInt(fields[1].trim());
                    if (number >= 0) {
                        values.put(fields[0], Math.max(number,
                                values.containsKey(fields[0])
                                        ? values.get(fields[0]) : 0));
                    }
                } catch (NumberFormatException ignored) {
                    // A malformed sequence entry does not invalidate other prefixes.
                }
            }
            return values;
        } catch (IOException ex) {
            throw new IllegalStateException("Could not read the ID sequence file.", ex);
        }
    }

    private static int numericSuffix(String id, String prefix) {
        if (!id.regionMatches(true, 0, prefix, 0, prefix.length())
                || id.length() == prefix.length()) {
            return 0;
        }
        String suffix = id.substring(prefix.length());
        if (!suffix.matches("\\d+")) {
            return 0;
        }
        try {
            return Integer.parseInt(suffix);
        } catch (NumberFormatException ignored) {
            return 0;
        }
    }

    private static void writeHighWaterMarks(Map<String, Integer> values) {
        Path temporary = null;
        try {
            List<String> lines = new ArrayList<>();
            for (Map.Entry<String, Integer> entry : values.entrySet()) {
                lines.add(entry.getKey() + "," + entry.getValue());
            }
            temporary = Files.createTempFile(SEQUENCE_FILE.getParent(),
                    "id-sequences-", ".tmp");
            Files.write(temporary, lines, StandardCharsets.UTF_8);
            try {
                Files.move(temporary, SEQUENCE_FILE,
                        StandardCopyOption.REPLACE_EXISTING,
                        StandardCopyOption.ATOMIC_MOVE);
            } catch (AtomicMoveNotSupportedException ex) {
                Files.move(temporary, SEQUENCE_FILE,
                        StandardCopyOption.REPLACE_EXISTING);
            }
        } catch (IOException ex) {
            throw new IllegalStateException("Could not save the ID sequence file.", ex);
        } finally {
            if (temporary != null) {
                try {
                    Files.deleteIfExists(temporary);
                } catch (IOException ex) {
                    System.err.println("Could not remove temporary ID sequence file.");
                    ex.printStackTrace();
                }
            }
        }
    }
}
