package edu.yu.team22;

import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.time.DayOfWeek;
import java.time.LocalTime;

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

    // ==================== Member 3: Department Methods ====================

    List<Department> listDepartments() throws SQLException {
        String sql = "SELECT department_id, department_name FROM departments ORDER BY department_name";
        List<Department> departments = new ArrayList<>();
        try (PreparedStatement ps = connection.prepareStatement(sql); ResultSet rs = ps.executeQuery()) {
            while (rs.next()) departments.add(new Department(rs.getInt("department_id"), rs.getString("department_name")));
        }
        return departments;
    }

    Department createDepartment(String departmentName) throws SQLException {
        requireText(departmentName, "Department name");
        String sql = "INSERT INTO departments (department_name) VALUES (?)";
        try (PreparedStatement ps = connection.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
            ps.setString(1, departmentName.trim()); ps.executeUpdate();
            try (ResultSet keys = ps.getGeneratedKeys()) {
                if (keys.next()) return new Department(keys.getInt(1), departmentName.trim());
            }
        }
        throw new SQLException("Could not retrieve the new department ID.");
    }

    void renameDepartment(int departmentId, String newName) throws SQLException {
        requireText(newName, "Department name");
        try (PreparedStatement ps = connection.prepareStatement("UPDATE departments SET department_name = ? WHERE department_id = ?")) {
            ps.setString(1, newName.trim()); ps.setInt(2, departmentId);
            if (ps.executeUpdate() != 1) throw new SQLException("Department not found: " + departmentId);
        }
    }

    void deleteDepartment(int departmentId) throws SQLException {
        try (PreparedStatement ps = connection.prepareStatement("DELETE FROM departments WHERE department_id = ?")) {
            ps.setInt(1, departmentId);
            if (ps.executeUpdate() != 1) throw new SQLException("Department not found or still referenced by courses.");
        }
    }

    // ==================== Member 3: Course Methods ====================

    List<Course> listCourses() throws SQLException {
        String sql = """
                SELECT c.course_id, c.course_code, c.course_name,
                       d.department_id, d.department_name
                FROM courses c JOIN departments d ON d.department_id = c.department_id
                ORDER BY c.course_code
                """;
        List<Course> courses = new ArrayList<>();
        try (PreparedStatement ps = connection.prepareStatement(sql); ResultSet rs = ps.executeQuery()) {
            while (rs.next()) courses.add(courseFromRow(rs));
        }
        return courses;
    }

    Course createCourse(String courseCode, String courseName, int departmentId) throws SQLException {
        requireText(courseCode, "Course code"); requireText(courseName, "Course name");
        String sql = "INSERT INTO courses (course_code, course_name, department_id) VALUES (?, ?, ?)";
        try (PreparedStatement ps = connection.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
            ps.setString(1, courseCode.trim()); ps.setString(2, courseName.trim()); ps.setInt(3, departmentId); ps.executeUpdate();
            try (ResultSet keys = ps.getGeneratedKeys()) {
                if (keys.next()) return findCourse(keys.getInt(1)).orElseThrow(() -> new SQLException("Created course could not be read."));
            }
        }
        throw new SQLException("Could not retrieve the new course ID.");
    }

    void updateCourse(Course course) throws SQLException {
        if (course == null) throw new IllegalArgumentException("Course is required.");
        String sql = "UPDATE courses SET course_code = ?, course_name = ?, department_id = ? WHERE course_id = ?";
        try (PreparedStatement ps = connection.prepareStatement(sql)) {
            ps.setString(1, course.getCourseCode()); ps.setString(2, course.getCourseName());
            ps.setInt(3, course.getDepartment().getDepartmentId()); ps.setInt(4, course.getCourseId());
            if (ps.executeUpdate() != 1) throw new SQLException("Course not found: " + course.getCourseId());
        }
    }

    void deleteCourse(int courseId) throws SQLException {
        try (PreparedStatement ps = connection.prepareStatement("DELETE FROM courses WHERE course_id = ?")) {
            ps.setInt(1, courseId);
            if (ps.executeUpdate() != 1) throw new SQLException("Course not found or still has sections.");
        }
    }

    private Optional<Course> findCourse(int courseId) throws SQLException {
        String sql = """
                SELECT c.course_id, c.course_code, c.course_name, d.department_id, d.department_name
                FROM courses c JOIN departments d ON d.department_id = c.department_id
                WHERE c.course_id = ?
                """;
        try (PreparedStatement ps = connection.prepareStatement(sql)) {
            ps.setInt(1, courseId);
            try (ResultSet rs = ps.executeQuery()) { return rs.next() ? Optional.of(courseFromRow(rs)) : Optional.empty(); }
        }
    }

    private Course courseFromRow(ResultSet rs) throws SQLException {
        Department department = new Department(rs.getInt("department_id"), rs.getString("department_name"));
        return new Course(rs.getInt("course_id"), rs.getString("course_code"), rs.getString("course_name"), department);
    }

    // UML-compatible overloads; existing callers retain their original methods.
    Course createCourse(String code, String title, Department department) throws SQLException {
        if (department == null) throw new IllegalArgumentException("Department is required.");
        return createCourse(code, title, department.getDepartmentId());
    }

    void updateCourse(int courseId, String code, String title, Department department) throws SQLException {
        updateCourse(new Course(courseId, code, title, department));
    }

    // ==================== Member 3: Section Methods ====================

    List<Section> listSections() throws SQLException {
        String sql = "SELECT section_id FROM sections ORDER BY section_id";
        List<Section> sections = new ArrayList<>();
        try (PreparedStatement ps = connection.prepareStatement(sql); ResultSet rs = ps.executeQuery()) {
            while (rs.next()) findSection(rs.getInt("section_id")).ifPresent(sections::add);
        }
        return sections;
    }

    Optional<Section> findSection(int sectionId) throws SQLException {
        String sql = """
                SELECT s.section_id, s.section_number, s.capacity,
                       c.course_id, c.course_code, c.course_name,
                       d.department_id, d.department_name,
                       i.user_id AS instructor_id, i.full_name AS instructor_name, i.username AS instructor_username
                FROM sections s
                JOIN courses c ON c.course_id = s.course_id
                JOIN departments d ON d.department_id = c.department_id
                JOIN users i ON i.user_id = s.instructor_id AND i.role = 'INSTRUCTOR'
                WHERE s.section_id = ?
                """;
        try (PreparedStatement ps = connection.prepareStatement(sql)) {
            ps.setInt(1, sectionId);
            try (ResultSet rs = ps.executeQuery()) {
                if (!rs.next()) return Optional.empty();
                Department department = new Department(rs.getInt("department_id"), rs.getString("department_name"));
                Course course = new Course(rs.getInt("course_id"), rs.getString("course_code"), rs.getString("course_name"), department);
                Instructor instructor = new Instructor(rs.getInt("instructor_id"), rs.getString("instructor_name"), rs.getString("instructor_username"));
                List<Schedule> meetings = loadMeetings(sectionId);
                if (meetings.isEmpty()) throw new SQLException("Section " + sectionId + " has no schedule meetings.");
                return Optional.of(new Section(rs.getInt("section_id"), rs.getString("section_number"), course, instructor, rs.getInt("capacity"), meetings));
            }
        }
    }

    Section createSection(String sectionNumber, int courseId, int instructorId, int capacity, List<Schedule> meetings) throws SQLException {
        validateSectionInput(sectionNumber, capacity, meetings);
        validateInstructor(instructorId);
        int sectionId;
        beginWrite();
        try {
            String sql = "INSERT INTO sections (section_number, course_id, instructor_id, capacity) VALUES (?, ?, ?, ?)";
            try (PreparedStatement ps = connection.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
                ps.setString(1, sectionNumber.trim()); ps.setInt(2, courseId); ps.setInt(3, instructorId); ps.setInt(4, capacity); ps.executeUpdate();
                try (ResultSet keys = ps.getGeneratedKeys()) {
                    if (!keys.next()) throw new SQLException("Could not retrieve the new section ID.");
                    sectionId = keys.getInt(1);
                }
            }
            insertMeetings(sectionId, meetings);
            commit();
        } catch (SQLException | RuntimeException e) {
            rollback();
            throw e;
        }
        return findSection(sectionId).orElseThrow(() -> new SQLException("Created section could not be read."));
    }

    void updateSection(Section section) throws SQLException {
        if (section == null) throw new IllegalArgumentException("Section is required.");
        validateSectionInput(section.getSectionNumber(), section.getCapacity(), section.getMeetings());
        validateInstructor(section.getInstructor().getUserId());
        beginWrite();
        try {
            int enrolled = countEnrollments(section.getSectionId());
            if (section.getCapacity() < enrolled) throw new IllegalArgumentException("Capacity cannot be less than the current enrollment count (" + enrolled + ").");
            String sql = "UPDATE sections SET section_number = ?, course_id = ?, instructor_id = ?, capacity = ? WHERE section_id = ?";
            try (PreparedStatement ps = connection.prepareStatement(sql)) {
                ps.setString(1, section.getSectionNumber()); ps.setInt(2, section.getCourse().getCourseId());
                ps.setInt(3, section.getInstructor().getUserId()); ps.setInt(4, section.getCapacity()); ps.setInt(5, section.getSectionId());
                if (ps.executeUpdate() != 1) throw new SQLException("Section not found: " + section.getSectionId());
            }
            try (PreparedStatement ps = connection.prepareStatement("DELETE FROM schedules WHERE section_id = ?")) { ps.setInt(1, section.getSectionId()); ps.executeUpdate(); }
            insertMeetings(section.getSectionId(), section.getMeetings());
            commit();
        } catch (SQLException | RuntimeException e) { rollback(); throw e; }
    }

    Section createSection(Course course, String number, Instructor instructor,
                          int capacity, List<Schedule> meetings) throws SQLException {
        if (course == null || instructor == null) {
            throw new IllegalArgumentException("Course and instructor are required.");
        }
        return createSection(number, course.getCourseId(), instructor.getUserId(), capacity, meetings);
    }

    void updateSection(int sectionId, Instructor instructor, int capacity,
                       List<Schedule> meetings) throws SQLException {
        Section existing = findSection(sectionId)
                .orElseThrow(() -> new SQLException("Section not found: " + sectionId));
        updateSection(new Section(sectionId, existing.getNumber(), existing.getCourse(),
                instructor, capacity, meetings));
    }

    void deleteSection(int sectionId) throws SQLException {
        beginWrite();
        try {
            if (countEnrollments(sectionId) > 0) throw new IllegalStateException("Cannot delete a section while students are enrolled.");
            try (PreparedStatement ps = connection.prepareStatement("DELETE FROM sections WHERE section_id = ?")) {
                ps.setInt(1, sectionId);
                if (ps.executeUpdate() != 1) throw new SQLException("Section not found: " + sectionId);
            }
            commit();
        } catch (SQLException | RuntimeException e) { rollback(); throw e; }
    }

    private void validateInstructor(int instructorId) throws SQLException {
        try (PreparedStatement ps = connection.prepareStatement("SELECT 1 FROM users WHERE user_id = ? AND role = 'INSTRUCTOR'")) {
            ps.setInt(1, instructorId);
            try (ResultSet rs = ps.executeQuery()) { if (!rs.next()) throw new IllegalArgumentException("Selected user is not a valid instructor."); }
        }
    }

    private void validateSectionInput(String number, int capacity, List<Schedule> meetings) {
        requireText(number, "Section number");
        if (capacity <= 0) throw new IllegalArgumentException("Capacity must be positive.");
        if (meetings == null || meetings.isEmpty() || meetings.stream().anyMatch(m -> m == null)) throw new IllegalArgumentException("At least one valid schedule meeting is required.");
    }

    private void insertMeetings(int sectionId, List<Schedule> meetings) throws SQLException {
        String sql = "INSERT INTO schedules (section_id, day_of_week, start_time, end_time, class_room) VALUES (?, ?, ?, ?, ?)";
        try (PreparedStatement ps = connection.prepareStatement(sql)) {
            for (Schedule meeting : meetings) {
                ps.setInt(1, sectionId); ps.setString(2, meeting.getDay().name());
                ps.setString(3, meeting.getStartTime().toString()); ps.setString(4, meeting.getEndTime().toString());
                ps.setString(5, meeting.getClassroom()); ps.addBatch();
            }
            ps.executeBatch();
        }
    }

    private List<Schedule> loadMeetings(int sectionId) throws SQLException {
        String sql = "SELECT day_of_week, start_time, end_time, class_room FROM schedules WHERE section_id = ? ORDER BY day_of_week, start_time";
        List<Schedule> meetings = new ArrayList<>();
        try (PreparedStatement ps = connection.prepareStatement(sql)) {
            ps.setInt(1, sectionId);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) meetings.add(new Schedule(DayOfWeek.valueOf(rs.getString("day_of_week")),
                        LocalTime.parse(rs.getString("start_time")), LocalTime.parse(rs.getString("end_time")), rs.getString("class_room")));
            }
        }
        return meetings;
    }

    private int countEnrollments(int sectionId) throws SQLException {
        try (PreparedStatement ps = connection.prepareStatement("SELECT COUNT(*) FROM enrollments WHERE section_id = ?")) {
            ps.setInt(1, sectionId); try (ResultSet rs = ps.executeQuery()) { rs.next(); return rs.getInt(1); }
        }
    }

    private static void requireText(String value, String field) {
        if (value == null || value.isBlank()) throw new IllegalArgumentException(field + " cannot be empty.");
    }
    // ==================== Member 2: Account Methods ====================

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