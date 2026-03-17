package com.example.cap.service;

import com.example.cap.model.ComplianceResult;
import java.awt.Color;
import java.awt.image.BufferedImage;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;

@Service
public class BrandComplianceService {

  private static final Logger log = LoggerFactory.getLogger(BrandComplianceService.class);

  private static final double COLOR_DISTANCE_THRESHOLD = 80.0;
  private static final double COVERAGE_PASS_THRESHOLD = 0.03;
  private static final int SAMPLE_STEP = 4;

  public ComplianceResult check(BufferedImage img, List<String> brandColors, boolean logoPresent) {
    Map<String, Double> colorCoverage = new LinkedHashMap<>();
    boolean colorsPassed = false;

    if (brandColors != null && !brandColors.isEmpty()) {
      int w = img.getWidth();
      int h = img.getHeight();
      int totalSampled = 0;
      Map<String, Integer> hits = new LinkedHashMap<>();

      for (String hex : brandColors) {
        hits.put(hex, 0);
      }

      int[] brandRgb = new int[brandColors.size() * 3];
      for (int i = 0; i < brandColors.size(); i++) {
        Color c = parseHex(brandColors.get(i));
        brandRgb[i * 3] = c.getRed();
        brandRgb[i * 3 + 1] = c.getGreen();
        brandRgb[i * 3 + 2] = c.getBlue();
      }

      for (int y = 0; y < h; y += SAMPLE_STEP) {
        for (int x = 0; x < w; x += SAMPLE_STEP) {
          int rgb = img.getRGB(x, y);
          int pr = (rgb >> 16) & 0xFF;
          int pg = (rgb >> 8) & 0xFF;
          int pb = rgb & 0xFF;
          totalSampled++;

          for (int i = 0; i < brandColors.size(); i++) {
            double dist = colorDistance(pr, pg, pb, brandRgb[i * 3], brandRgb[i * 3 + 1], brandRgb[i * 3 + 2]);
            if (dist < COLOR_DISTANCE_THRESHOLD) {
              hits.merge(brandColors.get(i), 1, Integer::sum);
            }
          }
        }
      }

      for (String hex : brandColors) {
        double pct = totalSampled > 0 ? (double) hits.get(hex) / totalSampled : 0.0;
        colorCoverage.put(hex, Math.round(pct * 1000.0) / 10.0);
        if (pct >= COVERAGE_PASS_THRESHOLD) {
          colorsPassed = true;
        }
      }
    }

    log.info("Brand compliance: logoPresent={}, colorsPassed={}, coverage={}",
        logoPresent, colorsPassed, colorCoverage);
    return new ComplianceResult(logoPresent, colorCoverage, colorsPassed, null);
  }

  private static double colorDistance(int r1, int g1, int b1, int r2, int g2, int b2) {
    int dr = r1 - r2;
    int dg = g1 - g2;
    int db = b1 - b2;
    return Math.sqrt(dr * dr + dg * dg + db * db);
  }

  private static Color parseHex(String hex) {
    String h = hex.startsWith("#") ? hex.substring(1) : hex;
    return new Color(Integer.parseInt(h, 16));
  }
}
