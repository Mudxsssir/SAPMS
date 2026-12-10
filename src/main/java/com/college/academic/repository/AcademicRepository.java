package com.college.academic.repository;

import com.college.academic.database.DatabaseManager;
import com.college.academic.exception.DuplicateStudentException;
import com.college.academic.model.*;
import java.sql.*;
import java.util.*;

/** JDBC data access; all user values are bound with PreparedStatement. */
public final class AcademicRepository {
    private final DatabaseManager db;
    public AcademicRepository(DatabaseManager db) { this.db = db; }

    public List<Student> students(String filter) throws SQLException {
        return students(filter,null,0);
    }
    public List<Student> students(String filter, Department department, int semester) throws SQLException {
        String q = "%" + (filter == null ? "" : filter.trim()) + "%";
        List<Student> rows = new ArrayList<>();
        try (Connection c=db.connect(); PreparedStatement p=c.prepareStatement("SELECT * FROM students WHERE (usn LIKE ? OR name LIKE ?) AND (? IS NULL OR department=?) AND (?=0 OR semester=?) ORDER BY usn")) {
            p.setString(1,q); p.setString(2,q); p.setString(3,department==null?null:department.name());p.setString(4,department==null?null:department.name());p.setInt(5,semester);p.setInt(6,semester); try(ResultSet r=p.executeQuery()) { while(r.next()) rows.add(new Student(r.getInt("id"),r.getString("usn"),r.getString("name"),Department.fromText(r.getString("department")),r.getInt("semester"),r.getString("section"))); }
        } return rows;
    }
    public List<Subject> subjects() throws SQLException {
        return subjects(null,0);
    }
    public List<Subject> subjects(Department department,int semester) throws SQLException {
        List<Subject> rows=new ArrayList<>();
        try(Connection c=db.connect(); PreparedStatement p=c.prepareStatement("SELECT * FROM subjects WHERE (? IS NULL OR department=?) AND (?=0 OR semester=?) ORDER BY semester,code")) {
            p.setString(1,department==null?null:department.name());p.setString(2,department==null?null:department.name());p.setInt(3,semester);p.setInt(4,semester);
            try(ResultSet r=p.executeQuery()) {
            while(r.next()) rows.add(new Subject(r.getInt("id"),r.getString("code"),r.getString("name"),Department.fromText(r.getString("department")),r.getInt("semester"),r.getInt("max_internal"),r.getInt("max_external"),r.getInt("pass_internal"),r.getInt("pass_external")));
            }
        } return rows;
    }
    public void saveStudent(Student x) throws SQLException, DuplicateStudentException {
        if(x.semester()<1||x.semester()>8)throw new IllegalArgumentException("Semester must be between 1 and 8.");
        String sql=x.id()==0 ? "INSERT INTO students(usn,name,department,semester,section) VALUES(?,?,?,?,?)" : "UPDATE students SET usn=?,name=?,department=?,semester=?,section=? WHERE id=?";
        try(Connection c=db.connect(); PreparedStatement p=c.prepareStatement(sql)) {
            p.setString(1,x.usn().trim()); p.setString(2,x.name().trim()); p.setString(3,x.department().name()); p.setInt(4,x.semester()); p.setString(5,x.section().trim()); if(x.id()!=0)p.setInt(6,x.id()); p.executeUpdate();
        } catch(SQLException e) { if(e.getMessage()!=null && e.getMessage().toLowerCase().contains("unique")) throw new DuplicateStudentException("That USN is already registered."); throw e; }
    }
    public void deleteStudent(int id) throws SQLException { try(Connection c=db.connect();PreparedStatement p=c.prepareStatement("DELETE FROM students WHERE id=?")){p.setInt(1,id);p.executeUpdate();} }
    public void saveSubject(Subject x) throws SQLException {
        if(x.semester()<1||x.semester()>8)throw new IllegalArgumentException("Semester must be between 1 and 8.");
        String sql=x.id()==0 ? "INSERT INTO subjects(code,name,department,semester,max_internal,max_external,pass_internal,pass_external) VALUES(?,?,?,?,?,?,?,?)" : "UPDATE subjects SET code=?,name=?,department=?,semester=?,max_internal=?,max_external=?,pass_internal=?,pass_external=? WHERE id=?";
        try(Connection c=db.connect();PreparedStatement p=c.prepareStatement(sql)){p.setString(1,x.code().trim());p.setString(2,x.name().trim());p.setString(3,x.department().name());p.setInt(4,x.semester());p.setInt(5,x.maxInternal());p.setInt(6,x.maxExternal());p.setInt(7,x.passInternal());p.setInt(8,x.passExternal());if(x.id()!=0)p.setInt(9,x.id());p.executeUpdate();}
    }
    public void deleteSubject(int id) throws SQLException { try(Connection c=db.connect();PreparedStatement p=c.prepareStatement("DELETE FROM subjects WHERE id=?")){p.setInt(1,id);p.executeUpdate();} }
    public List<MarksRecord> marks() throws SQLException {
        List<MarksRecord> rows=new ArrayList<>(); String sql="SELECT st.id student_id,st.usn,st.name student_name,st.department,st.semester,su.id subject_id,su.code subject_code,su.name subject_name,m.internal_marks,m.external_marks,su.max_internal,su.max_external,su.pass_internal,su.pass_external,(SELECT COUNT(*) FROM subjects sx WHERE sx.department=st.department AND sx.semester=st.semester) expected_subjects FROM marks m JOIN students st ON st.id=m.student_id JOIN subjects su ON su.id=m.subject_id ORDER BY st.usn,su.code";
        try(Connection c=db.connect();Statement s=c.createStatement();ResultSet r=s.executeQuery(sql)){while(r.next())rows.add(new MarksRecord(r.getInt("student_id"),r.getString("usn"),r.getString("student_name"),Department.fromText(r.getString("department")),r.getInt("semester"),r.getInt("subject_id"),r.getString("subject_code"),r.getString("subject_name"),r.getInt("internal_marks"),r.getInt("external_marks"),r.getInt("max_internal"),r.getInt("max_external"),r.getInt("pass_internal"),r.getInt("pass_external"),r.getInt("expected_subjects")));} return rows;
    }
    public double supportThreshold() throws SQLException {
        try(Connection c=db.connect();PreparedStatement p=c.prepareStatement("SELECT setting_value FROM app_settings WHERE setting_key='support_threshold'")){
            try(ResultSet r=p.executeQuery()){
                if(!r.next())return 60.0;
                try { double value=Double.parseDouble(r.getString(1));if(Double.isFinite(value)&&value>=0&&value<=100)return value; }
                catch(NumberFormatException ignored) { }
                throw new SQLException("The saved academic-support threshold is invalid.");
            }
        }
    }
    public void saveSupportThreshold(double value)throws SQLException{
        if(!Double.isFinite(value)||value<0||value>100)throw new IllegalArgumentException("Support threshold must be between 0 and 100 percent.");
        try(Connection c=db.connect();PreparedStatement p=c.prepareStatement("INSERT INTO app_settings(setting_key,setting_value) VALUES('support_threshold',?) ON CONFLICT(setting_key) DO UPDATE SET setting_value=excluded.setting_value")){p.setString(1,Double.toString(value));p.executeUpdate();}
    }
    public void saveMarks(int studentId,int subjectId,int internal,int external) throws SQLException {
        String sql="INSERT INTO marks(student_id,subject_id,internal_marks,external_marks) VALUES(?,?,?,?) ON CONFLICT(student_id,subject_id) DO UPDATE SET internal_marks=excluded.internal_marks,external_marks=excluded.external_marks";
        try(Connection c=db.connect();PreparedStatement p=c.prepareStatement(sql)){p.setInt(1,studentId);p.setInt(2,subjectId);p.setInt(3,internal);p.setInt(4,external);p.executeUpdate();}
    }
    public void deleteMarks(int studentId,int subjectId)throws SQLException{try(Connection c=db.connect();PreparedStatement p=c.prepareStatement("DELETE FROM marks WHERE student_id=? AND subject_id=?")){p.setInt(1,studentId);p.setInt(2,subjectId);p.executeUpdate();}}
    public void addDemoData() throws SQLException {
        try(Connection c=db.connect()) {
            c.setAutoCommit(false);
            try {
                try(Statement s=c.createStatement()) {
                    s.executeUpdate("INSERT OR IGNORE INTO students(usn,name,department,semester,section) VALUES('DEMO001','Asha Rao','CSE',3,'A'),('DEMO002','Kabir Shah','CSE',3,'A'),('DEMO003','Mira Sen','CSE',3,'A')");
                    s.executeUpdate("INSERT OR IGNORE INTO subjects(code,name,department,semester,max_internal,max_external,pass_internal,pass_external) VALUES('DEMO301','Java Programming','CSE',3,30,70,12,28),('DEMO302','Database Systems','CSE',3,30,70,12,28),('DEMO303','Computer Networks','CSE',3,30,70,12,28)");
                }
                int[][] internal={{18,20,24},{22,19,21},{25,23,20}}, external={{62,58,60},{55,61,59},{60,57,65}};
                String[] usns={"DEMO001","DEMO002","DEMO003"}, codes={"DEMO301","DEMO302","DEMO303"};
                try(PreparedStatement p=c.prepareStatement("INSERT OR IGNORE INTO marks(student_id,subject_id,internal_marks,external_marks) SELECT st.id,su.id,?,? FROM students st,subjects su WHERE st.usn=? AND su.code=?")) {
                    for(int i=0;i<usns.length;i++) for(int j=0;j<codes.length;j++){p.setInt(1,internal[i][j]);p.setInt(2,external[i][j]);p.setString(3,usns[i]);p.setString(4,codes[j]);p.executeUpdate();}
                }
                c.commit();
            } catch(SQLException e) { c.rollback(); throw e; }
        }
    }
}
