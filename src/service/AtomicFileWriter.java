package service;

import java.io.IOException;
import java.nio.ByteBuffer;
import java.nio.channels.FileChannel;
import java.nio.charset.StandardCharsets;
import java.nio.file.AtomicMoveNotSupportedException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.nio.file.StandardOpenOption;
import java.util.ArrayList;
import java.util.List;

public final class AtomicFileWriter {

    private AtomicFileWriter() {
    }

    public static synchronized void replaceLines(Path target, List<String> lines)
            throws IOException {
        String content = String.join(System.lineSeparator(), lines);
        if (!lines.isEmpty()) {
            content += System.lineSeparator();
        }
        replaceText(target, content);
    }

    public static synchronized void appendLine(Path target, String line)
            throws IOException {
        List<String> lines = Files.exists(target)
                ? new ArrayList<>(Files.readAllLines(target, StandardCharsets.UTF_8))
                : new ArrayList<>();
        lines.add(line);
        replaceLines(target, lines);
    }

    public static void replaceText(Path target, String content)
            throws IOException {
        Path absoluteTarget = target.toAbsolutePath();
        Path parent = absoluteTarget.getParent();
        if (parent == null || !Files.isDirectory(parent)) {
            throw new IOException("Target directory does not exist: " + parent);
        }

        Path temporary = Files.createTempFile(parent, "sdams-", ".tmp");
        try {
            byte[] bytes = content.getBytes(StandardCharsets.UTF_8);
            try (FileChannel channel = FileChannel.open(temporary,
                    StandardOpenOption.WRITE,
                    StandardOpenOption.TRUNCATE_EXISTING)) {
                ByteBuffer buffer = ByteBuffer.wrap(bytes);
                while (buffer.hasRemaining()) {
                    channel.write(buffer);
                }
                channel.force(true);
            }
            try {
                Files.move(temporary, absoluteTarget,
                        StandardCopyOption.REPLACE_EXISTING,
                        StandardCopyOption.ATOMIC_MOVE);
            } catch (AtomicMoveNotSupportedException ex) {
                Files.move(temporary, absoluteTarget,
                        StandardCopyOption.REPLACE_EXISTING);
            }
        } finally {
            Files.deleteIfExists(temporary);
        }
    }
}
