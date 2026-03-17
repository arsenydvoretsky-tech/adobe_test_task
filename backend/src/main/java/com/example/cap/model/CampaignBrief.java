package com.example.cap.model;

import java.util.List;

public record CampaignBrief(
    String campaignName,
    List<Product> products,
    String targetRegion,
    String targetAudience,
    String campaignMessage,
    List<String> brandColors,
    List<String> prohibitedWords
) {}

