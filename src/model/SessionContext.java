package model;

public final class SessionContext {

    private final String userId;
    private final String fullName;
    private final String role;

    public SessionContext(String userId, String fullName, String role) {
        this.userId = userId == null ? "" : userId.trim();
        this.fullName = fullName == null ? "" : fullName.trim();
        this.role = role == null ? "" : role.trim();
    }

    public static SessionContext fromUser(User user) {
        if (user == null) {
            return new SessionContext("", "", "");
        }
        return new SessionContext(user.getUserId(), user.getName(),
                user.getRole());
    }

    public String getUserId() {
        return userId;
    }

    public String getFullName() {
        return fullName;
    }

    public String getRole() {
        return role;
    }

    public boolean hasRole(String expectedRole) {
        return expectedRole != null && role.equalsIgnoreCase(expectedRole);
    }
}
