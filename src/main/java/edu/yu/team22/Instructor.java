package edu.yu.team22;

public class Instructor extends User {

    public Instructor(int userId, String fullName, String username) {
        super(userId, fullName, username);
    }

    @Override
    public String getRole() {
        return "INSTRUCTOR";
    }
}
