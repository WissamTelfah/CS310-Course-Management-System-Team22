package edu.yu.team22;

import java.sql.SQLException;

public class AuthService {

    private final DatabaseManager db;
    private User currentUser;

    public AuthService(DatabaseManager db) {
        this.db = db;
        this.currentUser = null;
    }

    public User signIn(String username, char[] password)
            throws SQLException {

        currentUser = null;

        currentUser = db.authenticateAccount(username, password)
                .orElseThrow(() -> new SecurityException(
                        "Invalid username or password"));

        return currentUser;
    }

    public void signOut() {
        currentUser = null;
    }

    public User requireRole(String role) {

        if (currentUser == null ||
                !currentUser.getRole().equals(role)) {
            throw new SecurityException("Access denied");
        }

        return currentUser;
    }

    public Student signUpStudent(String fullName,
                                 String username,
                                 char[] password)
            throws SQLException {

        if (fullName == null || fullName.isBlank()
                || username == null || username.isBlank()
                || password == null || password.length == 0) {

            throw new IllegalArgumentException(
                    "All fields are required");
        }

        Student student = (Student) db.createUser(
                "STUDENT", fullName, username, password);

        signOut();

        return student;
    }
}
