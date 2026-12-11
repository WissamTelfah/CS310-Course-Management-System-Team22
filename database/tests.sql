SELECT
    u.full_name AS Student,
    c.course_code AS Course_Code,
    c.course_name AS Course_Name,
    s.section_number AS Section,
    i.full_name AS Instructor,
    sc.day_of_week AS Day,
    sc.start_time AS Start_Time,
    sc.end_time AS End_Time,
    sc.class_room AS Classroom
FROM enrollments e
JOIN users u ON e.student_id = u.user_id
JOIN sections s ON e.section_id = s.section_id
JOIN courses c ON s.course_id = c.course_id
JOIN users i ON s.instructor_id = i.user_id
JOIN schedules sc ON s.section_id = sc.section_id
WHERE u.username = 'wissam'
ORDER BY
    CASE sc.day_of_week
        WHEN 'SUNDAY' THEN 1
        WHEN 'MONDAY' THEN 2
        WHEN 'TUESDAY' THEN 3
        WHEN 'WEDNESDAY' THEN 4
        WHEN 'THURSDAY' THEN 5
        WHEN 'FRIDAY' THEN 6
        WHEN 'SATURDAY' THEN 7
    END,
    sc.start_time;

-- Test 2: View sections assigned to Omar Ali
SELECT
    u.full_name AS instructor,
    c.course_code,
    s.section_number,
    s.section_id,
    s.capacity
FROM sections AS s
JOIN users AS u ON u.user_id = s.instructor_id
JOIN courses AS c ON c.course_id = s.course_id
WHERE u.username = 'omar'
  AND u.role = 'INSTRUCTOR'
ORDER BY s.section_id;	


-- Test 3: List students enrolled in Omar's CS310 section
SELECT
    student.user_id AS student_id,
    student.full_name AS student_name
FROM sections AS s
JOIN users AS instructor ON instructor.user_id = s.instructor_id
JOIN enrollments AS e ON e.section_id = s.section_id
JOIN users AS student ON student.user_id = e.student_id
WHERE instructor.username = 'omar'
  AND s.section_id = 1
ORDER BY student.full_name;	


-- Test 4: Calculate available seats for each section
SELECT
    s.section_id,
    c.course_code,
    s.section_number,
    s.capacity,
    COUNT(e.enrollment_id) AS enrolled_students,
    s.capacity - COUNT(e.enrollment_id) AS available_seats
FROM sections AS s
JOIN courses AS c ON c.course_id = s.course_id
LEFT JOIN enrollments AS e ON e.section_id = s.section_id
GROUP BY s.section_id, c.course_code, s.section_number, s.capacity
ORDER BY s.section_id;


-- Test 5: Reject a duplicate enrollment for Ahmad
INSERT INTO enrollments (student_id, section_id)
VALUES (6, 1);


-- Test 6: Reject enrollment for a nonexistent student
INSERT INTO enrollments (student_id, section_id)
VALUES (99999, 1);



-- Test 7: Withdraw Ahmad and check the available seats
SAVEPOINT withdrawal_test;

DELETE FROM enrollments
WHERE student_id = 6 AND section_id = 1;

SELECT
    s.capacity,
    COUNT(e.enrollment_id) AS enrolled_students,
    s.capacity - COUNT(e.enrollment_id) AS available_seats
FROM sections AS s
LEFT JOIN enrollments AS e ON e.section_id = s.section_id
WHERE s.section_id = 1
GROUP BY s.section_id, s.capacity;


ROLLBACK TO withdrawal_test;
RELEASE withdrawal_test;