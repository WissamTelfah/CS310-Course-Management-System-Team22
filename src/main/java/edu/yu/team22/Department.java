package edu.yu.team22;

public class Department {
    private final int departmentId;
    private final String departmentName;

    public Department(int departmentId, String departmentName) {
        if (departmentId <= 0) throw new IllegalArgumentException("Department ID must be positive.");
        if (departmentName == null || departmentName.isBlank()) throw new IllegalArgumentException("Department name cannot be empty.");
        this.departmentId = departmentId;
        this.departmentName = departmentName.trim();
    }
    public int getDepartmentId() { return departmentId; }
    public String getDepartmentName() { return departmentName; }
    public String getName() { return getDepartmentName(); }
    @Override public String toString() { return departmentName; }
}
