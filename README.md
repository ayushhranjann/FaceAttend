# FaceAttend

A Java desktop app for classroom attendance built around a simulated face-verification workflow.
Students are enrolled once. In each session, the simulated face scan recognises students
automatically and gives each a confidence score. High scores are auto-marked PRESENT, low
scores are flagged for manual teacher review, and students the scan does not recognise are
marked manually by the teacher. 3rd-semester Java project (Swing + JDBC + MySQL + Jetty servlets), Galgotias University.

## Features

- Login against a `users` table, with Logout
- Passwords stored as salted BCrypt hashes, never as plain text
- Role-based access: each role sees only the tabs it needs (see the table below)
- Enroll students (duplicate roll numbers are rejected)
- Student directory
- **Scan Faces (Simulated):** mock-recognises students automatically. A confidence of 85 or above is auto-marked PRESENT, below that is flagged for teacher review, and students it does not recognise stay in the list
- **Mark Manually:** tick the students who are present. Ticked become PRESENT, unticked become ABSENT
- **Review Flagged:** the teacher confirms a flagged entry as Present or marks it Absent
- Today's Records view, showing status, method (face scan or manual), confidence, time and sync state
- Background sync of attendance records on a separate thread, so the UI never freezes
- Embedded Jetty servlet API with session login and server-side role authorization (401 / 403)
- Automated JUnit 5 tests for password hashing and role checks

## Setup

Requirements: JDK 17+, Maven, VS Code with the Java extension pack (or any Java IDE), and either Docker or MySQL 8.

### 1. Start MySQL

Docker (what we used):

```bash
docker run --name faceattend-mysql -e MYSQL_ROOT_PASSWORD=YOUR_PASSWORD_HERE -p 3307:3306 -d mysql:8.4
```

Native MySQL works too. It usually listens on port 3306 instead of 3307.

### 2. Create the tables and default users

Docker:

```bash
docker exec -i faceattend-mysql mysql -u root -pYOUR_PASSWORD_HERE < sql/schema.sql
```

Native MySQL:

```bash
mysql -u root -p < sql/schema.sql
```

In Windows PowerShell, `<` is not supported, so use:

```powershell
Get-Content sql/schema.sql | mysql -u root -p
```

`schema.sql` creates the `faceattend` database, its three tables and the three default users.
It is safe to run again, because existing tables and users are left alone.

### 3. Configure the connection

Copy `src/main/resources/db.properties.example` to `src/main/resources/db.properties`
and set your password and port.

### 4. Run

Open the project in VS Code and run `src/main/java/com/faceattend/Main.java`.

If the login screen reports a database error, check that MySQL is running and that
`db.properties` has the right port and password.

Running `Main` also starts the embedded Jetty API on `http://localhost:8080`
(see "Servlet API" below).

### 5. Run the tests

```bash
mvn test
```

## Logins

| Username  | Password     | Role      |
|-----------|--------------|-----------|
| admin     | admin123     | ADMIN     |
| teacher   | teacher123   | TEACHER   |
| inspector | inspector123 | INSPECTOR |

## Roles and access

| Role      | Tabs available                                                                 |
|-----------|--------------------------------------------------------------------------------|
| ADMIN     | Enroll Student, Student Directory, Take Attendance, Review Flagged, Today's Records |
| TEACHER   | Student Directory, Take Attendance, Review Flagged, Today's Records            |
| INSPECTOR | Student Directory, Today's Records (read-only)                                 |

## Servlet API

| Method | Endpoint | Allowed roles | Purpose |
|---|---|---|---|
| POST | `/api/login` | public | Log in and start a session |
| POST | `/api/logout` | logged in | End the session |
| GET | `/api/me` | any role | Current user and role |
| GET | `/api/students` | any role | List students |
| POST | `/api/students` | ADMIN, TEACHER | Enroll a student |
| GET | `/api/attendance?date=YYYY-MM-DD` | any role | Attendance records (default: today) |
| POST | `/api/attendance/scan` | TEACHER | Simulated face scan for students pending today |
| POST | `/api/attendance/manual` | TEACHER | Manual marking, body `{"presentIds":[1,2]}` |

Every protected servlet calls `RoleGuard.require(...)` first. No session returns 401, and a
role that is not allowed returns 403.

Try it:

```bash
curl -c t.txt -X POST localhost:8080/api/login -d '{"username":"teacher","password":"teacher123"}'
curl -b t.txt localhost:8080/api/students
curl -c i.txt -X POST localhost:8080/api/login -d '{"username":"inspector","password":"inspector123"}'
curl -b i.txt -X POST localhost:8080/api/attendance/scan   # 403, inspector is read-only
curl -X POST localhost:8080/api/attendance/scan            # 401, not logged in
```

## Project structure

```
src/main/java/com/faceattend/
  model/    Person (abstract), Student, User, AttendanceRecord, Role, AttendanceStatus
  dao/      DAO interfaces and JDBC implementations
  db/       DBConnection
  service/  AttendanceService, EnrollmentService, SyncService
  api/      ApiServer (Jetty), LoginServlet, LogoutServlet, StudentServlet,
            AttendanceServlet, RoleGuard, Json
  ui/       LoginFrame, DashboardFrame and the Swing panels
  util/     PasswordUtil (BCrypt), custom exceptions
src/test/java/com/faceattend/
  api/      RoleGuardTest
  util/     PasswordUtilTest
sql/        schema.sql
```

## Java concepts demonstrated

- **OOP:** abstract `Person` extended by `Student` and `User`, DAO interfaces, custom checked exceptions
- **Collections and generics:** `List`, `Set` and `Map` in `AttendanceService`
- **Multithreading and synchronization:** `SyncService` (background thread, synchronized start guard)
- **JDBC:** CRUD with `PreparedStatement` in the DAO classes
- **Transactions:** `AttendanceDAOImpl.markBatch` commits a whole session or rolls it back
- **Role-based access control:** `DashboardFrame` builds its tabs from the logged-in user's `Role`; every attendance record stores `marked_by` for traceability
- **Servlets and server-side authorization:** embedded Jetty, session login, and `RoleGuard` enforcing roles on every protected endpoint
- **Password security:** `PasswordUtil` stores salted BCrypt hashes and verifies with `BCrypt.checkpw`
- **Unit testing (JUnit 5):** `RoleGuardTest` (authorization logic) and `PasswordUtilTest` (hashing and verification)

## Screenshots

### Login
![Login](docs/screenshots/01-login.png)

### Enroll a student
![Enroll](docs/screenshots/02-enroll.png)

### Student directory
![Directory](docs/screenshots/03-directory.png)

### Take attendance
![Take attendance](docs/screenshots/04-take-attendance.png)

### Simulated face scan result
![Scan result](docs/screenshots/05-scan-result.png)

### Teacher review of flagged entries
![Review](docs/screenshots/06-review.png)

### Background sync
![Sync](docs/screenshots/07-sync.png)

### Data stored in MySQL (after the teacher's review)
![Database](docs/screenshots/08-database.png)

## Known limitations

- Face matching is simulated. There is no camera or ML model, and the confidence score is generated by `AttendanceService.simulateConfidence()`.
- Role checks on the servlet API are enforced on the server (`RoleGuard`), but the Swing app still calls the DAO layer directly, so its tab restrictions are UI-level only. Neither is enforced at the database level.
- The Swing screens do not yet call the servlet API. Moving them onto it is planned future work.

## Team

Ayush Ranjan, Deepankar Pandey, Anish Kumar
