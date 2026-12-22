# CS310 - Course Management System - Team 22

A Java-based Course Management System developed by Team 22
at Yarmouk University for the Advanced Programming (CS310) course.

## Project Overview

The system provides a desktop application for managing university
courses, departments, sections, schedules, users, and student enrollments.

It supports three user roles: Administrator, Student, and Instructor.

## Technologies

- Java 21
- Java Swing
- SQLite
- SQLite JDBC
- Maven
- IntelliJ IDEA
- Git & GitHub

## System Features

### Administrator

- Manage user accounts.
- Create, rename, and delete departments.
- Create, edit, and delete courses.
- Create and manage course sections.
- Assign instructors to sections.
- Set section capacity.
- Manage lecture schedules and classrooms.
- Prevent deletion of sections with enrolled students.

### Student

- Create a student account.
- Sign in and sign out.
- Browse available courses and sections.
- View available seats.
- Register for course sections.
- Withdraw from registered sections.
- View the academic timetable.
- Prevent duplicate course registration.
- Prevent registration in full sections.

### Instructor

- Sign in and sign out.
- View assigned course sections.
- View section schedules.
- View enrolled students in each assigned section.

## Project Structure

```text
CS310-Course-Management-System-Team22/
├── database/
│   ├── CourseManagement.db
│   ├── schema.sql
│   ├── seed.sql
│   └── tests.sql
├── src/main/java/edu/yu/team22/
│   ├── Admin.java
│   ├── AuthService.java
│   ├── Course.java
│   ├── DatabaseManager.java
│   ├── Department.java
│   ├── Enrollment.java
│   ├── EnrollmentService.java
│   ├── Instructor.java
│   ├── Main.java
│   ├── Schedule.java
│   ├── Section.java
│   ├── Student.java
│   └── User.java
├── pom.xml
├── .gitignore
└── README.md
```

## Class Responsibilities

| Class | Responsibility |
| --- | --- |
| User | Abstract base class for system users |
| Student | Represents a student account |
| Instructor | Represents an instructor account |
| Admin | Represents an administrator account |
| AuthService | Authentication and role authorization |
| Department | Represents an academic department |
| Course | Represents a university course |
| Section | Represents a course section |
| Schedule | Represents a lecture meeting |
| Enrollment | Represents a student enrollment |
| EnrollmentService | Registration and withdrawal operations |
| DatabaseManager | Database access and transaction management |
| Main | Application entry point and graphical interfaces |

## Object-Oriented Programming Concepts

The project applies the following OOP concepts:

- Encapsulation
- Abstraction
- Inheritance
- Polymorphism
- Association
- Composition

## Database

The system uses SQLite to store application data.

The database contains six main tables:

- users
- departments
- courses
- sections
- schedules
- enrollments

Database operations use JDBC, prepared statements,
foreign key constraints, and transactions.

## Database Files

- CourseManagement.db: Prepared SQLite database.
- schema.sql: Database table definitions.
- seed.sql: Sample data.
- tests.sql: SQL test queries.

The database is already populated with sample data.

Run schema.sql and seed.sql only when preparing a new empty
database. Execute test queries individually on a local test copy.

## Project Setup

1. Clone this repository using IntelliJ IDEA.
2. Select JDK 21 as the Project SDK.
3. Load the Maven project and its dependencies.
4. Make sure CourseManagement.db exists in the database folder.
5. Use the project root as the working directory.
6. Open Main.java.
7. Run the main() method.

## Testing Results

| Test Case | Result |
| --- | --- |
| Database connection | Passed |
| Foreign key enforcement | Passed |
| Commit and rollback | Passed |
| Student login | Passed |
| Administrator login | Passed |
| Instructor login | Passed |
| Display available sections | Passed |
| Course registration | Passed |
| Duplicate registration rejection | Passed |
| Display student timetable | Passed |
| Course withdrawal | Passed |
| Available seat update | Passed |
| Department creation | Passed |
| Course creation | Passed |
| Section creation | Passed |
| Section modification | Passed |
| Multiple meetings per section | Passed |
| Display instructor sections | Passed |
| Display enrolled students | Passed |
| Reject deletion of an occupied section | Passed |
| Administrator-student-instructor integration | Passed |

These results reflect the executed development and manual
integration tests. Additional edge cases require further testing.

## Team Collaboration

- Pull the latest changes before starting work.
- Test using a local database copy.
- Coordinate changes to DatabaseManager.java and Main.java.
- Commit and push completed source code changes.
- Do not upload temporary database changes.

## Security and Limitations

This application is an educational prototype.

The database contains demonstration accounts and sample data.
Passwords are currently stored as plain text in the demo database.
Do not use real passwords or sensitive personal information.

## Development Status

Core application features have been implemented and integrated.

The graphical interfaces for administrators, students, and
instructors are operational.

Core database operations and manual integration tests have
been completed successfully. Further testing and documentation
are part of final project preparation.

## Developed By

Team 22 - Yarmouk University

CS310 - Advanced Programming

Academic Year 2026/2027