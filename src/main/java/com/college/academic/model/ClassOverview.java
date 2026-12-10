package com.college.academic.model;

public record ClassOverview(int studentsWithMarks, int passed, int failed, int incomplete,
                            int needingSupport, double averagePercentage) {}
