package edu.yu.team22;

import java.sql.SQLException;
import java.util.List;
import java.util.Optional;

public class EnrollmentService {

    private final DatabaseManager db;
    private final AuthService auth;

    public EnrollmentService(DatabaseManager db, AuthService auth) {
        this.db = db;
        this.auth = auth;
    }

    // List all available course sections
    public List<Section> listOfferings() throws SQLException {
        auth.requireRole("STUDENT");
        return db.listSections();
    }

    // Calculate available seats in a section
    public int availableSeats(int sectionId) throws SQLException {
        auth.requireRole("STUDENT");
        return db.availableSeats(sectionId);
    }

    // Register the signed-in student in a section
    public Enrollment register(int sectionId) throws SQLException {
        User currentUser = auth.requireRole("STUDENT");
        int studentId = currentUser.getUserId();

        db.beginWrite();
        try {
            Optional<Section> sectionOpt = db.findSection(sectionId);
            if (sectionOpt.isEmpty()) {
                throw new IllegalArgumentException("Section not found: " + sectionId);
            }

            Section section = sectionOpt.get();
            int courseId = section.getCourse().getCourseId();

            // Rule FR-12: Reject if already enrolled in any section of the same course
            if (db.hasCourseEnrollment(studentId, courseId)) {
                throw new IllegalStateException("Already enrolled in another section of this course.");
            }

            // Rule FR-11: Reject if section is full
            if (db.availableSeats(sectionId) <= 0) {
                throw new IllegalStateException("Section is full.");
            }

            Enrollment enrollment = db.insertEnrollment(studentId, sectionId);
            db.commit();
            return enrollment;

        } catch (SQLException | RuntimeException e) {
            db.rollback();
            throw e;
        }
    }

    // Withdraw the signed-in student from a section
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
        } catch (SQLException | RuntimeException e) {
            db.rollback();
            throw e;
        }
    }

    // Read signed-in student's registered sections for timetable
    public List<Section> myTimetable() throws SQLException {
        User currentUser = auth.requireRole("STUDENT");
        return db.sectionsForStudent(currentUser.getUserId());
    }

    // Read sections assigned to signed-in instructor
    public List<Section> mySections() throws SQLException {
        User currentUser = auth.requireRole("INSTRUCTOR");
        return db.sectionsForInstructor(currentUser.getUserId());
    }

    // Read active student list after verifying instructor ownership (FR-10)
    public List<Student> roster(int sectionId) throws SQLException {
        User currentUser = auth.requireRole("INSTRUCTOR");

        Optional<Section> sectionOpt = db.findSection(sectionId);
        if (sectionOpt.isEmpty()) {
            throw new IllegalArgumentException("Section not found: " + sectionId);
        }

        if (sectionOpt.get().getInstructor().getUserId() != currentUser.getUserId()) {
            throw new SecurityException("Access denied: You do not teach this section.");
        }

        return db.studentsInSection(sectionId);
    }
}