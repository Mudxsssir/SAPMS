package com.college.academic.model;

public record MarksRecord(int studentId, String usn, String studentName, Department department, int semester, int subjectId,
                          String subjectCode, String subjectName, int internalMarks, int externalMarks,
                          int maxInternal, int maxExternal, int passInternal, int passExternal,
                          int expectedSubjects) {
    public long total() { return (long) internalMarks + externalMarks; }
    public boolean passed() { return internalMarks >= passInternal && externalMarks >= passExternal; }
}
