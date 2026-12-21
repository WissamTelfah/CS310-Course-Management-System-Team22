package edu.yu.team22;

public abstract class User {
    private final int userId;
    private String fullName;
    private final String username;

    protected User(int userId, String fullName, String username) {
        this.userId = userId;
        this.fullName = fullName;
        this.username = username;
    }

    public int getUserId() {
        return userId;
    }

    public String getFullName() {
        return fullName;
    }

    public void setFullName(String fullName) {
        this.fullName = fullName;
    }

    public String getUsername() {
        return username;
    }

    public abstract String getRole();
}



