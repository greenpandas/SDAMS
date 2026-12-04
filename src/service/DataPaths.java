package service;

import java.nio.file.InvalidPathException;
import java.nio.file.Path;
import java.nio.file.Paths;

public final class DataPaths {

    private static final Path DATA_DIRECTORY = configuredDataDirectory();

    private DataPaths() {
    }

    public static Path dataDirectory() {
        return DATA_DIRECTORY;
    }

    public static Path file(String name) {
        if (name == null || name.trim().isEmpty()) {
            throw new IllegalArgumentException("A data file name is required.");
        }
        Path relative = Paths.get(name);
        if (relative.isAbsolute()) {
            throw new IllegalArgumentException(
                    "Data file paths must be relative to the data directory.");
        }
        Path resolved = DATA_DIRECTORY.resolve(relative).normalize();
        if (!resolved.startsWith(DATA_DIRECTORY)) {
            throw new IllegalArgumentException(
                    "Data file paths must remain inside the data directory.");
        }
        return resolved;
    }

    public static Path resolve(String path) {
        if (path == null || path.trim().isEmpty()) {
            throw new IllegalArgumentException("A path is required.");
        }
        Path supplied = Paths.get(path);
        if (supplied.isAbsolute()) {
            return supplied.normalize();
        }
        if (supplied.getNameCount() > 0
                && "data".equalsIgnoreCase(supplied.getName(0).toString())) {
            supplied = supplied.getNameCount() == 1
                    ? Paths.get("") : supplied.subpath(1, supplied.getNameCount());
        }
        return file(supplied.toString());
    }

    private static Path configuredDataDirectory() {
        String configured = System.getProperty("sdams.dataDir");
        if (configured == null || configured.trim().isEmpty()) {
            configured = System.getenv("SDAMS_DATA_DIR");
        }
        try {
            Path directory = configured == null || configured.trim().isEmpty()
                    ? Paths.get("data") : Paths.get(configured.trim());
            return directory.toAbsolutePath().normalize();
        } catch (InvalidPathException ex) {
            throw new IllegalStateException(
                    "The configured SDAMS data directory is invalid.", ex);
        }
    }
}
