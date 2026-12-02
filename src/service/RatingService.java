package service;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.time.LocalDateTime;
import java.time.format.DateTimeParseException;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import model.Rating;

public final class RatingService {

    private static final Path FILE = Paths.get("data", "ratings.txt");

    public List<Rating> getRatings(String instructorId, String query) {
        String filter = query == null ? "" : query.trim().toLowerCase();
        List<Rating> ratings = new ArrayList<>();
        try {
            for (String line : Files.readAllLines(FILE, StandardCharsets.UTF_8)) {
                String[] fields = line.split(",", -1);
                if (fields.length < 3) {
                    continue;
                }
                try {
                    String classId = fields.length >= 5 ? fields[2].trim() : "";
                    String valueField = fields.length >= 5 ? fields[3].trim()
                            : fields[2].trim();
                    LocalDateTime ratedAt = fields.length >= 5
                            ? LocalDateTime.parse(fields[4].trim())
                            : LocalDateTime.MIN;
                    Rating rating = new Rating(fields[0].trim(),
                            fields[1].trim(), classId,
                            Integer.parseInt(valueField), ratedAt);
                    if ((instructorId == null || instructorId.trim().isEmpty()
                            || rating.getInstructorId().equalsIgnoreCase(
                                    instructorId.trim()))
                            && (filter.isEmpty()
                            || rating.getStudentId().toLowerCase().contains(filter)
                            || rating.getClassId().toLowerCase().contains(filter)
                            || rating.getInstructorId().toLowerCase().contains(filter))) {
                        ratings.add(rating);
                    }
                } catch (NumberFormatException | DateTimeParseException ignored) {
                    // Skip malformed rows in read-only views.
                }
            }
        } catch (IOException ex) {
            throw new IllegalStateException("Could not read ratings.", ex);
        }
        ratings.sort(Comparator.comparing(Rating::getRatedAt).reversed());
        return ratings;
    }

    public double average(String instructorId) {
        List<Rating> ratings = getRatings(instructorId, "");
        return ratings.isEmpty() ? 0
                : ratings.stream().mapToInt(Rating::getValue).average().orElse(0);
    }

    public int count(String instructorId) {
        return getRatings(instructorId, "").size();
    }

    public void printRatings(String instructorId) {
        for (Rating rating : getRatings(instructorId, "")) {
            System.out.println(rating.getStudentId() + " | "
                    + rating.getInstructorId() + " | " + rating.getClassId()
                    + " | " + rating.getValue() + " | " + rating.getRatedAt());
        }
    }
}
