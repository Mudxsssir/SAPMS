package com.college.academic.service;

import java.util.List;

/** A tabular report model shared by the on-screen preview and CSV export. */
public record ReportPreview(String title, List<String> columns, List<List<String>> rows) {}
