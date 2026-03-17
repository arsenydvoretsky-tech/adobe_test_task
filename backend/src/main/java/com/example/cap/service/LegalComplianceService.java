package com.example.cap.service;

import com.example.cap.model.LegalCheckResult;
import com.example.cap.model.LegalIssue;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Set;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;

@Service
public class LegalComplianceService {

  private static final Logger log = LoggerFactory.getLogger(LegalComplianceService.class);

  private static final Set<String> PROFANITY_LIST = Set.of(
      "fuck", "shit", "damn", "ass", "bastard", "bitch", "crap",
      "dick", "piss", "slut", "whore", "cunt", "fag"
  );

  private static final Set<String> REGULATORY_HEALTH_TERMS = Set.of(
      "cure", "cures", "heals", "healing", "treats", "treatment",
      "clinically proven", "doctor recommended", "fda approved",
      "medically proven", "prescription strength", "diagnostic",
      "prevents disease", "miracle cure", "anti-aging"
  );

  private static final Set<String> REGULATORY_FINANCE_TERMS = Set.of(
      "guaranteed returns", "risk-free investment", "get rich quick",
      "double your money", "no-risk", "guaranteed profit",
      "guaranteed income", "financial freedom guaranteed"
  );

  private static final List<String> MISLEADING_CLAIM_PHRASES = List.of(
      "100% effective", "100% guaranteed", "100% safe",
      "no side effects", "risk free", "risk-free",
      "guaranteed results", "instant results", "permanent results",
      "miracle", "miraculous", "magic",
      "secret formula", "secret ingredient",
      "act now", "limited time only", "once in a lifetime",
      "as seen on tv", "celebrity endorsed",
      "lose weight fast", "get rich quick",
      "scientifically proven", "clinically tested"
  );

  private static final Set<String> UNSUBSTANTIATED_SUPERLATIVES = Set.of(
      "best", "fastest", "cheapest", "greatest", "strongest",
      "most powerful", "most effective", "most advanced",
      "number one", "#1", "no. 1", "world's best",
      "world's finest", "industry leading", "unmatched",
      "unbeatable", "unrivaled", "superior"
  );

  private static final Pattern EMAIL_PATTERN =
      Pattern.compile("[a-zA-Z0-9._%+\\-]+@[a-zA-Z0-9.\\-]+\\.[a-zA-Z]{2,}");

  private static final Pattern PHONE_PATTERN =
      Pattern.compile("(?:\\+?1[\\s.-]?)?\\(?\\d{3}\\)?[\\s.-]?\\d{3}[\\s.-]?\\d{4}");

  private static final Pattern URL_PATTERN =
      Pattern.compile("https?://[\\w\\-]+(\\.[\\w\\-]+)+(/[^\\s]*)?", Pattern.CASE_INSENSITIVE);

  private static final Pattern CONSECUTIVE_CAPS_PATTERN =
      Pattern.compile("\\b([A-Z]{2,}(?:\\s+[A-Z]{2,}){2,})\\b");

  public String findProhibitedWord(String campaignMessage, List<String> prohibitedWords) {
    if (prohibitedWords == null || prohibitedWords.isEmpty() || campaignMessage == null) {
      return null;
    }
    String lower = campaignMessage.toLowerCase(Locale.ROOT);
    for (String word : prohibitedWords) {
      if (word != null && !word.isBlank() && lower.contains(word.toLowerCase(Locale.ROOT))) {
        return word;
      }
    }
    return null;
  }

  public LegalCheckResult checkAll(String campaignMessage, List<String> prohibitedWords) {
    if (campaignMessage == null || campaignMessage.isBlank()) {
      return LegalCheckResult.clean();
    }

    log.info("Running legal compliance checks on message (length={})", campaignMessage.length());

    List<LegalIssue> issues = new ArrayList<>();

    checkProhibitedWords(campaignMessage, prohibitedWords, issues);
    checkProfanity(campaignMessage, issues);
    checkMisleadingClaims(campaignMessage, issues);
    checkUnsubstantiatedSuperlatives(campaignMessage, issues);
    checkRegulatoryTerms(campaignMessage, issues);
    checkContactInformation(campaignMessage, issues);
    checkExcessiveCaps(campaignMessage, issues);

    boolean passed = issues.stream()
        .noneMatch(i -> LegalIssue.SEVERITY_ERROR.equals(i.severity()));

    long errorCount = issues.stream().filter(i -> LegalIssue.SEVERITY_ERROR.equals(i.severity())).count();
    long warnCount = issues.size() - errorCount;
    if (issues.isEmpty()) {
      log.info("Legal compliance passed: no issues found");
    } else {
      log.warn("Legal compliance {}: {} error(s), {} warning(s)",
          passed ? "passed with warnings" : "FAILED", errorCount, warnCount);
      for (LegalIssue issue : issues) {
        log.warn("  [{}] {}: {}", issue.severity(), issue.category(), issue.description());
      }
    }

    return new LegalCheckResult(passed, issues);
  }

  private void checkProhibitedWords(String message, List<String> prohibitedWords,
      List<LegalIssue> issues) {
    if (prohibitedWords == null || prohibitedWords.isEmpty()) return;

    String lower = message.toLowerCase(Locale.ROOT);
    for (String word : prohibitedWords) {
      if (word != null && !word.isBlank() && lower.contains(word.toLowerCase(Locale.ROOT))) {
        issues.add(LegalIssue.error(
            LegalIssue.CAT_PROHIBITED_WORD,
            "Campaign message contains prohibited word: \"" + word + "\"",
            word));
      }
    }
  }

  private void checkProfanity(String message, List<LegalIssue> issues) {
    String lower = message.toLowerCase(Locale.ROOT);
    for (String word : PROFANITY_LIST) {
      if (containsWholeWord(lower, word)) {
        issues.add(LegalIssue.error(
            LegalIssue.CAT_PROFANITY,
            "Campaign message contains profanity/offensive language",
            word));
      }
    }
  }

  private void checkMisleadingClaims(String message, List<LegalIssue> issues) {
    String lower = message.toLowerCase(Locale.ROOT);
    for (String phrase : MISLEADING_CLAIM_PHRASES) {
      if (lower.contains(phrase.toLowerCase(Locale.ROOT))) {
        issues.add(LegalIssue.warning(
            LegalIssue.CAT_MISLEADING_CLAIM,
            "Potentially misleading claim detected: \"" + phrase
                + "\". Consider adding qualifiers or disclaimers.",
            phrase));
      }
    }
  }

  private void checkUnsubstantiatedSuperlatives(String message, List<LegalIssue> issues) {
    String lower = message.toLowerCase(Locale.ROOT);
    for (String term : UNSUBSTANTIATED_SUPERLATIVES) {
      if (containsWholeWord(lower, term.toLowerCase(Locale.ROOT))) {
        issues.add(LegalIssue.warning(
            LegalIssue.CAT_UNSUBSTANTIATED,
            "Unsubstantiated superlative \"" + term
                + "\" may require supporting evidence or qualification.",
            term));
      }
    }
  }

  private void checkRegulatoryTerms(String message, List<LegalIssue> issues) {
    String lower = message.toLowerCase(Locale.ROOT);

    for (String term : REGULATORY_HEALTH_TERMS) {
      if (lower.contains(term)) {
        issues.add(LegalIssue.warning(
            LegalIssue.CAT_REGULATORY,
            "Health-related claim \"" + term
                + "\" may require regulatory approval or disclaimers.",
            term));
      }
    }

    for (String term : REGULATORY_FINANCE_TERMS) {
      if (lower.contains(term)) {
        issues.add(LegalIssue.warning(
            LegalIssue.CAT_REGULATORY,
            "Financial claim \"" + term
                + "\" may violate advertising regulations.",
            term));
      }
    }
  }

  private void checkContactInformation(String message, List<LegalIssue> issues) {
    Matcher emailMatcher = EMAIL_PATTERN.matcher(message);
    if (emailMatcher.find()) {
      issues.add(LegalIssue.warning(
          LegalIssue.CAT_CONTACT_INFO,
          "Email address detected in campaign message. Verify this is intended for public display.",
          emailMatcher.group()));
    }

    Matcher phoneMatcher = PHONE_PATTERN.matcher(message);
    if (phoneMatcher.find()) {
      issues.add(LegalIssue.warning(
          LegalIssue.CAT_CONTACT_INFO,
          "Phone number detected in campaign message. Verify this is intended for public display.",
          phoneMatcher.group()));
    }

    Matcher urlMatcher = URL_PATTERN.matcher(message);
    if (urlMatcher.find()) {
      issues.add(LegalIssue.warning(
          LegalIssue.CAT_CONTACT_INFO,
          "URL detected in campaign message. Verify this is intended for public display.",
          urlMatcher.group()));
    }
  }

  private void checkExcessiveCaps(String message, List<LegalIssue> issues) {
    Matcher capsMatcher = CONSECUTIVE_CAPS_PATTERN.matcher(message);
    if (capsMatcher.find()) {
      issues.add(LegalIssue.warning(
          LegalIssue.CAT_EXCESSIVE_CAPS,
          "Excessive capitalization detected. ALL-CAPS text may be perceived as aggressive or misleading.",
          capsMatcher.group()));
    }

    String[] words = message.split("\\s+");
    if (words.length >= 4) {
      long capsWords = 0;
      for (String w : words) {
        if (w.length() >= 2 && w.equals(w.toUpperCase(Locale.ROOT)) && w.chars().anyMatch(Character::isLetter)) {
          capsWords++;
        }
      }
      double capsRatio = (double) capsWords / words.length;
      if (capsRatio > 0.5) {
        issues.add(LegalIssue.warning(
            LegalIssue.CAT_EXCESSIVE_CAPS,
            "More than 50% of words are in ALL CAPS. This may violate advertising standards.",
            capsWords + " of " + words.length + " words"));
      }
    }
  }

  private static boolean containsWholeWord(String text, String word) {
    int idx = text.indexOf(word);
    while (idx >= 0) {
      boolean startOk = idx == 0 || !Character.isLetterOrDigit(text.charAt(idx - 1));
      int end = idx + word.length();
      boolean endOk = end >= text.length() || !Character.isLetterOrDigit(text.charAt(end));
      if (startOk && endOk) return true;
      idx = text.indexOf(word, idx + 1);
    }
    return false;
  }
}
