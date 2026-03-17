package com.example.cap.model;

import java.util.Map;

public record ComplianceResult(
    boolean logoPresent,
    Map<String, Double> colorCoverage,
    boolean colorsPassed,
    LegalCheckResult legalCheck
) {}
