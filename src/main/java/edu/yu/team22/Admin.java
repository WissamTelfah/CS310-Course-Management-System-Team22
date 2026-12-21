package edu.yu.team22;

public class Admin extends User {

    public Admin(int userId, String fullName, String username) {
        super(userId, fullName, username);
    }

    @Override
    public String getRole() {
        return "ADMIN";
    }
}