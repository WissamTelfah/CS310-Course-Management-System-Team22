package edu.yu.team22;

public class Course {
    private final int courseId;
    private final String courseCode;
    private final String courseName;
    private final Department department;

    public Course(int courseId, String courseCode, String courseName, Department department) {
        if (courseId <= 0) throw new IllegalArgumentException("Course ID must be positive.");
        if (courseCode == null || courseCode.isBlank()) throw new IllegalArgumentException("Course code cannot be empty.");
        if (courseName == null || courseName.isBlank()) throw new IllegalArgumentException("Course name cannot be empty.");
        if (department == null) throw new IllegalArgumentException("Course department is required.");
        this.courseId = courseId; this.courseCode = courseCode.trim();
        this.courseName = courseName.trim(); this.department = department;
    }
    public int getCourseId() { return courseId; }
    public String getCourseCode() { return courseCode; }
    public String getCourseName() { return courseName; }
    public Department getDepartment() { return department; }
    public String getCode() { return getCourseCode(); }
    public String getTitle() { return getCourseName(); }
    @Override public String toString() { return courseCode + " - " + courseName; }
}
