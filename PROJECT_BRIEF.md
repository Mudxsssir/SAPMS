# Student Academic Performance Management System (SAPMS)

## Project brief for Codex

**Goal:** Build a college-level Java desktop application that helps teachers manage students, subjects, marks, results, academic performance, and reports. This is a learning project: keep the code understandable and explain the Java concepts used so the student can present and defend the work.

## Preferred technology

- Java 17
- Maven
- Java Swing desktop UI
- SQLite database with JDBC
- JUnit for automated tests
- CSV export for reports

Use commonly available, maintained libraries where needed. Keep setup simple and document exact commands to build, run, and test the application.

## Users and first-release scope

### Teacher / administrator

The main user. Can manage student and subject records, enter and update marks, view results and analytics, and export reports.

### Student

Read-only student login is an optional later extension. Prioritize a complete teacher workflow first. If authentication is implemented in the first release, clearly label any demonstration credentials and do not present hard-coded demo login as production security.

## Functional requirements

### 1. Student management

- Add, edit, view, search, and delete student records.
- Search by unique USN; reject duplicate USNs with a clear message.
- Filter students by department and semester.
- Student fields: USN, name, department, semester, and section.
- Departments for this app: CSE, AIML, ECE, MECH.

### 2. Department and subject management

- Manage subjects with subject code, subject name, department, semester, maximum internal marks, maximum external marks, and pass requirements.
- Validate required fields and prevent duplicate subject codes where appropriate.
- Make assessment maxima and passing rules configurable. Do not assume a real college's grading or pass rules. Provide clearly identified fictional demo defaults only.

### 3. Marks management

- Select a department, semester, subject, and student/class as appropriate.
- Enter and update internal and external marks.
- Validate that values are numeric and within the configured maximum for each assessment.
- Prevent duplicate marks records for the same student and subject while allowing edits.
- Persist marks in SQLite.

### 4. Matrix-based marks calculation (required lab concept)

Use two 2D integer arrays, `internalMarks` and `externalMarks`, with rows representing students and columns representing subjects. Add corresponding elements with nested loops to produce `finalMarks`:

```java
int[][] finalMarks = new int[studentCount][subjectCount];
for (int i = 0; i < studentCount; i++) {
    for (int j = 0; j < subjectCount; j++) {
        finalMarks[i][j] = internalMarks[i][j] + externalMarks[i][j];
    }
}
```

Validate matrix dimensions and mark ranges before calculation. Keep this calculation in a service/calculation class, not in Swing event handlers. Include unit tests for correct addition, mismatched dimensions, and invalid marks. Explain the row/column mapping in the README and presentation notes.

### 5. Result calculation

- Per student, calculate total marks, average per subject, and percentage based on the total configured maximum.
- Determine PASS/FAIL from configurable rules. Support subject-level pass requirements when configured.
- Do not calculate results from missing marks as if they were zero; identify incomplete records and explain how they are handled.
- Use sensible numeric precision and consistent rounding for display.
- Example only: final marks 80, 78, 84 give total 242 and average 80.67. If each of three subjects has a maximum of 100, percentage is 80.67%.

### 6. Analytics

Show useful summaries such as class average, subject averages, highest and lowest marks, pass/fail counts or percentages, and students who may need academic support. Make the criteria for “needs support” visible/configurable rather than implying a universal standard.

### 7. Reports

Provide views and CSV export for:

- Individual student marksheet
- Class result
- Subject-wise results
- Department-wise performance
- Failed students
- Semester summary

Use safe CSV escaping and include useful headings. PDF export is optional.

## Required Java concepts to demonstrate

1. **2D arrays and matrix addition:** internal and external marks combine into final marks.
2. **Enum:** `Department` enum for department choices; convert user input safely and handle invalid values.
3. **Wrapper classes:** parse GUI text input with methods such as `Integer.valueOf()` and show appropriate validation; use autoboxing/unboxing naturally.
4. **Custom exceptions:** for cases such as invalid marks, duplicate USN, and missing records. Demonstrate clear `try`/`catch` handling; use `finally` where resource cleanup or a teaching example makes sense.
5. **Packages and imports:** organize model, service, repository/database, exception, and UI responsibilities in separate packages.

Optional extensions after the core project works: undo a marks edit with a stack; use an interface for report exporters; demonstrate inheritance/polymorphism for report formats; or process independent reports in a background task. Do not add these before the required workflow is complete.

## Architecture

Use a simple three-layer design:

- **Presentation:** Java Swing screens, forms, tables, and navigation.
- **Business logic:** services for students, subjects, marks, results, analytics, and reports.
- **Data access:** repository classes using JDBC and prepared statements.

Keep business rules out of UI classes. Use prepared statements for database operations. Handle database and validation errors with helpful messages. Initialize the schema automatically on first run and preserve data across restarts.

## Initial database design

Use a SQLite file named `academic_management.db` in a predictable application data location, and document that location. At minimum create:

- `students`: primary key, unique USN, name, department, semester, section.
- `subjects`: primary key, unique subject code, name, department, semester, internal/external maxima, and configured passing rules.
- `marks`: primary key, student foreign key, subject foreign key, internal marks, external marks; enforce uniqueness for the student/subject pair.

Enable SQLite foreign keys. Store source marks and calculate totals/results from them when needed to avoid stale duplicated results. Add schema initialization or lightweight migration handling so future launches work reliably.

## Suggested package layout

```text
src/main/java/com/college/academic/
  Main.java
  model/          Student, Subject, MarksRecord, AcademicResult, Department
  service/        StudentService, SubjectService, MarksService,
                  ResultCalculator, AnalyticsService, ReportService
  repository/     StudentRepository, SubjectRepository, MarksRepository
  database/       DatabaseManager
  exception/      InvalidMarksException, DuplicateStudentException,
                  StudentNotFoundException
  ui/             LoginFrame (optional), DashboardFrame, StudentFrame,
                  SubjectFrame, MarksFrame, ResultsFrame, ReportsFrame
src/test/java/...
```

Adjust the layout if implementation needs require it, but preserve clear separation of responsibilities.

## User workflow

1. Launch the application and reach the teacher dashboard.
2. Register students and add subjects.
3. Enter or update internal and external marks.
4. Calculate and review individual and class results.
5. Review analytics and incomplete/at-risk records.
6. Export relevant reports to CSV.
7. Close and relaunch the app to confirm stored data remains available.

## Delivery expectations

Create a working Maven project containing source code, database initialization, tests, and a useful `README.md`. Include:

- Build/run/test commands and any prerequisites.
- A feature summary and a clear explanation of the architecture.
- Sample data that is fictional and can be loaded safely for a demo.
- An explanation of where each required Java lab concept appears.
- A short 5–7 minute demonstration script for a teacher/professor.
- Clear notes for any incomplete features or assumptions.

Do not silently substitute a console or web application for the requested Swing desktop application. If a technical blocker prevents a requirement, explain it and propose the smallest suitable alternative.

## Development approach for Codex

Work in small, understandable phases and keep the project buildable after each phase:

1. Inspect the project folder and existing instructions. If it is empty, create the Maven foundation and `Main` entry point.
2. Implement model classes, enum, and custom exceptions.
3. Implement and test matrix-based marks calculation and result rules.
4. Add SQLite schema, repositories, and service-layer CRUD operations.
5. Build Swing screens and connect them to services.
6. Add analytics and CSV exports.
7. Run the build and tests, fix problems, and prepare sample data and demo notes.

At each phase, briefly explain what changed and how to run it. Do not overwrite existing user files without inspecting them first. Ask before making a choice that depends on the user's actual college passing/grading rules; meanwhile keep those rules configurable and use clearly marked fictional values for sample data.

## Ready-to-use instruction for Codex

Build the Student Academic Performance Management System described in this brief in the currently open project folder. First inspect the folder and any project instructions, then implement the project in the development phases above. Keep the application understandable for a student presentation, use Java 17 + Maven + Swing + SQLite/JDBC, and preserve the three-layer architecture. Make the 2D-array matrix addition, enum, wrapper-class parsing, custom exceptions, and packages/imports visible in real code and explain each in the README. Make assessment maxima and passing rules configurable; do not invent real institutional rules. Include fictional demo data, unit tests for calculation and validation, CSV reports, build/run instructions, and a short demo script. Run the build and tests after implementation, fix failures, and summarize the completed features and any remaining limitations. If the project folder already contains work, inspect and extend it instead of replacing it.
