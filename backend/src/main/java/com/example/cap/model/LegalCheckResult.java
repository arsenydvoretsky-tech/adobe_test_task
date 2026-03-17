package com.example.cap.model;

import java.util.List;

public record LegalCheckResult(
    boolean passed,
    List<LegalIssue> issues
) {

  public static LegalCheckResult clean() {
    return new LegalCheckResult(true, List.of());
  }

  public boolean hasErrors() {
    return issues.stream().anyMatch(i -> LegalIssue.SEVERITY_ERROR.equals(i.severity()));
  }

  public boolean hasWarnings() {
    return issues.stream().anyMatch(i -> LegalIssue.SEVERITY_WARNING.equals(i.severity()));
  }

  public List<LegalIssue> errors() {
    return issues.stream()
        .filter(i -> LegalIssue.SEVERITY_ERROR.equals(i.severity()))
        .toList();
  }

  public List<LegalIssue> warnings() {
    return issues.stream()
        .filter(i -> LegalIssue.SEVERITY_WARNING.equals(i.severity()))
        .toList();
  }
}
