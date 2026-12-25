--TABLE CREATION
-- 1. users
CREATE TABLE users (
    user_id        SERIAL PRIMARY KEY,
    username       VARCHAR(63)  NOT NULL UNIQUE,
    email          VARCHAR(255) NOT NULL UNIQUE,
    password  VARCHAR(255) NOT NULL,
    created_at     TIMESTAMP DEFAULT CURRENT_TIMESTAMP
);

-- 2. lecturer
CREATE TABLE lecturer (
    user_id       INT PRIMARY KEY REFERENCES users(user_id) ON DELETE RESTRICT,
    biography     TEXT,
    qualification TEXT NOT NULL
);

-- 3. lecturer_application
CREATE TABLE lecturer_application (
    application_id   SERIAL PRIMARY KEY,
    user_id          INT         NOT NULL REFERENCES users(user_id) ON DELETE RESTRICT,
    biography        TEXT,
    qualification    TEXT        NOT NULL,
    application_date DATE        NOT NULL DEFAULT CURRENT_DATE,
    status           VARCHAR(20) NOT NULL DEFAULT 'Pending'
                     CHECK (status IN ('Pending', 'Approved', 'Rejected'))
);

CREATE UNIQUE INDEX uq_application_one_pending
    ON lecturer_application (user_id) WHERE status = 'Pending';

-- 4. course
CREATE TABLE course (
    course_id     SERIAL PRIMARY KEY,
    title         VARCHAR(255)  NOT NULL,
    description   TEXT,
    price         NUMERIC(12,2) NOT NULL DEFAULT 0 CHECK (price >= 0),
    last_modified TIMESTAMP     NOT NULL DEFAULT CURRENT_TIMESTAMP,
    status        VARCHAR(20)   NOT NULL DEFAULT 'Draft'
                  CHECK (status IN ('Draft', 'Pending', 'Published', 'Rejected', 'Suspended'))
);

-- 5. course_lecturer
CREATE TABLE course_lecturer (
    course_id             INT     NOT NULL REFERENCES course(course_id) ON DELETE CASCADE,
    lecturer_id           INT     NOT NULL REFERENCES lecturer(user_id) ON DELETE RESTRICT,
    assigned_date         DATE    NOT NULL DEFAULT CURRENT_DATE,
    is_primary_instructor BOOLEAN NOT NULL DEFAULT FALSE,
    PRIMARY KEY (course_id, lecturer_id)
);

CREATE UNIQUE INDEX uq_course_one_primary
    ON course_lecturer (course_id) WHERE is_primary_instructor;

-- 6. category
CREATE TABLE category (
    category_id   SERIAL PRIMARY KEY,
    category_name VARCHAR(100) NOT NULL UNIQUE
);

-- 7. course_category
CREATE TABLE course_category (
    course_id   INT NOT NULL REFERENCES course(course_id)     ON DELETE CASCADE,
    category_id INT NOT NULL REFERENCES category(category_id) ON DELETE RESTRICT,
    PRIMARY KEY (course_id, category_id)
);

-- 8. section
CREATE TABLE section (
    section_id   SERIAL PRIMARY KEY,
    course_id    INT          NOT NULL REFERENCES course(course_id) ON DELETE CASCADE,
    title        VARCHAR(255) NOT NULL,
    order_number INT          NOT NULL CHECK (order_number > 0),
    UNIQUE (course_id, order_number) DEFERRABLE INITIALLY IMMEDIATE
);

-- 9. lecture
CREATE TABLE lecture (
    lecture_id   SERIAL PRIMARY KEY,
    section_id   INT          NOT NULL REFERENCES section(section_id) ON DELETE CASCADE,
    title        VARCHAR(255) NOT NULL,
    video_url    TEXT         NOT NULL,
    duration     INT          NOT NULL CHECK (duration > 0),
    order_number INT          NOT NULL CHECK (order_number > 0),
    is_preview   BOOLEAN      NOT NULL DEFAULT FALSE,
    UNIQUE (section_id, order_number) DEFERRABLE INITIALLY IMMEDIATE
);

-- 10. enrollment
CREATE TABLE enrollment (
    enrollment_id   SERIAL PRIMARY KEY,
    user_id         INT       NOT NULL REFERENCES users(user_id)    ON DELETE RESTRICT,
    course_id       INT       NOT NULL REFERENCES course(course_id) ON DELETE CASCADE,
    enrollment_date TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    UNIQUE (user_id, course_id)
);

-- 11. lecture_progress
CREATE TABLE lecture_progress (
    enrollment_id INT NOT NULL REFERENCES enrollment(enrollment_id) ON DELETE CASCADE,
    lecture_id INT NOT NULL REFERENCES lecture(lecture_id) ON DELETE CASCADE,
    is_completed BOOLEAN NOT NULL DEFAULT FALSE,
    PRIMARY KEY (enrollment_id, lecture_id)
);

-- 12. review
CREATE TABLE review (
    review_id     SERIAL PRIMARY KEY,
    user_id       INT       NOT NULL REFERENCES users(user_id)    ON DELETE RESTRICT,
    course_id     INT       NOT NULL REFERENCES course(course_id) ON DELETE CASCADE,
    rating        SMALLINT  NOT NULL CHECK (rating BETWEEN 1 AND 5),
    comment       TEXT,
    last_modified TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    UNIQUE (user_id, course_id),
    FOREIGN KEY (user_id, course_id)
        REFERENCES enrollment(user_id, course_id) ON DELETE CASCADE
);

-- 13. payment
CREATE TABLE payment (
    payment_id   SERIAL PRIMARY KEY,
    user_id      INT           NOT NULL REFERENCES users(user_id) ON DELETE RESTRICT,
    course_id    INT           REFERENCES course(course_id)       ON DELETE SET NULL,
    amount       NUMERIC(12,2) NOT NULL CHECK (amount >= 0),
    payment_date TIMESTAMP     NOT NULL DEFAULT CURRENT_TIMESTAMP,
    UNIQUE (user_id, course_id)
);

--DATA GENERATION
SET client_encoding = 'UTF8';

-- 1. users
INSERT INTO users (username, email, password)
SELECT u, u || '@example.com', '1234'
FROM (
    SELECT
        g,
        lower(f[1 + (g - 1) % 25] || '_' ||
              l[1 + ((g - 1) / 25) % 20]) || g AS u
    FROM generate_series(1, 1200) g,
         (
             SELECT
                 ARRAY['an','binh','chi','dung','duc','giang','ha','hai','hieu','hoa','hung','huy','khanh','lan','linh','long','mai','minh','nam','ngoc','phuong','quan','son','thao','trang'] f,
                 ARRAY['nguyen','tran','le','pham','hoang','huynh','phan','vu','vo','dang','bui','do','ho','ngo','duong','ly','dinh','trinh','mai','cao'] l
         ) a
) t
ORDER BY g;

-- 2. lecturer
INSERT INTO lecturer (user_id, biography, qualification)
SELECT g,
       (3 + g % 15) || ' years of experience in teaching and industry projects',
       (ARRAY['BSc Computer Science','MSc Computer Science','PhD Information Systems','MSc Data Science','MBA','BA Graphic Design','MSc Software Engineering','Certified Professional Trainer'])[1 + g % 8]
FROM generate_series(1, 100) g;

-- 3. lecturer_application
INSERT INTO lecturer_application (user_id, biography, qualification, application_date, status)
SELECT g, 'First application', 'Undergraduate student', DATE '2023-01-10' + g, 'Rejected'
FROM generate_series(1, 20) g;

INSERT INTO lecturer_application (user_id, biography, qualification, application_date, status)
SELECT user_id, biography, qualification, DATE '2023-06-01' + user_id, 'Approved'
FROM lecturer;

INSERT INTO lecturer_application (user_id, biography, qualification, application_date, status)
SELECT g, 'I would like to share my knowledge online', 'BSc', DATE '2025-03-01' + (g - 100) * 3, 'Rejected'
FROM generate_series(101, 130) g;

INSERT INTO lecturer_application (user_id, biography, qualification, application_date, status)
SELECT g, 'I have been tutoring for several years', 'MSc', DATE '2026-10-01' + (g - 130), 'Pending'
FROM generate_series(131, 160) g;

-- 4. course
INSERT INTO course (title, description, price, last_modified, status)
SELECT p[1 + ((g - 1) / 30) % 10] || t[1 + (g - 1) % 30] || ' - Vol. ' || (1 + (g - 1) / 300),
       'A practical course on ' || t[1 + (g - 1) % 30] || ' with examples and exercises.',
       CASE WHEN g % 11 = 0 THEN 0
            ELSE (ARRAY[199000,299000,399000,499000,699000,899000,1199000,1499000])[1 + abs(hashtext('price' || g) % 8)] END,
       TIMESTAMP '2024-06-01' + abs(hashtext('mod' || g) % 900) * INTERVAL '1 day',
       CASE WHEN g % 20 < 14 THEN 'Published'
            WHEN g % 20 = 14 THEN 'Suspended'
            WHEN g % 20 IN (15, 16) THEN 'Draft'
            WHEN g % 20 IN (17, 18) THEN 'Pending'
            ELSE 'Rejected' END
FROM generate_series(1, 1000) g,
     (SELECT ARRAY['Introduction to ','Complete ','Practical ','Mastering ','Advanced ','Modern ','Hands-on ','Essential ','Professional ','The Ultimate Guide to '] p,
             ARRAY['Python','Java','JavaScript','React','Node.js','PostgreSQL','MySQL','MongoDB','Machine Learning','Deep Learning','Data Analysis','Power BI','Docker','AWS','Kubernetes','Linux','Network Security','Ethical Hacking','Figma','Photoshop','Illustrator','Digital Marketing','SEO','Excel','Project Management','Financial Accounting','Public Speaking','English Communication','Photography','Video Editing'] t) a
ORDER BY g;

-- 5. course_lecturer
INSERT INTO course_lecturer (course_id, lecturer_id, assigned_date, is_primary_instructor)
SELECT g, 1 + abs(hashtext('lec' || g) % 100), DATE '2024-01-01' + g % 150, TRUE
FROM generate_series(1, 1000) g;

INSERT INTO course_lecturer (course_id, lecturer_id, assigned_date)
SELECT course_id, 1 + (lecturer_id + course_id % 100) % 100, assigned_date + 14
FROM course_lecturer
WHERE is_primary_instructor AND course_id % 5 = 0;

-- 6. category
INSERT INTO category (category_name) VALUES
('Programming'), ('Web Development'), ('Database'), ('Data Science'), ('Cloud and DevOps'),
('Cyber Security'), ('Design'), ('Marketing'), ('Business'), ('Finance'),
('Communication'), ('Photography and Video'), ('Office Productivity'), ('Artificial Intelligence'), ('Career Development');

-- 7. course_category
INSERT INTO course_category (course_id, category_id)
SELECT g, (ARRAY[1,1,2,2,2,3,3,3,14,14,4,4,5,5,5,5,6,6,7,7,7,8,8,13,9,10,11,11,12,12])[1 + (g - 1) % 30]
FROM generate_series(1, 1000) g;

INSERT INTO course_category (course_id, category_id)
SELECT g, 15
FROM generate_series(1, 1000) g
WHERE g % 10 IN (0, 3, 6);

-- 8. section
INSERT INTO section (course_id, title, order_number)
SELECT c.course_id,
       (ARRAY['Getting Started','Core Concepts','Hands-on Practice','Advanced Topics','Real-world Project','Review and Next Steps'])[n],
       n
FROM (
    SELECT course_id, row_number() OVER (ORDER BY course_id) AS rn
    FROM course
    WHERE NOT (status = 'Draft' AND course_id % 20 = 16)
) c
CROSS JOIN LATERAL generate_series(1, CASE WHEN c.rn <= 600 THEN 3 ELSE 2 END) n
ORDER BY c.course_id, n;

-- 9. lecture
INSERT INTO lecture (section_id, title, video_url, duration, order_number, is_preview)
SELECT s.section_id,
       s.title || ' - Lesson ' || n,
       'https://videos.example.com/course/' || s.course_id || '/section/' || s.order_number || '/lesson/' || n,
       240 + abs(hashtext('dur' || s.section_id || '-' || n) % 1500),
       n,
       s.order_number = 1 AND n = 1
FROM section s
CROSS JOIN LATERAL generate_series(1, CASE WHEN s.section_id % 5 < 2 THEN 3 ELSE 2 END) n
ORDER BY s.section_id, n;

-- 10. enrollment
WITH eligible AS (
    SELECT course_id,
           row_number() OVER (ORDER BY course_id) - 1 AS rn,
           count(*) OVER () AS total
    FROM course
    WHERE status IN ('Published', 'Suspended')
)
INSERT INTO enrollment (user_id, course_id, enrollment_date)
SELECT u.user_id,
       e.course_id,
       TIMESTAMP '2025-01-01' + abs(hashtext('en' || u.user_id || '-' || j) % 980000) * INTERVAL '1 minute'
FROM users u
CROSS JOIN LATERAL generate_series(1, (ARRAY[0,1,1,1,2,2,2,2,3,3,4,4])[1 + u.user_id % 12]) j
JOIN eligible e ON e.rn = (abs(hashtext('user' || u.user_id)::bigint) + j * 101) % e.total
ORDER BY 3;

-- 11. lecture_progress
WITH x AS (
    SELECT e.enrollment_id,
           l.lecture_id,
           row_number() OVER (PARTITION BY e.enrollment_id ORDER BY s.order_number, l.order_number) AS rn,
           count(*) OVER (PARTITION BY e.enrollment_id) AS total,
           (ARRAY[0, 1, 0.1, 0.2, 0.4])[1 + abs(hashtext('prog' || e.enrollment_id) % 5)] AS ratio
    FROM enrollment e
    JOIN section s ON s.course_id = e.course_id
    JOIN lecture l ON l.section_id = s.section_id
)
INSERT INTO lecture_progress (enrollment_id, lecture_id, is_completed)
SELECT enrollment_id, lecture_id, ratio = 1 OR rn < ceil(total * ratio)
FROM x
WHERE rn <= ceil(total * ratio);

-- 12. review
INSERT INTO review (user_id, course_id, rating, comment, last_modified)
SELECT user_id, course_id, r,
       CASE WHEN enrollment_id % 7 = 0 THEN NULL
            ELSE (ARRAY['Very disappointing, the content is outdated.','Below expectations, needs more examples.','Decent course but a bit slow.','Good course with clear explanations.','Excellent course, highly recommended!'])[r] END,
       enrollment_date + (1 + enrollment_id % 25) * INTERVAL '1 day'
FROM (
    SELECT *, (ARRAY[1,2,3,3,4,4,4,5,5,5])[1 + abs(hashtext('rate' || enrollment_id) % 10)] AS r
    FROM enrollment e
    WHERE EXISTS (SELECT 1 FROM lecture_progress p WHERE p.enrollment_id = e.enrollment_id)
    ORDER BY abs(hashtext('rev' || enrollment_id)), enrollment_id
    LIMIT 800
) t
ORDER BY enrollment_id;

-- 13. payment
INSERT INTO payment (user_id, course_id, amount, payment_date)
SELECT e.user_id, e.course_id, c.price, e.enrollment_date - INTERVAL '3 minutes'
FROM enrollment e
JOIN course c ON c.course_id = e.course_id
WHERE c.price > 0
ORDER BY e.enrollment_date;


-- 20 cau 
-- 1
SELECT *
FROM lecturer_application;


-- 2
SELECT title, duration
FROM lecture
WHERE is_preview = true
ORDER BY duration DESC
LIMIT 10;


-- 3
SELECT c.title, cl.lecturer_id
FROM course c
JOIN course_lecturer cl ON c.course_id = cl.course_id
WHERE cl.is_primary_instructor = true;


-- 4
SELECT u.username, p.amount
FROM users u
JOIN payment p ON u.user_id = p.user_id;


-- 5
SELECT enrollment_id, COUNT(*) AS completed
FROM lecture_progress
WHERE is_completed = true
GROUP BY enrollment_id;


-- 6
SELECT is_preview, ROUND(AVG(duration), 2) AS average_duration
FROM lecture
GROUP BY is_preview;


-- 7
SELECT lecturer_id, COUNT(*) AS total_courses
FROM course_lecturer
WHERE is_primary_instructor = true
GROUP BY lecturer_id
HAVING COUNT(*) > 5;


-- 8
SELECT user_id, SUM(amount) AS total_spent
FROM payment
GROUP BY user_id;


-- 9
INSERT INTO lecturer_application (user_id, qualification)
VALUES (161, 'BSc Computer Science');

SELECT *
FROM lecturer_application
WHERE user_id = 161;


-- 10
UPDATE lecturer
SET biography = 'Experienced database lecturer'
WHERE user_id = 1;

SELECT *
FROM lecturer
WHERE user_id = 1;


-- 11
SELECT user_id, username
FROM users
WHERE user_id NOT IN (
    SELECT user_id
    FROM enrollment
);


-- 12
WITH applications AS (
    SELECT user_id, COUNT(*) AS total
    FROM lecturer_application
    GROUP BY user_id
)
SELECT *
FROM applications
WHERE total > 1;


-- 13
CREATE OR REPLACE VIEW five_star_reviews AS
SELECT review_id, course_id, rating, comment
FROM review
WHERE rating = 5;

SELECT *
FROM five_star_reviews;


-- 14
DROP INDEX IF EXISTS idx_lecture_duration;

EXPLAIN ANALYZE
SELECT *
FROM lecture
WHERE duration > 1700;

CREATE INDEX idx_lecture_duration
ON lecture(duration);

EXPLAIN ANALYZE
SELECT *
FROM lecture
WHERE duration > 1700;


-- 15
CREATE OR REPLACE FUNCTION count_lectures(p_id INT)
RETURNS BIGINT
LANGUAGE SQL
AS $$
    SELECT COUNT(*)
    FROM lecture
    WHERE section_id = p_id;
$$;

SELECT count_lectures(1);


-- 16
CREATE OR REPLACE PROCEDURE rename_lecture(p_id INT, p_title TEXT)
LANGUAGE SQL
AS $$
    UPDATE lecture
    SET title = p_title
    WHERE lecture_id = p_id;
$$;

SELECT *
FROM lecture
WHERE lecture_id = 100;

CALL rename_lecture(100, 'New lecture title');

SELECT *
FROM lecture
WHERE lecture_id = 100;


-- 17
CREATE OR REPLACE FUNCTION update_course_time()
RETURNS TRIGGER AS $$
BEGIN
    UPDATE course
    SET last_modified = NOW()
    WHERE course_id = NEW.course_id;

    RETURN NEW;
END;
$$ LANGUAGE plpgsql;

CREATE OR REPLACE TRIGGER trg_section_modified
AFTER UPDATE ON section
FOR EACH ROW
EXECUTE FUNCTION update_course_time();

SELECT s.section_id, s.title, c.last_modified
FROM section s
JOIN course c ON s.course_id = c.course_id
WHERE s.section_id = 1;

UPDATE section
SET title = 'New section title'
WHERE section_id = 1;

SELECT s.section_id, s.title, c.last_modified
FROM section s
JOIN course c ON s.course_id = c.course_id
WHERE s.section_id = 1;


-- 18
SELECT *
FROM course_category
WHERE course_id = 31;

BEGIN;

DELETE FROM course_category
WHERE course_id = 31 AND category_id = 1;

INSERT INTO course_category (course_id, category_id)
VALUES (31, 4);

SELECT *
FROM course_category
WHERE course_id = 31;

ROLLBACK;

SELECT *
FROM course_category
WHERE course_id = 31;

BEGIN;

DELETE FROM course_category
WHERE course_id = 31 AND category_id = 1;

INSERT INTO course_category (course_id, category_id)
VALUES (31, 4);

COMMIT;

SELECT *
FROM course_category
WHERE course_id = 31;


-- 19
CREATE ROLE progress_auditor;

GRANT SELECT ON lecture_progress TO progress_auditor;

SELECT grantee, table_name, privilege_type
FROM information_schema.role_table_grants
WHERE grantee = 'progress_auditor';

SET ROLE progress_auditor;

SELECT *
FROM lecture_progress;

DELETE FROM lecture_progress
WHERE false;

RESET ROLE;











