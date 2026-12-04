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
import model.SessionContext;
import model.User;

public final class RatingService {

    private static final Path FILE = Paths.get("data", "ratings.txt");
    private static final Path USERS_FILE = Paths.get("data", "users.txt");

    @Deprecated
    public List<Rating> getRatings(String instructorId, String query) {
        return new ArrayList<>();
    }

    public List<Rating> getRatings(SessionContext session, String query) {
        requireInstructor(session);
        return getRatingsForInstructor(session.getUserId(), query);
    }

    private List<Rating> getRatingsForInstructor(String instructorId,
            String query) {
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

    public List<Rating> getStudentRatings(User authenticatedStudent) {
        if (authenticatedStudent == null) {
            throw new IllegalArgumentException(
                    "You are not authorised to perform this operation.");
        }
        return getStudentRatings(SessionContext.fromUser(authenticatedStudent));
    }

    public List<Rating> getStudentRatings(SessionContext session) {
        if (session == null || !session.hasRole("Student")
                || session.getUserId().trim().isEmpty()) {
            throw new IllegalArgumentException(
                    "You are not authorised to perform this operation.");
        }
        String studentId = session.getUserId().trim();
        int matchingAccounts = 0;
        boolean storedAsStudent = false;
        try {
            for (String line : Files.readAllLines(USERS_FILE,
                    StandardCharsets.UTF_8)) {
                String[] fields = line.split(",", -1);
                if (fields.length >= 5
                        && fields[0].trim().equalsIgnoreCase(studentId)) {
                    matchingAccounts++;
                    storedAsStudent = "Student".equalsIgnoreCase(
                            fields[4].trim())
                            && fields[3].trim().equals(session.getFullName());
                }
            }
        } catch (IOException ex) {
            throw new IllegalStateException(
                    "Could not verify the authenticated student.", ex);
        }
        if (matchingAccounts != 1 || !storedAsStudent) {
            throw new IllegalArgumentException(
                    "You are not authorised to perform this operation.");
        }

        List<Rating> ratings = new ArrayList<>();
        for (Rating rating : getAllRatings()) {
            if (rating.getStudentId().equalsIgnoreCase(studentId)) {
                ratings.add(rating);
            }
        }
        return ratings;
    }

    @Deprecated
    public double average(String instructorId) {
        return 0;
    }

    public double average(SessionContext session) {
        requireInstructor(session);
        List<Rating> ratings = getRatingsForInstructor(
                session.getUserId(), "");
        return ratings.isEmpty() ? 0
                : ratings.stream().mapToInt(Rating::getValue).average().orElse(0);
    }

    @Deprecated
    public int count(String instructorId) {
        return 0;
    }

    public int count(SessionContext session) {
        requireInstructor(session);
        return getRatingsForInstructor(session.getUserId(), "").size();
    }

    public void printRatings(String instructorId) {
        System.out.println("Unauthenticated console rating viewing is disabled.");
    }

    private List<Rating> getAllRatings() {
        return getRatingsForInstructor(null, "");
    }

    private void requireInstructor(SessionContext session) {
        if (session == null || !session.hasRole("Instructor")
                || session.getUserId().trim().isEmpty()) {
            throw new IllegalArgumentException(
                    "You are not authorised to view ratings.");
        }
        try {
            boolean valid = Files.readAllLines(USERS_FILE,
                    StandardCharsets.UTF_8).stream()
                    .map(line -> line.split(",", -1))
                    .anyMatch(fields -> fields.length >= 5
                            && "Instructor".equalsIgnoreCase(fields[4].trim())
                            && fields[0].trim().equalsIgnoreCase(session.getUserId())
                            && fields[3].trim().equals(session.getFullName()));
            if (!valid) {
                throw new IllegalArgumentException(
                        "You are not authorised to view ratings.");
            }
        } catch (IOException ex) {
            throw new IllegalStateException(
                    "Could not verify the authenticated Instructor.", ex);
        }
    }

}
