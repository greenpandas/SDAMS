package service;

import java.nio.file.Files;
import java.nio.file.Path;

public final class ApplicationBootstrap {

    private ApplicationBootstrap() {
    }

    public static void initialize(String[] args) {
        Path dataDirectory = DataPaths.dataDirectory();
        DataMigrationService migration = new DataMigrationService();
        migration.migrateLegacyFiles();
        if (hasSeedArgument(args)) {
            migration.seedDemoData();
        }
        Path usersFile = DataPaths.file("users.txt");
        if (!Files.isDirectory(dataDirectory)
                || !Files.isRegularFile(usersFile)) {
            throw new IllegalStateException(
                    "The application data directory or users.txt is missing: "
                    + dataDirectory);
        }
        if (new filehandling.FileManager().readUsers().isEmpty()) {
            throw new IllegalStateException("users.txt contains no accounts.");
        }
    }

    private static boolean hasSeedArgument(String[] args) {
        if (args == null) {
            return false;
        }
        for (String arg : args) {
            if ("--seed-demo-data".equals(arg)) {
                return true;
            }
        }
        return false;
    }
}
