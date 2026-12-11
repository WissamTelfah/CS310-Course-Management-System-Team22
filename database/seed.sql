PRAGMA foreign_keys = ON;

INSERT INTO users (full_name, username, password, role)
VALUES
('System Admin', 'admin', 'demo123', 'ADMIN'),
('Omar Ali', 'omar', 'demo123', 'INSTRUCTOR'),
('Khaled Ahmad', 'khaled', 'demo123', 'INSTRUCTOR'),
('Sara Mohammad', 'sara', 'demo123', 'INSTRUCTOR'),
('Wissam Telfah', 'wissam', 'demo123', 'STUDENT'),
('Ahmad', 'ahmad', 'demo123', 'STUDENT'),
('Jana', 'jana', 'demo123', 'STUDENT'),
('Yara', 'yara', 'demo123', 'STUDENT'),
('Mohammad', 'mohammad', 'demo123', 'STUDENT');

INSERT INTO departments (department_name)
VALUES
('Computer Science'),
('Cyber Security'),
('Computer Information Systems');

INSERT INTO courses (course_code, course_name, department_id)
VALUES
('CS310', 'Advanced Programming', 1),
('CS211', 'Data Structures', 1),
('CYS333', 'Ethical Hacking', 2),
('CYS321', 'Network Security', 2),
('CIS221', 'Database Systems', 3),
('CIS315', 'Web Development', 3);

سINSERT INTO sections
(section_number, course_id, instructor_id, capacity)
VALUES
('1', 1, 2, 30),
('2', 1, 3, 25),
('1', 2, 2, 30),
('2', 2, 4, 20),
('1', 3, 3, 25),
('2', 3, 4, 30),
('1', 4, 3, 20),
('1', 5, 2, 35),
('2', 5, 4, 30),
('1', 6, 4, 25);

INSERT INTO schedules
(section_id, day_of_week, start_time, end_time, class_room)
VALUES
(1, 'SUNDAY', '08:00', '09:30', 'IT101'),
(1, 'TUESDAY', '08:00', '09:30', 'IT101'),

(2, 'SUNDAY', '09:30', '11:00', 'IT102'),
(2, 'TUESDAY', '09:30', '11:00', 'IT102'),

(3, 'MONDAY', '08:00', '09:30', 'IT103'),
(3, 'WEDNESDAY', '08:00', '09:30', 'IT103'),

(4, 'MONDAY', '09:30', '11:00', 'IT104'),
(4, 'WEDNESDAY', '09:30', '11:00', 'IT104'),

(5, 'SUNDAY', '11:00', '12:30', 'IT201'),
(5, 'TUESDAY', '11:00', '12:30', 'IT201'),

(6, 'MONDAY', '11:00', '12:30', 'IT202'),
(6, 'WEDNESDAY', '11:00', '12:30', 'IT202'),

(7, 'SUNDAY', '12:30', '14:00', 'IT203'),
(7, 'TUESDAY', '12:30', '14:00', 'IT203'),

(8, 'MONDAY', '12:30', '14:00', 'IT204'),
(8, 'WEDNESDAY', '12:30', '14:00', 'IT204'),

(9, 'SUNDAY', '14:00', '15:30', 'IT301'),
(9, 'TUESDAY', '14:00', '15:30', 'IT301'),

(10, 'MONDAY', '14:00', '15:30', 'IT302'),
(10, 'WEDNESDAY', '14:00', '15:30', 'IT302');

INSERT INTO enrollments (student_id, section_id)
VALUES
(5, 2),
(5, 5),
(5, 8),

(6, 1),
(6, 3),
(6, 7),

(7, 2),
(7, 4),
(7, 9),

(8, 1),
(8, 6),
(8, 10),

(9, 3),
(9, 5),
(9, 8);





