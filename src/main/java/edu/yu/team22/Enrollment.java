
package edu.yu.team22;

public class Enrollment {

    private int enrollmentId;
    private Student student;
    private Section section;

    public Enrollment(int enrollmentId, Student student, Section section) {
        this.enrollmentId = enrollmentId;
        this.student = student;
        this.section = section;
    }

    public int getEnrollmentId() {
        return enrollmentId;
    }

    public Student getStudent() {
        return student;
    }

    public Section getSection() {
        return section;
    }
}

