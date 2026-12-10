package com.college.academic.model;

public record SubjectAnalytics(String subjectCode, String subjectName, int students,
                               double average, long highest, long lowest, double passPercentage) {}
