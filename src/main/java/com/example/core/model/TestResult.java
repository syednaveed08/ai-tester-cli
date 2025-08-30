package com.example.core.model;

public record TestResult(String name, TestCaseKind kind, boolean passed, String details, long millis) {}
