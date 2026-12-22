package edu.yu.team22;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

public class Section {
    private final int sectionId;
    private final String sectionNumber;
    private final Course course;
    private final Instructor instructor;
    private final int capacity;
    private final List<Schedule> meetings;

    public Section(int sectionId, String sectionNumber, Course course, Instructor instructor, int capacity, List<Schedule> meetings) {
        if (sectionId <= 0) throw new IllegalArgumentException("Section ID must be positive.");
        if (sectionNumber == null || sectionNumber.isBlank()) throw new IllegalArgumentException("Section number is required.");
        if (course == null || instructor == null) throw new IllegalArgumentException("Course and instructor are required.");
        if (capacity <= 0) throw new IllegalArgumentException("Capacity must be positive.");
        if (meetings == null || meetings.isEmpty()) throw new IllegalArgumentException("A section must have at least one meeting.");
        if (meetings.stream().anyMatch(m -> m == null)) throw new IllegalArgumentException("Meetings cannot contain null values.");
        this.sectionId = sectionId; this.sectionNumber = sectionNumber.trim(); this.course = course;
        this.instructor = instructor; this.capacity = capacity;
        this.meetings = Collections.unmodifiableList(new ArrayList<>(meetings));
    }
    public int getSectionId() { return sectionId; }
    public String getSectionNumber() { return sectionNumber; }
    public Course getCourse() { return course; }
    public Instructor getInstructor() { return instructor; }
    public int getCapacity() { return capacity; }
    public List<Schedule> getMeetings() { return meetings; }
    public String getNumber() { return getSectionNumber(); }
    @Override public String toString() { return course.getCourseCode() + " - Section " + sectionNumber; }
}
