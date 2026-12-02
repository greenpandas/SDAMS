package service;

import java.util.Arrays;
import java.util.Collections;
import java.util.List;

public final class ClassCatalogue {

    private static final List<String> CLASSES = Collections.unmodifiableList(
            Arrays.asList(
                    "Karate - Beginner", "Karate - Intermediate", "Karate - Advanced",
                    "Judo - Fundamentals", "Judo - Throws and Grappling",
                    "Taekwondo - Beginner", "Taekwondo - Intermediate",
                    "Taekwondo - Advanced", "MMA - Fundamentals", "MMA - Striking",
                    "MMA - Grappling", "Self-Defence - Fundamentals",
                    "Self-Defence - Situational Skills", "Fitness - Conditioning",
                    "Fitness - Strength and Mobility", "Sparring - Karate",
                    "Sparring - Judo", "Sparring - Taekwondo", "Sparring - MMA"));

    private ClassCatalogue() {
    }

    public static List<String> getClassNames() {
        return CLASSES;
    }

    public static List<String> getDisciplines() {
        return Collections.unmodifiableList(Arrays.asList(
                "Karate", "Judo", "Taekwondo", "MMA", "Self-Defence",
                "Fitness", "Sparring"));
    }

    public static List<String> getClassNames(String discipline) {
        List<String> names = new java.util.ArrayList<>();
        if (discipline == null || discipline.trim().isEmpty()) {
            return names;
        }
        for (String className : CLASSES) {
            if (getDiscipline(className).equalsIgnoreCase(discipline.trim())) {
                names.add(className);
            }
        }
        return Collections.unmodifiableList(names);
    }

    public static String getDiscipline(String className) {
        if (className == null) {
            return "";
        }
        int separator = className.indexOf(" - ");
        return separator < 0 ? "" : className.substring(0, separator).trim();
    }
}
