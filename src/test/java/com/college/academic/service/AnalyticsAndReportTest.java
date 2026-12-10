package com.college.academic.service;

import com.college.academic.model.*;
import org.junit.jupiter.api.Test;
import java.io.StringWriter;
import java.util.List;
import static org.junit.jupiter.api.Assertions.*;

class AnalyticsAndReportTest {
    @Test void flagsLowCompleteResultsUsingChosenThreshold() {
        AcademicResult low=new AcademicResult("D1","Asha",Department.CSE,3,1,40,40,40,"FAIL");
        ClassOverview result=new AnalyticsService().overview(List.of(low),60);
        assertEquals(1,result.needingSupport());
        assertEquals(1,result.failed());
    }
    @Test void subjectAnalyticsReportsAverageExtremesAndPassRate() {
        List<MarksRecord> rows=List.of(
            new MarksRecord(1,"D1","Asha",Department.CSE,3,1,"S1","Java",18,62,30,70,12,28,1),
            new MarksRecord(2,"D2","Kabir",Department.CSE,3,1,"S1","Java",5,20,30,70,12,28,1));
        SubjectAnalytics stats=new AnalyticsService().bySubject(rows).get(0);
        assertEquals(2,stats.students());
        assertEquals(52.5,stats.average(),0.01);
        assertEquals(80L,stats.highest());
        assertEquals(25L,stats.lowest());
        assertEquals(50.0,stats.passPercentage());
    }
    @Test void writesEscapedIndividualMarksheetRows() throws Exception {
        String quote=String.valueOf((char)34);
        MarksRecord m=new MarksRecord(1,"D1","Asha, Rao",Department.CSE,3,1,"S1","Java "+quote+"Basics"+quote,18,62,30,70,12,28,1);
        StringWriter out=new StringWriter();
        new ReportService().write(ReportService.Type.INDIVIDUAL_MARKSHEET,"D1",List.of(m),List.of(),out);
        assertTrue(out.toString().contains(quote+"Asha, Rao"+quote));
        assertTrue(out.toString().contains(quote+"Java "+quote+quote+"Basics"+quote+quote+quote));
        assertTrue(out.toString().contains(quote+"80"+quote));
    }
    @Test void protectsCsvTextThatCouldBeInterpretedAsAFormula() throws Exception {
        StringWriter out=new StringWriter();
        new ReportService().write(ReportService.Type.INDIVIDUAL_MARKSHEET,"",List.of(),List.of(),out);
        MarksRecord formula=new MarksRecord(1,"=2+3","@SUM",Department.CSE,3,1,"+cmd","-Formula",1,1,30,70,0,0,1);
        out=new StringWriter();
        new ReportService().write(ReportService.Type.SUBJECT_RESULTS,"",List.of(formula),List.of(),out);
        assertTrue(out.toString().contains("'=2+3"));
        assertTrue(out.toString().contains("'@SUM"));
        assertTrue(out.toString().contains("'+cmd"));
    }
    @Test void generatesEveryAdvertisedReportType() throws Exception {
        List<MarksRecord> marks=List.of(
            new MarksRecord(1,"D1","Asha",Department.CSE,3,1,"S1","Java",18,62,30,70,12,28,2),
            new MarksRecord(1,"D1","Asha",Department.CSE,3,2,"S2","DB",20,58,30,70,12,28,2),
            new MarksRecord(2,"D2","Kabir",Department.CSE,3,1,"S1","Java",5,20,30,70,12,28,2),
            new MarksRecord(2,"D2","Kabir",Department.CSE,3,2,"S2","DB",15,40,30,70,12,28,2));
        List<AcademicResult> results=ResultCalculator.summarize(marks);
        ReportService service=new ReportService();
        for(ReportService.Type type:ReportService.Type.values()){
            StringWriter out=new StringWriter();service.write(type,"D1",marks,results,out);
            assertTrue(out.toString().contains("\r\n"),type+" should contain a CSV header and data row");
            ReportPreview preview=service.preview(type,"D1",marks,results);
            assertEquals(type==ReportService.Type.INDIVIDUAL_MARKSHEET?2:type==ReportService.Type.SUBJECT_RESULTS?4:type==ReportService.Type.DEPARTMENT_PERFORMANCE||type==ReportService.Type.SEMESTER_SUMMARY?1:type==ReportService.Type.FAILED_STUDENTS?1:2,preview.rows().size(),type+" should populate its selected report preview");
            assertEquals(type==ReportService.Type.SUBJECT_RESULTS?"Subject code":type==ReportService.Type.DEPARTMENT_PERFORMANCE||type==ReportService.Type.SEMESTER_SUMMARY?"Department":"USN",preview.columns().get(0));
        }
        StringWriter failed=new StringWriter();service.write(ReportService.Type.FAILED_STUDENTS,"",marks,results,failed);
        assertTrue(failed.toString().contains("Kabir"));
        assertFalse(failed.toString().contains("Asha"));
    }
}
