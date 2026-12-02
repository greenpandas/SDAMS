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
}
