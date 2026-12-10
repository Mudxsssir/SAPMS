package com.college.academic.repository;

import com.college.academic.database.DatabaseManager;
import com.college.academic.exception.DuplicateStudentException;
import com.college.academic.model.*;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import java.nio.file.Path;
import java.sql.SQLException;
import static org.junit.jupiter.api.Assertions.*;

class AcademicRepositoryTest {
    @TempDir Path temp;
    @Test void persistsStudentsAndMarksAndRejectsInvalidMarks() throws Exception {
        DatabaseManager db=new DatabaseManager(temp);db.initialize();AcademicRepository repo=new AcademicRepository(db);
        repo.saveStudent(new Student(0,"T001","Asha",Department.CSE,3,"A"));
        repo.saveSubject(new Subject(0,"BCS301","Java",Department.CSE,3,30,70,12,28));
        assertThrows(IllegalArgumentException.class,()->repo.saveStudent(new Student(0,"T009","Invalid",Department.CSE,9,"A")));
        assertThrows(IllegalArgumentException.class,()->repo.saveSubject(new Subject(0,"BCS309","Invalid",Department.CSE,9,30,70,12,28)));
        assertEquals(1,repo.students("").size());
        int student=repo.students("").get(0).id(),subject=repo.subjects().get(0).id();
        repo.saveMarks(student,subject,18,62);
        assertEquals(80,repo.marks().get(0).total());
        assertThrows(SQLException.class,()->repo.saveMarks(student,subject,-1,62));
        assertThrows(SQLException.class,()->repo.saveMarks(student,subject,18,-1));
        assertThrows(SQLException.class,()->repo.saveMarks(student,subject,18,71));
        AcademicRepository reopened=new AcademicRepository(new DatabaseManager(temp));
        assertEquals(80,reopened.marks().get(0).total(),"records must persist after a new connection/restart");
        assertThrows(DuplicateStudentException.class,()->reopened.saveStudent(new Student(0,"T001","Duplicate",Department.CSE,3,"A")));
        assertThrows(SQLException.class,()->reopened.saveMarks(student,subject,31,62));
        assertEquals(80,reopened.marks().get(0).total());
        assertThrows(SQLException.class,()->reopened.saveStudent(new Student(student,"T001","Asha",Department.CSE,4,"A")));
        assertThrows(SQLException.class,()->reopened.saveSubject(new Subject(subject,"BCS301","Java",Department.CSE,3,17,70,12,28)));
        reopened.saveSupportThreshold(72.5);
        assertEquals(72.5,reopened.supportThreshold());
        assertThrows(IllegalArgumentException.class,()->reopened.saveSupportThreshold(101));
        assertThrows(IllegalArgumentException.class,()->reopened.saveSupportThreshold(Double.NaN));
    }
    @Test void loadsRepeatableFictionalDemoData() throws Exception {
        DatabaseManager db=new DatabaseManager(temp);db.initialize();AcademicRepository repo=new AcademicRepository(db);
        repo.addDemoData();repo.addDemoData();
        assertEquals(3,repo.students("").size());
        assertEquals(3,repo.subjects().size());
        assertEquals(9,repo.marks().size());
        assertEquals(3,repo.students("",Department.CSE,3).size());
        assertEquals(0,repo.students("",Department.MECH,3).size());
        assertEquals(1,repo.students("DEMO002",null,0).size());
        assertEquals(3,repo.subjects(Department.CSE,3).size());
        assertEquals(4,Department.values().length,"CSE, AIML, ECE, and MECH should be supported");
        repo.deleteMarks(repo.marks().get(0).studentId(),repo.marks().get(0).subjectId());
        assertEquals(8,repo.marks().size());
        repo.deleteStudent(repo.students("DEMO001").get(0).id());
        assertEquals(6,repo.marks().size(),"deleting a student cascades only their marks");
        repo.deleteSubject(repo.subjects().get(0).id());
        assertEquals(4,repo.marks().size(),"deleting a subject cascades only its marks");
    }
    @Test void supportsAimlDepartment() throws Exception {
        DatabaseManager db=new DatabaseManager(temp);db.initialize();AcademicRepository repo=new AcademicRepository(db);
        repo.saveStudent(new Student(0,"AIML001","Tara",Department.AIML,1,"A"));
        assertEquals(Department.AIML,repo.students("").get(0).department());
    }
}
