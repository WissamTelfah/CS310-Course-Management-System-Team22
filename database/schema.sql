CREATE TABLE users (
    user_id INTEGER PRIMARY KEY AUTOINCREMENT,
    full_name TEXT NOT NULL,
    username TEXT NOT NULL UNIQUE,
    password TEXT NOT NULL,
    role TEXT NOT NULL
        CHECK (role IN ('ADMIN', 'STUDENT', 'INSTRUCTOR'))
);

CREATE TABLE departments (
    department_id INTEGER PRIMARY KEY AUTOINCREMENT ,
	department_name TEXT NOT NULL UNIQUE  );
	
CREATE TABLE courses (	
    course_id INTEGER PRIMARY KEY AUTOINCREMENT,
    course_code	TEXT NOT NULL UNIQUE,
    course_name TEXT NOT NULL,
    department_id INTEGER NOT NULL, FOREIGN KEY(department_id) REFERENCES departments(department_id));	
	
	
CREATE TABLE sections (
    section_id INTEGER PRIMARY KEY AUTOINCREMENT,
    section_number TEXT NOT NULL,
    course_id INTEGER NOT NULL ,
    instructor_id INTEGER NOT NULL , 
    capacity INTEGER NOT NULL CHECK(capacity >0	),
	FOREIGN KEY(course_id)REFERENCES courses(course_id),
	FOREIGN KEY(instructor_id) REFERENCES users(user_id),
	UNIQUE (course_id, section_number));
	
	
CREATE TABLE schedules (
    schedule_id INTEGER PRIMARY KEY AUTOINCREMENT ,
    section_id INTEGER NOT NULL ,
    day_of_week TEXT NOT NULL ,
    start_time  Text NOT NULL,
	end_time TEXT NOT NULL CHECK (end_time > start_time) ,
	class_room TEXT NOT NULL ,
	FOREIGN KEY(section_id) REFERENCES sections(section_id)
	ON DELETE CASCADE,
	UNIQUE (section_id, day_of_week, start_time));
	
CREATE TABLE enrollments(
    enrollment_id INTEGER PRIMARY KEY AUTOINCREMENT,
	student_id INTEGER NOT NULL ,
	section_id INTEGER NOT NULL ,
	FOREIGN KEY (student_id) REFERENCES users(user_id),
	FOREIGN key (section_id) REFERENCES sections(section_id),
	UNIQUE (student_id, section_id));

	
	
	
	
	
	
	
	