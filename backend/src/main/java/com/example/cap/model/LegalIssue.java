package com.example.cap.model;

public record LegalIssue(
    String severity,
    String category,
    String description,
    String matchedText
) {

  public static final String SEVERITY_ERROR = "error";
  public static final String SEVERITY_WARNING = "warning";

  public static final String CAT_PROHIBITED_WORD = "prohibited_word";
  public static final String CAT_MISLEADING_CLAIM = "misleading_claim";
  public static final String CAT_EXCESSIVE_CAPS = "excessive_caps";
  public static final String CAT_CONTACT_INFO = "contact_info";
  public static final String CAT_PROFANITY = "profanity";
  public static final String CAT_REGULATORY = "regulatory";
  public static final String CAT_UNSUBSTANTIATED = "unsubstantiated";

  public static LegalIssue error(String category, String description, String matchedText) {
    return new LegalIssue(SEVERITY_ERROR, category, description, matchedText);
  }

  public static LegalIssue warning(String category, String description, String matchedText) {
    return new LegalIssue(SEVERITY_WARNING, category, description, matchedText);
  }
}
