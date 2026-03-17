package com.example.cap.model;

import java.util.List;

public record PipelineResponse(
    boolean success,
    List<ProductResult> results,
    String error,
    LegalCheckResult legalCheck
) {
  public static PipelineResponse ok(List<ProductResult> results, LegalCheckResult legalCheck) {
    return new PipelineResponse(true, results, null, legalCheck);
  }

  public static PipelineResponse error(String message) {
    return new PipelineResponse(false, List.of(), message, null);
  }
}

