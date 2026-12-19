# CS310 - Course Management System - Team 22

A Java course registration system developed by Team 22
at Yarmouk University.

## Technologies

- Java 21
- Java Swing
- SQLite
- SQLite JDBC
- Maven
- IntelliJ IDEA
- Git & GitHub

## Project Structure

- `database/` - Database and SQL files.
- `src/main/java/edu/yu/team22/` - Java classes.
- `pom.xml` - Maven configuration and dependencies.

## Project Setup

1. Clone this repository using IntelliJ IDEA.
2. Select JDK 21 as the Project SDK.
3. Load the Maven project and its dependencies.
4. Make sure CourseManagement.db exists in the database folder.
5. Use the project root as the working directory.
6. Create all Java classes inside the edu.yu.team22 package.

## Database Connection

The project uses the shared DatabaseManager class.

```java
DatabaseManager db = new DatabaseManager(
    "jdbc:sqlite:database/CourseManagement.db"
);
db.initialize();
```

## Database Files

- CourseManagement.db - Prepared SQLite database.
- schema.sql - Database table definitions.
- seed.sql - Sample data.
- tests.sql - SQL test queries.

The database is already populated with sample data.
Run schema.sql and seed.sql only when preparing a new empty
database. Run the tests in tests.sql individually.

## DatabaseManager Methods

- DatabaseManager(String jdbcUrl)
- initialize()
- close()
- beginWrite()
- commit()
- rollback()

## Database Testing Results

| Test | Result |
| --- | --- |
| Users | 9 |
| Departments | 3 |
| Courses | 6 |
| Sections | 10 |
| Schedules | 20 |
| Enrollments | 15 |
| Foreign Keys | Enabled |
| Commit | Passed |
| Rollback | Passed |

## Team Collaboration

- Pull the latest changes before starting your work.
- Test using your local database copy.
- Coordinate changes to DatabaseManager.java and Main.java.
- Commit and push completed changes to GitHub.
- Do not upload temporary database changes.

## Development Status

Database setup and JDBC connection are complete.
Application classes and GUI are under development.