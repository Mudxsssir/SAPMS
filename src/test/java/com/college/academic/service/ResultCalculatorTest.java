package com.college.academic.service;

import com.college.academic.exception.InvalidMarksException;
import com.college.academic.model.*;
import java.util.List;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

class ResultCalculatorTest {
    @Test void addsMatricesElementByElement() throws Exception {
        int[][] result=ResultCalculator.addMatrices(new int[][]{{18,20},{22,19}},new int[][]{{62,58},{55,61}});
        assertArrayEquals(new int[]{80,78},result[0]);
        assertArrayEquals(new int[]{77,80},result[1]);
    }
    @Test void rejectsMismatchedDimensions(){assertThrows(InvalidMarksException.class,()->ResultCalculator.addMatrices(new int[][]{{1,2}},new int[][]{{3}}));}
    @Test void rejectsNegativeMarks(){assertThrows(InvalidMarksException.class,()->ResultCalculator.addMatrices(new int[][]{{-1}},new int[][]{{3}}));}
    @Test void rejectsNullAndRaggedMatrices(){
        assertThrows(InvalidMarksException.class,()->ResultCalculator.addMatrices(null,new int[][]{{1}}));
        assertThrows(InvalidMarksException.class,()->ResultCalculator.addMatrices(new int[][]{{1},{2,3}},new int[][]{{4},{5,6}}));
    }
    @Test void rejectsCombinedIntegerOverflow(){
        assertThrows(InvalidMarksException.class,()->ResultCalculator.addMatrices(new int[][]{{Integer.MAX_VALUE}},new int[][]{{1}}));
    }
    @Test void validatesConfiguredMaximums(){assertThrows(InvalidMarksException.class,()->ResultCalculator.validateMarks(31,2,30,70));}
    @Test void acceptsInclusiveAssessmentBoundaries() throws Exception {
        ResultCalculator.validateMarks(0,0,30,70);
        ResultCalculator.validateMarks(30,70,30,70);
    }
    @Test void reportsIncompleteWhenAnySubjectMarksAreMissing() {
        MarksRecord one=new MarksRecord(1,"D1","Asha",Department.CSE,3,1,"S1","Java",18,62,30,70,12,28,3);
        assertEquals("INCOMPLETE",ResultCalculator.summarize(List.of(one)).get(0).status());
    }
    @Test void calculatesTotalsAveragesPercentAndSubjectFailStatus() {
        List<MarksRecord> rows=List.of(
            new MarksRecord(1,"D1","Asha",Department.CSE,3,1,"S1","Java",18,62,30,70,12,28,3),
            new MarksRecord(1,"D1","Asha",Department.CSE,3,2,"S2","DB",20,58,30,70,12,28,3),
            new MarksRecord(1,"D1","Asha",Department.CSE,3,3,"S3","Networks",24,60,30,70,12,28,3));
        AcademicResult result=ResultCalculator.summarize(rows).get(0);
        assertEquals(242L,result.total());
        assertEquals(80.6667,result.average(),0.01);
        assertEquals(80.6667,result.percentage(),0.01);
        assertEquals("PASS",result.status());
        MarksRecord failed=new MarksRecord(1,"D1","Asha",Department.CSE,3,3,"S3","Networks",24,20,30,70,12,28,3);
        assertEquals("FAIL",ResultCalculator.summarize(List.of(rows.get(0),rows.get(1),failed)).get(0).status());
    }
}
