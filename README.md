# SAPMS - Student Academic Performance Management System

An offline-first academic records app. The browser interface runs on your own computer at `http://127.0.0.1:8765`; student data is stored in that browser's local IndexedDB and never sent to a college server or cloud service. Each laptop/browser has its own data. Use **Backup** and **Restore** to move records between devices.

## Start on Windows

1. Install Java 17 or later.
2. Double-click `run.bat` (keep the black server window open while using SAPMS).
3. SAPMS opens at `http://127.0.0.1:8765`. In Chrome or Edge, use the install icon/address-bar menu or the app's **Install app** button to install it like a desktop app.
4. The first visit needs the local server. After it loads once, the service worker caches the app interface for offline use. Start `run.bat` whenever you need to open SAPMS again.

The `run.bat` app is packaged in `target/SAPMS.jar` and serves only on this laptop's loopback address. It does not listen on the Wi-Fi network. It needs no account or internet at runtime. The browser interface is the default; use `java -jar target/SAPMS.jar --desktop` to open the older Swing interface.

## Build and verify from source

Requirements: JDK 17+ and Maven 3.8+. Run:

    mvn clean verify
    mvn package
    java -jar target/SAPMS.jar --smoke-check

Maven fetches pinned dependencies on the first build. `run-dev.bat` starts the app through Maven.

## Features

- Overview cards, pass-rate chart, configurable support threshold, and at-risk list.
- Student and subject records, search and filters, marks entry and editing, validation, and deletion of linked marks.
- Class results, individual marksheets, subject results, department performance, failed-student reports, and CSV export.
- Sample records for a quick presentation; the sample data is fictional and safe to delete.
- JSON **Backup** and **Restore** so you can copy your records between laptops. Restore replaces records in the current browser and asks for confirmation.
- Departments: CSE, AIML, ECE, MECH. Semesters: 1-8.

Results distinguish incomplete records from pass/fail. A result is complete only when every subject configured for that student's department and semester has a mark. Mark limits and pass minimums come from each subject's settings.

## Offline and data notes

There is no live multi-laptop synchronization because this project has no shared server. Data stays in the browser profile on the current laptop. To share updated data, export a backup on one laptop and restore it on another. Keep the backup file secure. Clearing browser site data removes the local records, so export backups regularly.

This is a student project, not a production student-information system. Use fictional records for presentation unless your instructor approves storing real student information.

## Concepts demonstrated

- Matrix addition in `ResultCalculator` for internal and external marks.
- Department enum, wrapper parsing, custom validation exceptions, JDBC repositories, SQLite constraints, and CSV reporting.
- The offline browser UI uses IndexedDB and a service worker, served by a Java loopback-only HTTP server.

See `PROJECT_BRIEF.md` for the original project requirements.

