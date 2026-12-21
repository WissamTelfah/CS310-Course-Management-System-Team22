package edu.yu.team22;

import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.ArrayList;
import java.util.List;

public class DatabaseManager {

    // Attributes
    private String jdbcUrl;
    private Connection connection;

    // Constructor
    public DatabaseManager(String jdbcUrl) throws SQLException {
        this.jdbcUrl = jdbcUrl;
        this.connection = DriverManager.getConnection(this.jdbcUrl);

        try (Statement statement = connection.createStatement()) {
            statement.execute("PRAGMA foreign_keys = ON");
        } catch (SQLException e) {
            connection.close();
            throw e;
        }
    }

    // Initialize database
    void initialize() throws SQLException {

        String sql = """
                SELECT COUNT(*)
                FROM sqlite_master
                WHERE type = 'table'
                AND name IN ('users', 'departments', 'courses',
                             'sections', 'schedules', 'enrollments')
                """;

        try (Statement statement = connection.createStatement();
             ResultSet result = statement.executeQuery(sql)) {

            if (!result.next() || result.getInt(1) != 6) {
                throw new SQLException("Database tables are missing!");
            }
        }
    }

    // Close connection
    void close() throws SQLException {
        connection.close();
    }

    // Start transaction
    void beginWrite() throws SQLException {
        try (Statement statement = connection.createStatement()) {
            statement.execute("BEGIN IMMEDIATE");
        }
    }

    // Save transaction
    void commit() throws SQLException {
        try (Statement statement = connection.createStatement()) {
            statement.execute("COMMIT");
        }
    }

    // Cancel transaction
    void rollback() throws SQLException {
        try (Statement statement = connection.createStatement()) {
            statement.execute("ROLLBACK");
        }
    }

    // ==================== Member 4: Registration Methods ====================

    int availableSeats(int sectionId) throws SQLException {
        String sql = """
                SELECT s.capacity - COUNT(e.enrollment_id) AS available_seats
                FROM sections s
                LEFT JOIN enrollments e ON e.section_id = s.section_id
                WHERE s.section_id = ?
                GROUP BY s.section_id, s.capacity
                """;
        try (PreparedStatement ps = connection.prepareStatement(sql)) {
            ps.setInt(1, sectionId);
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    return rs.getInt("available_seats");
                }
                throw new SQLException("Section not found: " + sectionId);
            }
        }
    }

    boolean hasCourseEnrollment(int studentId, int courseId) throws SQLException {
        String sql = """
                SELECT 1
                FROM enrollments e
                JOIN sections s ON e.section_id = s.section_id
                WHERE e.student_id = ? AND s.course_id = ?
                LIMIT 1
                """;
        try (PreparedStatement ps = connection.prepareStatement(sql)) {
            ps.setInt(1, studentId);
            ps.setInt(2, courseId);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next();
            }
        }
    }

    List<Student> studentsInSection(int sectionId) throws SQLException {
        String sql = """
                SELECT u.user_id, u.full_name, u.username
                FROM enrollments e
                JOIN users u ON e.student_id = u.user_id
                WHERE e.section_id = ? AND u.role = 'STUDENT'
                ORDER BY u.full_name
                """;
        List<Student> students = new ArrayList<>();
        try (PreparedStatement ps = connection.prepareStatement(sql)) {
            ps.setInt(1, sectionId);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    students.add(new Student(
                            rs.getInt("user_id"),
                            rs.getString("full_name"),
                            rs.getString("username")
                    ));
                }
            }
        }
        return students;
    }

    boolean removeEnrollment(int studentId, int sectionId) throws SQLException {
        String sql = "DELETE FROM enrollments WHERE student_id = ? AND section_id = ?";
        try (PreparedStatement ps = connection.prepareStatement(sql)) {
            ps.setInt(1, studentId);
            ps.setInt(2, sectionId);
            return ps.executeUpdate() == 1;
        }
    }

    Enrollment insertEnrollment(int studentId, int sectionId) throws SQLException {
        String insertSql = "INSERT INTO enrollments (student_id, section_id) VALUES (?, ?)";
        int enrollmentId;
        try (PreparedStatement ps = connection.prepareStatement(insertSql, Statement.RETURN_GENERATED_KEYS)) {
            ps.setInt(1, studentId);
            ps.setInt(2, sectionId);
            ps.executeUpdate();
            try (ResultSet keys = ps.getGeneratedKeys()) {
                if (keys.next()) {
                    enrollmentId = keys.getInt(1);
                } else {
                    throw new SQLException("Failed to retrieve generated enrollment ID.");
                }
            }
        }

        Student student = null;
        String studentSql = "SELECT user_id, full_name, username FROM users WHERE user_id = ? AND role = 'STUDENT'";
        try (PreparedStatement ps = connection.prepareStatement(studentSql)) {
            ps.setInt(1, studentId);
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    student = new Student(
                            rs.getInt("user_id"),
                            rs.getString("full_name"),
                            rs.getString("username")
                    );
                }
            }
        }

        Section section = findSection(sectionId)
                .orElseThrow(() -> new SQLException("Section not found after insert: " + sectionId));

        return new Enrollment(enrollmentId, student, section);
    }

    List<Section> sectionsForStudent(int studentId) throws SQLException {
        String sql = """
                SELECT s.section_id
                FROM enrollments e
                JOIN sections s ON e.section_id = s.section_id
                WHERE e.student_id = ?
                ORDER BY s.section_id
                """;
        List<Section> sections = new ArrayList<>();
        try (PreparedStatement ps = connection.prepareStatement(sql)) {
            ps.setInt(1, studentId);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    findSection(rs.getInt("section_id")).ifPresent(sections::add);
                }
            }
        }
        return sections;
    }

    List<Section> sectionsForInstructor(int instructorId) throws SQLException {
        String sql = """
                SELECT section_id
                FROM sections
                WHERE instructor_id = ?
                ORDER BY section_id
                """;
        List<Section> sections = new ArrayList<>();
        try (PreparedStatement ps = connection.prepareStatement(sql)) {
            ps.setInt(1, instructorId);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    findSection(rs.getInt("section_id")).ifPresent(sections::add);
                }
            }
        }
        return sections;
    }
    // Member 2 - Account methods
    // Use fictional credentials only.

    private User readAccount(ResultSet rs) throws SQLException {
        int id = rs.getInt("user_id");
        String name = rs.getString("full_name");
        String username = rs.getString("username");

        return switch (rs.getString("role")) {
            case "STUDENT" -> new Student(id, name, username);
            case "INSTRUCTOR" -> new Instructor(id, name, username);
            case "ADMIN" -> new Admin(id, name, username);
            default -> throw new SQLException("Invalid account role");
        };
    }

    java.util.Optional<User> authenticateAccount(
            String username, char[] password) throws SQLException {

        if (username == null || username.isBlank()
                || password == null || password.length == 0) {
            return java.util.Optional.empty();
        }

        String sql = """
                SELECT user_id, full_name, username, role
                FROM users WHERE username = ? AND password = ?
                """;

        try (PreparedStatement ps = connection.prepareStatement(sql)) {
            ps.setString(1, username.strip());
            ps.setString(2, new String(password));

            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    return java.util.Optional.of(readAccount(rs));
                }
                return java.util.Optional.empty();
            }
        }
    }

    List<User> listUsers() throws SQLException {
        List<User> users = new ArrayList<>();

        String sql = """
                SELECT user_id, full_name, username, role
                FROM users ORDER BY user_id
                """;

        try (PreparedStatement ps = connection.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {

            while (rs.next()) {
                users.add(readAccount(rs));
            }
        }
        return users;
    }

    User createUser(String role, String fullName,
                    String username, char[] password)
            throws SQLException {

        if (!"STUDENT".equals(role)
                && !"INSTRUCTOR".equals(role)
                && !"ADMIN".equals(role)) {
            throw new IllegalArgumentException("Invalid role");
        }

        if (fullName == null || fullName.isBlank()
                || username == null || username.isBlank()
                || password == null || password.length == 0) {
            throw new IllegalArgumentException("All fields are required");
        }

        String sql = """
                INSERT INTO users (full_name, username, password, role)
                VALUES (?, ?, ?, ?)
                ON CONFLICT(username) DO NOTHING
                RETURNING user_id, full_name, username, role
                """;

        try (PreparedStatement ps = connection.prepareStatement(sql)) {
            ps.setString(1, fullName.strip());
            ps.setString(2, username.strip());
            ps.setString(3, new String(password));
            ps.setString(4, role);

            try (ResultSet rs = ps.executeQuery()) {
                if (!rs.next()) {
                    throw new IllegalArgumentException(
                            "Username already exists");
                }
                return readAccount(rs);
            }
        }
    }

    void renameUser(int userId, String fullName)
            throws SQLException {

        if (fullName == null || fullName.isBlank()) {
            throw new IllegalArgumentException("Full name is required");
        }

        String sql = "UPDATE users SET full_name = ? WHERE user_id = ?";

        try (PreparedStatement ps = connection.prepareStatement(sql)) {
            ps.setString(1, fullName.strip());
            ps.setInt(2, userId);

            if (ps.executeUpdate() != 1) {
                throw new SQLException("User not found");
            }
        }
    }

    void deleteUser(int userId) throws SQLException {
        String sql = "DELETE FROM users WHERE user_id = ?";

        try (PreparedStatement ps = connection.prepareStatement(sql)) {
            ps.setInt(1, userId);

            if (ps.executeUpdate() != 1) {
                throw new SQLException("User not found");
            }
        }
    }
}