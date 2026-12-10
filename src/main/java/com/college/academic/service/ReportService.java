package com.college.academic.service;

import com.college.academic.model.*;
import java.io.IOException;
import java.io.Writer;
import java.util.*;

/** Builds classroom-friendly report previews and safe CSV exports from the same data. */
public final class ReportService {
    public enum Type { CLASS_RESULTS, INDIVIDUAL_MARKSHEET, SUBJECT_RESULTS, DEPARTMENT_PERFORMANCE, FAILED_STUDENTS, SEMESTER_SUMMARY }

    public String title(Type type) {
        return switch(type) {
            case CLASS_RESULTS -> "Class results";
            case INDIVIDUAL_MARKSHEET -> "Individual student marksheet";
            case SUBJECT_RESULTS -> "Subject-wise results";
            case DEPARTMENT_PERFORMANCE -> "Department performance";
            case FAILED_STUDENTS -> "Failed students";
            case SEMESTER_SUMMARY -> "Semester summary";
        };
    }
    public ReportPreview preview(Type type,String key,List<MarksRecord> marks,List<AcademicResult> results) {
        List<String> columns=new ArrayList<>();List<List<String>> rows=new ArrayList<>();
        switch(type) {
            case CLASS_RESULTS -> {
                columns=List.of("USN","Student","Department","Semester","Recorded subjects","Total","Average / recorded subject","Percentage / recorded maxima","Status");
                for(AcademicResult r:results)rows.add(resultRow(r));
            }
            case INDIVIDUAL_MARKSHEET -> {
                columns=List.of("USN","Student","Department","Semester","Subject code","Subject","Internal","External","Total","Status");
                if(key!=null)for(MarksRecord m:marks)if(m.usn().equalsIgnoreCase(key))rows.add(List.of(m.usn(),m.studentName(),m.department().name(),Integer.toString(m.semester()),m.subjectCode(),m.subjectName(),Integer.toString(m.internalMarks()),Integer.toString(m.externalMarks()),Long.toString(m.total()),m.passed()?"PASS":"FAIL"));
            }
            case SUBJECT_RESULTS -> {
                columns=List.of("Subject code","Subject","USN","Student","Department","Semester","Internal","External","Total","Status");
                for(MarksRecord m:marks)rows.add(markRow(m));
            }
            case FAILED_STUDENTS -> {
                columns=List.of("USN","Student","Department","Semester","Recorded subjects","Total","Percentage","Status");
                for(AcademicResult r:results)if(r.status().equals("FAIL"))rows.add(List.of(r.usn(),r.studentName(),r.department().name(),Integer.toString(r.semester()),Integer.toString(r.subjects()),Long.toString(r.total()),fmt(r.percentage()),r.status()));
            }
            case DEPARTMENT_PERFORMANCE -> {
                columns=List.of("Department","Semester","Students with records","Complete results","Incomplete results","Average percentage (complete)","Pass percentage (complete)");
                rows=summary(results,false);
            }
            case SEMESTER_SUMMARY -> {
                columns=List.of("Department","Semester","Students with records","Complete results","Incomplete results","Average percentage (complete)","Pass percentage (complete)");
                rows=summary(results,true);
            }
        }
        return new ReportPreview(title(type),List.copyOf(columns),List.copyOf(rows));
    }
    public void write(Type type,String key,List<MarksRecord> marks,List<AcademicResult> results,Writer out)throws IOException {
        ReportPreview report=preview(type,key,marks,results);
        row(out,report.columns());
        for(List<String> values:report.rows())row(out,values);
    }
    private static List<List<String>> summary(List<AcademicResult> results,boolean bySemester) {
        List<List<String>> out=new ArrayList<>();Map<String,List<AcademicResult>> groups=new TreeMap<>();
        for(AcademicResult r:results){String key=bySemester?r.department()+"|"+r.semester():r.department().name()+"|0";groups.computeIfAbsent(key,k->new ArrayList<>()).add(r);}
        for(List<AcademicResult> group:groups.values()){
            int passed=0,complete=0,incomplete=0;double total=0;
            for(AcademicResult r:group){if(r.status().equals("INCOMPLETE"))incomplete++;else{complete++;total+=r.percentage();if(r.status().equals("PASS"))passed++;}}
            AcademicResult first=group.get(0);
            out.add(List.of(first.department().name(),bySemester?Integer.toString(first.semester()):"All",Integer.toString(group.size()),Integer.toString(complete),Integer.toString(incomplete),complete==0?"":fmt(total/complete),complete==0?"":fmt(100.0*passed/complete)));
        }
        return out;
    }
    private static List<String> resultRow(AcademicResult r){return List.of(r.usn(),r.studentName(),r.department().name(),Integer.toString(r.semester()),Integer.toString(r.subjects()),Long.toString(r.total()),fmt(r.average()),fmt(r.percentage()),r.status());}
    private static List<String> markRow(MarksRecord m){return List.of(m.subjectCode(),m.subjectName(),m.usn(),m.studentName(),m.department().name(),Integer.toString(m.semester()),Integer.toString(m.internalMarks()),Integer.toString(m.externalMarks()),Long.toString(m.total()),m.passed()?"PASS":"FAIL");}
    private static String fmt(double n){return String.format(Locale.ROOT,"%.2f",n);}
    private static void row(Writer w,List<String> fields)throws IOException{
        for(int i=0;i<fields.size();i++){if(i>0)w.write(',');String v=fields.get(i)==null?"":fields.get(i);if(v.matches("^[=+@-].*"))v="'"+v;w.write('"');w.write(v.replace("\"","\"\""));w.write('"');}
        w.write("\r\n");
    }
}
