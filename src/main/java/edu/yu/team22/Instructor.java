package edu.yu.team22;

/** Minimal instructor model required by Section. Coordinate with the teammate
 * responsible for user/account models before merging if they create this class. */
public class Instructor {
    private final int userId;
    private final String fullName;
    private final String username;

    public Instructor(int userId, String fullName, String username) {
        if (userId <= 0) throw new IllegalArgumentException("Instructor ID must be positive.");
        if (fullName == null || fullName.isBlank()) throw new IllegalArgumentException("Instructor name is required.");
        if (username == null || username.isBlank()) throw new IllegalArgumentException("Instructor username is required.");
        this.userId = userId; this.fullName = fullName.trim(); this.username = username.trim();
    }
    public int getUserId() { return userId; }
    public String getFullName() { return fullName; }
    public String getUsername() { return username; }
    @Override public String toString() { return fullName; }
}
