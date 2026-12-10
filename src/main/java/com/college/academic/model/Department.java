package com.college.academic.model;

public enum Department {
    CSE, AIML, ECE, MECH;
    public static Department fromText(String value) {
        try { return valueOf(value == null ? "" : value.trim().toUpperCase()); }
        catch (IllegalArgumentException ex) { throw new IllegalArgumentException("Choose a valid department: CSE, AIML, ECE, or MECH.", ex); }
    }
}
