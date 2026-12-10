package com.college.academic.model;

public record Subject(int id, String code, String name, Department department, int semester,
                      int maxInternal, int maxExternal, int passInternal, int passExternal) {}
