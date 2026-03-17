package com.example.cap.service;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import org.springframework.stereotype.Component;

@Component
public class PromptBuilder {

  public String build(String productName, String targetAudience, String targetRegion, List<String> brandColors) {
    List<String> parts = new ArrayList<>();
    parts.add("A high quality promotional image for a product named \"" + productName + "\".");
    if (targetAudience != null && !targetAudience.isBlank()) {
      parts.add("Target audience: " + targetAudience + ".");
    }
    if (targetRegion != null && !targetRegion.isBlank()) {
      parts.add("Region: " + targetRegion + ".");
    }
    if (brandColors != null && !brandColors.isEmpty()) {
      parts.add("Use brand colors: " + String.join(", ", brandColors) + ".");
    }
    parts.add("Professional photography, studio lighting, clean background.");
    return String.join(" ", parts);
  }

  public String buildWithVariation(String productName, String targetAudience, String targetRegion, List<String> brandColors) {
    return build(productName, targetAudience, targetRegion, brandColors) + " variation " + UUID.randomUUID();
  }
}
