package com.example.cap.web;

import com.example.cap.model.CampaignBrief;
import com.example.cap.model.PipelineRequest;
import com.example.cap.service.ImageComposer;
import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import jakarta.servlet.http.HttpServletRequest;
import java.awt.image.BufferedImage;
import java.io.IOException;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;
import org.springframework.web.multipart.MultipartFile;
import org.springframework.web.multipart.MultipartHttpServletRequest;

@Component
public class PipelineRequestMapper {

  private static final Logger log = LoggerFactory.getLogger(PipelineRequestMapper.class);

  private final ObjectMapper objectMapper;
  private final ImageComposer imageComposer;

  public PipelineRequestMapper(ObjectMapper objectMapper, ImageComposer imageComposer) {
    this.objectMapper = objectMapper;
    this.imageComposer = imageComposer;
  }

  public PipelineRequest map(
      String briefJson,
      String modelOverride,
      String generatedImagesRaw,
      String regenerateRaw,
      MultipartFile logoFile,
      HttpServletRequest request
  ) throws IOException {
    CampaignBrief brief = objectMapper.readValue(briefJson, CampaignBrief.class);

    BufferedImage logoImage = null;
    if (logoFile != null && !logoFile.isEmpty()) {
      logoImage = imageComposer.readImage(logoFile.getBytes());
    }

    return new PipelineRequest(
        brief,
        modelOverride,
        parseJson(generatedImagesRaw, new TypeReference<>() {}, Map.of()),
        new HashSet<>(parseJson(regenerateRaw, new TypeReference<>() {}, List.of())),
        extractAssets(request),
        logoImage
    );
  }

  private Map<String, byte[]> extractAssets(HttpServletRequest request) {
    Map<String, byte[]> assets = new HashMap<>();
    if (request instanceof MultipartHttpServletRequest multipart) {
      multipart.getFileMap().forEach((fieldName, file) -> {
        if (fieldName.startsWith("asset_") && file != null && !file.isEmpty()) {
          try {
            assets.put(fieldName.substring("asset_".length()), file.getBytes());
          } catch (Exception e) {
            log.warn("Failed to read asset: {}", fieldName, e);
          }
        }
      });
    }
    return assets;
  }

  private <T> T parseJson(String raw, TypeReference<T> type, T fallback) {
    if (raw == null || raw.isBlank()) return fallback;
    try {
      return objectMapper.readValue(raw, type);
    } catch (Exception e) {
      return fallback;
    }
  }
}
