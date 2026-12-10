# SAPMS - Student Academic Performance Management System

A college demonstration desktop app built with Java 17, Swing, SQLite, JDBC, and Maven. It stores fictional or class-entered student data locally on the computer.

## Start the ready-to-run app

After building the project once, double-click **run.bat** on Windows. It starts the self-contained target/SAPMS.jar. You do not need to open the source code or use an IDE to run that built app.

For the demo, select **Load demo data** on the top right. The sample uses fictional CSE students. The action is safe to repeat and does not overwrite marks already entered.

## Build and test from source

Requirements for a source build: JDK 17 or newer and Maven 3.8 or newer. Open a terminal in this folder and run:

    mvn test
    mvn package

Maven downloads the pinned JDBC, test, and build dependencies on the first run. The package command creates the runnable target/SAPMS.jar; run it with java -jar target/SAPMS.jar. run-dev.bat launches the app from source through Maven.

Run the packaged build's database and demo-data check with:

    java -jar target/SAPMS.jar --smoke-check

## App workflow

1. **Overview:** student and subject totals, complete-result class average, at-risk count, a subject pass-rate chart, and the students to review. The chart follows each subject's configured pass rules.
2. **Students:** add, edit, delete, search, and filter by USN/name, department, and semester. USNs are unique.
3. **Subjects:** add, edit, delete, and filter subjects. Configure internal/external maxima and separate pass minimums.
4. **Marks:** enter or update marks, validate configured ranges, and delete a selected marks record. The database also checks mark ranges and student/subject department-semester matching.
5. **Results & Reports:** view individual totals, average, percentage, PASS/FAIL/INCOMPLETE status, and subject performance. Export class results, individual marksheets, subject results, department performance, failed students, or semester summaries as CSV.

The results screen includes only students with at least one recorded mark. Missing subject entries are identified as INCOMPLETE; they are never treated as zero. The displayed average and percentage for an incomplete student are based on recorded subjects only and should not be presented as a final grade. PASS/FAIL is based on each subject's configured internal and external pass minimums.

The overview's academic-support threshold starts at 60 percent. Choose **Support settings** to change it. Only complete results below that threshold are listed as needing review. This is a demonstration aid, not a college-wide rule.

## Data and rules

The database is saved in the current Windows user's AppData\SAPMS folder; other laptop accounts keep separate data. Back up this file to preserve records. Student and subject deletes also delete linked marks.

Default demo assessment settings are 30 internal + 70 external, with minimums of 12 and 28. These are fictional examples. Confirm your college's real marks and pass rules with your instructor before entering actual grades. The app is a local single-user teaching demo; it has no teacher login and is not designed for sensitive production records.

## Java concepts shown in the code

- **2D arrays / matrix addition:** ResultCalculator.addMatrices adds corresponding internal and external marks using nested loops. Matrix rows are students; columns are subjects.
- **Enum:** Department restricts department values to CSE, AIML, ECE, and MECH.
- **Wrapper classes:** Integer.valueOf() parses values entered in Swing fields and reports invalid numeric input.
- **Custom exceptions:** InvalidMarksException and DuplicateStudentException provide specific validation errors.
- **Packages and imports:** models, services, repositories, database, exceptions, and UI have separate packages.
- **JDBC:** the repository uses prepared statements and SQLite foreign-key rules.

## Short professor demo

1. Start the app and load the fictional demo data.
2. Show the student and subject filters, then open Marks.
3. Explain internal and external values and the nested matrix addition.
4. Open Results and Reports; point out totals, percentages, subject averages, and pass/fail status.
5. Show the Overview at-risk list and edit its percentage threshold.
6. Try entering a mark above the configured maximum and show the validation.
7. Export a department or class CSV report, then restart to demonstrate saved data.

See PROJECT_BRIEF.md for the detailed project requirements and original development brief.
