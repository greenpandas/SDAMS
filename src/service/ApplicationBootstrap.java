package service;

import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;

public final class ApplicationBootstrap {

    private ApplicationBootstrap() {
    }

    public static void initialize(String[] args) {
        Path dataDirectory = Paths.get("data").toAbsolutePath().normalize();
        if (!Files.isDirectory(dataDirectory)
                || !Files.isRegularFile(dataDirectory.resolve("users.txt"))) {
            throw new IllegalStateException(
                    "The application data directory or users.txt is missing: "
                    + dataDirectory);
        }

        DataMigrationService migration = new DataMigrationService();
        migration.migrateLegacyFiles();
        if (hasSeedArgument(args)) {
            migration.seedDemoData();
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
