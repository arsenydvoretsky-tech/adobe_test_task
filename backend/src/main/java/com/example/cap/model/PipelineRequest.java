package com.example.cap.model;

import java.awt.image.BufferedImage;
import java.util.Map;
import java.util.Set;

public record PipelineRequest(
    CampaignBrief brief,
    String modelOverride,
    Map<String, Map<String, String>> generatedImages,
    Set<String> regenerateIds,
    Map<String, byte[]> assetsByProductId,
    BufferedImage logoImage
) {}
