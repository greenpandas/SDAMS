/*
 * Click nbfs://nbhost/SystemFileSystem/Templates/Licenses/license-default.txt to change this license
 * Click nbfs://nbhost/SystemFileSystem/Templates/Classes/Class.java to edit this template
 */
package service;

import filehandling.FileManager;
import java.io.BufferedReader;
import java.io.FileReader;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.time.format.DateTimeParseException;
import java.util.ArrayList;
import model.User;

public class BookingService {

    public boolean cancelBooking(String studentId, String classId) {
        if (studentId == null || studentId.trim().isEmpty()
                || classId == null || classId.trim().isEmpty()) {
            return false;
        }
        studentId = studentId.trim();
        classId = classId.trim();

        ArrayList<User> users = new FileManager().readUsers();
        String resolvedStudentId = null;
        for (User user : users) {
            if ("Student".equalsIgnoreCase(user.getRole())
                    && ((user.getUserId() != null
                    && user.getUserId().equalsIgnoreCase(studentId))
                    || (user.getUsername() != null
                    && user.getUsername().equalsIgnoreCase(studentId)))) {
                resolvedStudentId = user.getUserId();
                break;
            }
        }
        if (resolvedStudentId == null) {
            return false;
        }

        return new FileManager().updateBookingStatus(
                resolvedStudentId, classId, "Cancelled");
    }

    public boolean bookClass(String studentId, String classId) {
        if (studentId == null || classId == null
                || studentId.trim().isEmpty() || classId.trim().isEmpty()) {
            return false;
        }
        studentId = studentId.trim();
        classId = classId.trim();

        ArrayList<User> users = new FileManager().readUsers();
        String resolvedStudentId = null;
        for (User user : users) {
            if ("Student".equalsIgnoreCase(user.getRole())
                    && ((user.getUserId() != null
                    && user.getUserId().equalsIgnoreCase(studentId))
                    || (user.getUsername() != null
                    && user.getUsername().equalsIgnoreCase(studentId)))) {
                resolvedStudentId = user.getUserId();
                break;
            }
        }
        if (resolvedStudentId == null) {
            return false;
        }
        studentId = resolvedStudentId;

        boolean classExists = false;
        try (BufferedReader reader = new BufferedReader(
                new FileReader("data/classes.txt"))) {
            String line;
            while ((line = reader.readLine()) != null) {
                String[] data = line.split(",", -1);
                if (data.length >= 4
                        && data[0].trim().equalsIgnoreCase(classId)) {
                    if (data.length >= 7
                            && !"Scheduled".equalsIgnoreCase(data[6].trim())) {
                        return false;
                    }
                    try {
                        LocalDateTime classTime = LocalDateTime.of(
                                LocalDate.parse(data[2].trim()),
                                LocalTime.parse(data[3].trim()));
                        if (!classTime.isAfter(LocalDateTime.now())) {
                            return false;
                        }
                    } catch (DateTimeParseException ex) {
                        return false;
                    }
                    classExists = true;
                    break;
                }
            }
        } catch (Exception ignored) {
            return false;
        }
        if (!classExists) {
            return false;
        }

        try (BufferedReader reader = new BufferedReader(
                new FileReader("data/bookings.txt"))) {
            String line;
            while ((line = reader.readLine()) != null) {
                String[] data = line.split(",", -1);
                if (data.length >= 3
                        && data[0].trim().equalsIgnoreCase(studentId)
                        && data[1].trim().equalsIgnoreCase(classId)
                        && "Booked".equalsIgnoreCase(data[2].trim())) {
                    return false;
                }
            }
        } catch (Exception ex) {
            return false;
        }

        return new FileManager().saveBooking(
                studentId + "," + classId + ",Booked");
    }
}
