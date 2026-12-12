# Phase 2 database setup

On xe-10, start PostgreSQL on port 31810 before running these commands.
From the project directory, create a fresh database and load the two SQL files in order:

```bash
cd ~/cs166_phase2
createdb -h 127.0.0.1 -p 31810 -U mliu241 phase2_db
psql -h 127.0.0.1 -p 31810 -U mliu241 -d phase2_db -v ON_ERROR_STOP=1 -f sql/create_schema.sql
psql -h 127.0.0.1 -p 31810 -U mliu241 -d phase2_db -v ON_ERROR_STOP=1 -f sql/sample_data.sql
```

Run the JDBC check from the project directory:

```bash
javac src/DbCheck.java
java -cp "src:/usr/share/java/postgresql.jar" DbCheck
```

With the sample data, the expected output is:

```
Database: phase2_db
Users: 3
```

## Schema decisions

- Applications: The Phase 1 design allowed multiple users and jobs per application. In the implemented schema, each application records one user's application to one job. Its status therefore describes that specific submission. A user applying to another job gets a separate application record.
- Comments: The Phase 1 design allowed shared authorship. Each comment now has one author so the discussion can identify who posted each reply.
- Emails: Phase 1 allowed users to share an email address. The implemented schema requires unique emails so the sample-data script can look up exactly one user by email.
- Skills: Skill names are unique so users and jobs can refer to the same catalog entry. A skill can be added before any user lists it, which allows a job to require a skill that no current user has.
- Job locations: The Phase 1 relational schema allowed a missing location. The implementation requires one so each opening can be included in location-based searches. Remote openings use "Remote" as their location.
