package gui;

import java.util.Objects;

public final class ComboItem {

    private final String id;
    private final String displayText;

    public ComboItem(String id, String displayText) {
        this.id = id;
        this.displayText = Objects.requireNonNull(displayText, "displayText");
    }

    public String getId() {
        return id;
    }

    @Override
    public String toString() {
        return displayText;
    }
}
