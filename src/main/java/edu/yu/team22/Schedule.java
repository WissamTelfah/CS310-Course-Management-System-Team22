package edu.yu.team22;

import java.time.DayOfWeek;
import java.time.LocalTime;

public class Schedule {
    private final DayOfWeek day;
    private final LocalTime startTime;
    private final LocalTime endTime;
    private final String classroom;

    public Schedule(DayOfWeek day, LocalTime startTime, LocalTime endTime, String classroom) {
        if (day == null || startTime == null || endTime == null) throw new IllegalArgumentException("Day and times are required.");
        if (!endTime.isAfter(startTime)) throw new IllegalArgumentException("End time must be after start time.");
        if (classroom == null || classroom.isBlank()) throw new IllegalArgumentException("Classroom cannot be empty.");
        this.day = day; this.startTime = startTime; this.endTime = endTime; this.classroom = classroom.trim();
    }
    public DayOfWeek getDay() { return day; }
    public LocalTime getStartTime() { return startTime; }
    public LocalTime getEndTime() { return endTime; }
    public String getClassroom() { return classroom; }
    @Override public String toString() { return day + " " + startTime + "-" + endTime + " (" + classroom + ")"; }
}
