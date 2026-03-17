package com.example.cap.model;

import java.util.List;

public record ProductResult(
    String product,
    List<OutputImage> images,
    ComplianceResult compliance
) {}
