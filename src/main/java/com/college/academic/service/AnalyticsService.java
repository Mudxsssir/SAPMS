package com.college.academic.service;

import com.college.academic.model.MarksRecord;
import com.college.academic.model.SubjectAnalytics;
import com.college.academic.model.AcademicResult;
import com.college.academic.model.ClassOverview;
import java.util.*;

public final class AnalyticsService {
    public ClassOverview overview(List<AcademicResult> results,double supportThreshold) {
        int passed=0,failed=0,incomplete=0,atRisk=0,complete=0;double pct=0;
        for(AcademicResult r:results) {
            if(r.status().equals("INCOMPLETE")) incomplete++;
            else { complete++;pct+=r.percentage();if(r.status().equals("PASS"))passed++;else failed++;if(r.percentage()<supportThreshold)atRisk++; }
        }
        return new ClassOverview(results.size(),passed,failed,incomplete,atRisk,complete==0?0:pct/complete);
    }
    public List<SubjectAnalytics> bySubject(List<MarksRecord> records) {
        Map<String,List<MarksRecord>> groups=new TreeMap<>();
        for(MarksRecord r:records) groups.computeIfAbsent(r.subjectCode(),k->new ArrayList<>()).add(r);
        List<SubjectAnalytics> out=new ArrayList<>();
        for(List<MarksRecord> rows:groups.values()) {
            double total=0;long high=Long.MIN_VALUE,low=Long.MAX_VALUE;int passed=0;
            for(MarksRecord r:rows){long n=r.total();total+=n;high=Math.max(high,n);low=Math.min(low,n);if(r.passed())passed++;}
            MarksRecord first=rows.get(0);
            out.add(new SubjectAnalytics(first.subjectCode(),first.subjectName(),rows.size(),(double)total/rows.size(),high,low,100.0*passed/rows.size()));
        }
        return out;
    }
}
