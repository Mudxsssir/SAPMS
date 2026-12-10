package com.college.academic.service;

import com.college.academic.exception.InvalidMarksException;
import com.college.academic.model.AcademicResult;
import com.college.academic.model.MarksRecord;
import java.util.*;

public final class ResultCalculator {
    private ResultCalculator() {}
    public static int[][] addMatrices(int[][] internalMarks, int[][] externalMarks) throws InvalidMarksException {
        if(internalMarks==null||externalMarks==null||internalMarks.length!=externalMarks.length) throw new InvalidMarksException("Marks matrices must have the same number of rows.");
        int columns=internalMarks.length==0?0:rowLength(internalMarks[0]);
        if(externalMarks.length>0&&rowLength(externalMarks[0])!=columns) throw new InvalidMarksException("Marks matrices must have matching dimensions.");
        int[][] total=new int[internalMarks.length][columns];
        for(int i=0;i<internalMarks.length;i++){
            if(rowLength(internalMarks[i])!=columns||rowLength(externalMarks[i])!=columns) throw new InvalidMarksException("Marks matrices must be rectangular and have matching dimensions.");
            for(int j=0;j<columns;j++){
                if(internalMarks[i][j]<0||externalMarks[i][j]<0)throw new InvalidMarksException("Marks cannot be negative.");
                try { total[i][j]=Math.addExact(internalMarks[i][j],externalMarks[i][j]); }
                catch(ArithmeticException e){throw new InvalidMarksException("Combined marks exceed the supported numeric range.");}
            }
        } return total;
    }
    private static int rowLength(int[] row)throws InvalidMarksException{if(row==null)throw new InvalidMarksException("A marks matrix row cannot be null.");return row.length;}
    public static void validateMarks(int internal,int external,int maxInternal,int maxExternal)throws InvalidMarksException{
        if(maxInternal<=0||maxExternal<=0||internal<0||internal>maxInternal||external<0||external>maxExternal) throw new InvalidMarksException("Marks must be within the configured assessment maxima.");
    }
    public static List<AcademicResult> summarize(List<MarksRecord> records){
        Map<String,List<MarksRecord>> grouped=new LinkedHashMap<>();for(MarksRecord r:records)grouped.computeIfAbsent(r.usn(),k->new ArrayList<>()).add(r);
        List<AcademicResult> out=new ArrayList<>();for(List<MarksRecord> list:grouped.values()){
            long total=0,max=0;int failed=0;for(MarksRecord r:list){total=Math.addExact(total,r.total());max=Math.addExact(max,(long)r.maxInternal()+r.maxExternal());if(!r.passed())failed++;}
            double avg=(double)total/list.size(),pct=max==0?0:100.0*((double)total/max);
            int expected=list.stream().mapToInt(MarksRecord::expectedSubjects).max().orElse(0);
            String status=list.size()<expected?"INCOMPLETE":(failed==0?"PASS":"FAIL");
            out.add(new AcademicResult(list.get(0).usn(),list.get(0).studentName(),list.get(0).department(),list.get(0).semester(),list.size(),total,avg,pct,status));
        }return out;
    }
}
