package edu.yu.team22;

public class Student extends User {

    public Student(int userId, String fullName, String username) {
        super(userId, fullName, username);
    }

    @Override
    public String getRole() {
        return "STUDENT";
    }
}

