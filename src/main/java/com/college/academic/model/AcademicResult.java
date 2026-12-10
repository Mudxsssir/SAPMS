package com.college.academic.model;

public record AcademicResult(String usn, String studentName, Department department, int semester,
                             int subjects, long total, double average, double percentage, String status) {}
