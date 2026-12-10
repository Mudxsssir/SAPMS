package com.college.academic.database;

import java.nio.file.Files;
import java.nio.file.Path;
import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.SQLException;
import java.sql.Statement;

/** Creates the per-user app database so installed builds can write without admin rights. */
public final class DatabaseManager {
    private final String url;
    public DatabaseManager() throws Exception {
        String appData=System.getenv("APPDATA");
        Path base=appData==null||appData.isBlank()?Path.of(System.getProperty("user.home"),".sapms"):Path.of(appData,"SAPMS");
        this.url="jdbc:sqlite:"+base.resolve("academic_management.db").toAbsolutePath();
        Files.createDirectories(base);
    }
    public DatabaseManager(Path dir) throws Exception {
        Files.createDirectories(dir);
        url = "jdbc:sqlite:" + dir.resolve("academic_management.db").toAbsolutePath();
    }
    public Connection connect() throws SQLException {
        Connection c = DriverManager.getConnection(url);
        try (Statement s = c.createStatement()) { s.execute("PRAGMA foreign_keys = ON"); }
        return c;
    }
    public void initialize() throws SQLException {
        try (Connection c = connect(); Statement s = c.createStatement()) {
            s.executeUpdate("CREATE TABLE IF NOT EXISTS students (id INTEGER PRIMARY KEY AUTOINCREMENT, usn TEXT NOT NULL COLLATE NOCASE UNIQUE, name TEXT NOT NULL, department TEXT NOT NULL, semester INTEGER NOT NULL CHECK(semester BETWEEN 1 AND 8), section TEXT NOT NULL)");
            s.executeUpdate("CREATE TABLE IF NOT EXISTS subjects (id INTEGER PRIMARY KEY AUTOINCREMENT, code TEXT NOT NULL COLLATE NOCASE UNIQUE, name TEXT NOT NULL, department TEXT NOT NULL, semester INTEGER NOT NULL CHECK(semester BETWEEN 1 AND 8), max_internal INTEGER NOT NULL CHECK(max_internal > 0), max_external INTEGER NOT NULL CHECK(max_external > 0), pass_internal INTEGER NOT NULL DEFAULT 0, pass_external INTEGER NOT NULL DEFAULT 0, CHECK(pass_internal BETWEEN 0 AND max_internal), CHECK(pass_external BETWEEN 0 AND max_external))");
            s.executeUpdate("CREATE TABLE IF NOT EXISTS marks (id INTEGER PRIMARY KEY AUTOINCREMENT, student_id INTEGER NOT NULL REFERENCES students(id) ON DELETE CASCADE, subject_id INTEGER NOT NULL REFERENCES subjects(id) ON DELETE CASCADE, internal_marks INTEGER NOT NULL, external_marks INTEGER NOT NULL, UNIQUE(student_id, subject_id))");
            s.executeUpdate("CREATE TABLE IF NOT EXISTS app_settings (setting_key TEXT PRIMARY KEY, setting_value TEXT NOT NULL)");
            s.executeUpdate("CREATE TRIGGER IF NOT EXISTS students_semester_insert BEFORE INSERT ON students WHEN NEW.semester<1 OR NEW.semester>8 BEGIN SELECT RAISE(ABORT,'Semester must be between 1 and 8.'); END");
            s.executeUpdate("CREATE TRIGGER IF NOT EXISTS students_semester_update BEFORE UPDATE OF semester ON students WHEN NEW.semester<1 OR NEW.semester>8 BEGIN SELECT RAISE(ABORT,'Semester must be between 1 and 8.'); END");
            s.executeUpdate("CREATE TRIGGER IF NOT EXISTS subjects_semester_insert BEFORE INSERT ON subjects WHEN NEW.semester<1 OR NEW.semester>8 BEGIN SELECT RAISE(ABORT,'Semester must be between 1 and 8.'); END");
            s.executeUpdate("CREATE TRIGGER IF NOT EXISTS subjects_semester_update BEFORE UPDATE OF semester ON subjects WHEN NEW.semester<1 OR NEW.semester>8 BEGIN SELECT RAISE(ABORT,'Semester must be between 1 and 8.'); END");
            s.executeUpdate("CREATE TRIGGER IF NOT EXISTS marks_validate_insert BEFORE INSERT ON marks BEGIN SELECT CASE WHEN NEW.internal_marks<0 OR NEW.internal_marks>(SELECT max_internal FROM subjects WHERE id=NEW.subject_id) OR NEW.external_marks<0 OR NEW.external_marks>(SELECT max_external FROM subjects WHERE id=NEW.subject_id) THEN RAISE(ABORT,'Marks exceed the configured maximum.') END; SELECT CASE WHEN (SELECT department FROM students WHERE id=NEW.student_id)!=(SELECT department FROM subjects WHERE id=NEW.subject_id) OR (SELECT semester FROM students WHERE id=NEW.student_id)!=(SELECT semester FROM subjects WHERE id=NEW.subject_id) THEN RAISE(ABORT,'Student and subject department/semester must match.') END; END");
            s.executeUpdate("CREATE TRIGGER IF NOT EXISTS marks_validate_update BEFORE UPDATE ON marks BEGIN SELECT CASE WHEN NEW.internal_marks<0 OR NEW.internal_marks>(SELECT max_internal FROM subjects WHERE id=NEW.subject_id) OR NEW.external_marks<0 OR NEW.external_marks>(SELECT max_external FROM subjects WHERE id=NEW.subject_id) THEN RAISE(ABORT,'Marks exceed the configured maximum.') END; SELECT CASE WHEN (SELECT department FROM students WHERE id=NEW.student_id)!=(SELECT department FROM subjects WHERE id=NEW.subject_id) OR (SELECT semester FROM students WHERE id=NEW.student_id)!=(SELECT semester FROM subjects WHERE id=NEW.subject_id) THEN RAISE(ABORT,'Student and subject department/semester must match.') END; END");
            s.executeUpdate("CREATE TRIGGER IF NOT EXISTS students_academic_change BEFORE UPDATE OF department,semester ON students WHEN EXISTS (SELECT 1 FROM marks m JOIN subjects u ON u.id=m.subject_id WHERE m.student_id=OLD.id AND (u.department<>NEW.department OR u.semester<>NEW.semester)) BEGIN SELECT RAISE(ABORT,'Remove or update existing marks before changing department/semester.'); END");
            s.executeUpdate("CREATE TRIGGER IF NOT EXISTS subjects_academic_change BEFORE UPDATE OF department,semester ON subjects WHEN EXISTS (SELECT 1 FROM marks m JOIN students t ON t.id=m.student_id WHERE m.subject_id=OLD.id AND (t.department<>NEW.department OR t.semester<>NEW.semester)) BEGIN SELECT RAISE(ABORT,'Remove or update existing marks before changing department/semester.'); END");
            s.executeUpdate("CREATE TRIGGER IF NOT EXISTS subjects_maximum_change BEFORE UPDATE OF max_internal,max_external ON subjects WHEN EXISTS (SELECT 1 FROM marks m WHERE m.subject_id=OLD.id AND (m.internal_marks>NEW.max_internal OR m.external_marks>NEW.max_external)) BEGIN SELECT RAISE(ABORT,'Assessment maximum cannot be lowered below an existing mark.'); END");
        }
    }
}
