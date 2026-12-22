package edu.yu.team22;

import java.sql.SQLException;
import java.util.List;

public class EnrollmentService {

    private final DatabaseManager db;
    private final AuthService auth;

    public EnrollmentService(DatabaseManager db, AuthService auth) {
        this.db = db;
        this.auth = auth;
    }

    // Get all available sections for students
    public List<Section> listOfferings() throws SQLException {
        auth.requireRole("STUDENT");
        return db.listSections();
    }

    // Get remaining seats in a section
    public int availableSeats(int sectionId) throws SQLException {
        auth.requireRole("STUDENT");
        return db.availableSeats(sectionId);
    }

    // Register current student in a section
    public Enrollment register(int sectionId) throws SQLException {
        User currentUser = auth.requireRole("STUDENT");
        int studentId = currentUser.getUserId();

        db.beginWrite();
        try {
            Section section = db.findSection(sectionId).orElse(null);
            if (section == null) {
                throw new IllegalArgumentException("Section not found: " + sectionId);
            }

            // Check if student is already enrolled in the same course
            int courseId = section.getCourse().getCourseId();
            if (db.hasCourseEnrollment(studentId, courseId)) {
                throw new IllegalStateException("Already enrolled in another section of this course.");
            }

            // Check if there are empty seats
            if (db.availableSeats(sectionId) <= 0) {
                throw new IllegalStateException("Section is full.");
            }

            Enrollment enrollment = db.insertEnrollment(studentId, sectionId);
            db.commit();
            return enrollment;

        } catch (SQLException e) {
            db.rollback();
            throw e;
        } catch (RuntimeException e) {
            db.rollback();
            throw e;
        }
    }

    // Withdraw current student from a section
    public void withdraw(int sectionId) throws SQLException {
        User currentUser = auth.requireRole("STUDENT");
        int studentId = currentUser.getUserId();

        db.beginWrite();
        try {
            boolean removed = db.removeEnrollment(studentId, sectionId);
            if (!removed) {
                throw new IllegalStateException("No active enrollment found for this section.");
            }
            db.commit();
        } catch (SQLException e) {
            db.rollback();
            throw e;
        } catch (RuntimeException e) {
            db.rollback();
            throw e;
        }
    }

    // Get current student's timetable
    public List<Section> myTimetable() throws SQLException {
        User currentUser = auth.requireRole("STUDENT");
        return db.sectionsForStudent(currentUser.getUserId());
    }

    // Get sections taught by current instructor
    public List<Section> mySections() throws SQLException {
        User currentUser = auth.requireRole("INSTRUCTOR");
        return db.sectionsForInstructor(currentUser.getUserId());
    }

    // Get students enrolled in a section (only for the instructor teaching it)
    public List<Student> roster(int sectionId) throws SQLException {
        User currentUser = auth.requireRole("INSTRUCTOR");

        Section section = db.findSection(sectionId).orElse(null);
        if (section == null) {
            throw new IllegalArgumentException("Section not found: " + sectionId);
        }

        if (section.getInstructor().getUserId() != currentUser.getUserId()) {
            throw new SecurityException("Access denied: You do not teach this section.");
        }

        return db.studentsInSection(sectionId);
    }
}