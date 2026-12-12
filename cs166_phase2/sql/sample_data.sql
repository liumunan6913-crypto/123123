-- CS 166 recruitment database
-- Run once after create_schema.sql in the empty project database.

BEGIN;

INSERT INTO users (name, email, bio) VALUES
    ('Maya Chen', 'maya@example.test', 'Recent graduate interested in data analysis.'),
    ('Jordan Lee', 'jordan@example.test', 'Recent graduate interested in web development.'),
    ('Sam Rivera', 'sam@example.test', 'Exploring software roles.');

INSERT INTO companies (name, industry) VALUES
    ('Citrus Analytics', 'Data analytics'),
    ('Inland Web Studio', 'Web development');

INSERT INTO skills (name) VALUES ('SQL'), ('Python'), ('JavaScript');

INSERT INTO posts (user_id, title, content)
SELECT u.user_id, sample.title, sample.content
FROM (
    VALUES
        ('maya@example.test', 'My first SQL project', 'I built a dashboard for campus events.'),
        ('maya@example.test', 'Python project update', 'I added a script to clean the input data.')
) AS sample(email, title, content)
JOIN users AS u ON u.email = sample.email;

INSERT INTO jobs (company_id, title, description, location)
SELECT c.company_id, sample.title, sample.description, sample.location
FROM (
    VALUES
        ('Citrus Analytics', 'Data Analyst Intern', 'Analyze and report on customer data.', 'Riverside'),
        ('Citrus Analytics', 'Junior Data Engineer', 'Maintain data pipelines.', 'Riverside'),
        ('Inland Web Studio', 'Frontend Intern', 'Build web interfaces.', 'Remote')
) AS sample(company_name, title, description, location)
JOIN companies AS c ON c.name = sample.company_name;

INSERT INTO applications (user_id, job_id, app_status)
SELECT u.user_id, j.job_id, sample.app_status
FROM (
    VALUES
        ('maya@example.test', 'Data Analyst Intern', 'under_review'),
        ('jordan@example.test', 'Data Analyst Intern', 'submitted'),
        ('maya@example.test', 'Junior Data Engineer', 'submitted')
) AS sample(email, job_title, app_status)
JOIN users AS u ON u.email = sample.email
JOIN jobs AS j ON j.title = sample.job_title;

INSERT INTO comments (user_id, post_id, content)
SELECT u.user_id, p.post_id, sample.content
FROM (
    VALUES
        ('jordan@example.test', 'My first SQL project', 'How did you collect the event data?'),
        ('sam@example.test', 'My first SQL project', 'The dashboard sounds useful!'),
        ('jordan@example.test', 'Python project update', 'Would you share the cleaning script?')
) AS sample(email, post_title, content)
JOIN users AS u ON u.email = sample.email
JOIN posts AS p ON p.title = sample.post_title;

INSERT INTO user_skills (user_id, skill_id)
SELECT u.user_id, s.skill_id
FROM (
    VALUES
        ('maya@example.test', 'SQL'),
        ('maya@example.test', 'Python'),
        ('jordan@example.test', 'SQL'),
        ('jordan@example.test', 'JavaScript')
) AS sample(email, skill_name)
JOIN users AS u ON u.email = sample.email
JOIN skills AS s ON s.name = sample.skill_name;

INSERT INTO job_skills (job_id, skill_id)
SELECT j.job_id, s.skill_id
FROM (
    VALUES
        ('Data Analyst Intern', 'SQL'),
        ('Data Analyst Intern', 'Python'),
        ('Junior Data Engineer', 'SQL'),
        ('Frontend Intern', 'JavaScript')
) AS sample(job_title, skill_name)
JOIN jobs AS j ON j.title = sample.job_title
JOIN skills AS s ON s.name = sample.skill_name;

COMMIT;

-- Check job-company, application-job, and application-user.
-- Frontend Intern has no applications, so its applicant and status are NULL.
SELECT c.name AS company, j.title AS job, u.name AS applicant, a.app_status
FROM jobs AS j
JOIN companies AS c ON c.company_id = j.company_id
LEFT JOIN applications AS a ON a.job_id = j.job_id
LEFT JOIN users AS u ON u.user_id = a.user_id
ORDER BY j.title, u.name;

-- Check post-user, comment-post, and comment-user.
SELECT p.title AS post, author.name AS post_author,
       commenter.name AS comment_author, c.content AS comment
FROM comments AS c
JOIN posts AS p ON p.post_id = c.post_id
JOIN users AS author ON author.user_id = p.user_id
JOIN users AS commenter ON commenter.user_id = c.user_id
ORDER BY p.title, commenter.name;

-- Check user-skill in both directions.
SELECT u.name AS user_name, s.name AS skill
FROM user_skills AS us
JOIN users AS u ON u.user_id = us.user_id
JOIN skills AS s ON s.skill_id = us.skill_id
ORDER BY u.name, s.name;

-- Check job-skill in both directions.
SELECT j.title AS job, s.name AS required_skill
FROM job_skills AS js
JOIN jobs AS j ON j.job_id = js.job_id
JOIN skills AS s ON s.skill_id = js.skill_id
ORDER BY j.title, s.name;
