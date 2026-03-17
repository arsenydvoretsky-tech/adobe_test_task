package com.example.cap.service;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Base64;
import java.util.HashMap;
import java.util.Map;
import java.util.concurrent.ThreadLocalRandom;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Service;
import org.springframework.web.reactive.function.client.WebClient;
import org.springframework.web.reactive.function.client.WebClientResponseException;

@Service
public class HuggingFaceImageService {

  private static final Logger log = LoggerFactory.getLogger(HuggingFaceImageService.class);

  private final WebClient webClient;
  private final ObjectMapper objectMapper;
  private final String apiBase;
  private final String token;
  private final String defaultModel;

  public HuggingFaceImageService(
      ObjectMapper objectMapper,
      @Value("${app.hf.api-base}") String apiBase,
      @Value("${app.hf.token}") String token,
      @Value("${app.hf.model}") String defaultModel
  ) {
    this.objectMapper = objectMapper;
    this.apiBase = apiBase;
    Map<String, String> envFile = readDotenvFallback();
    String resolvedToken = (token != null && !token.isBlank()) ? token : envFile.getOrDefault("HF_TOKEN", "");
    String resolvedModel = (defaultModel != null && !defaultModel.isBlank()) ? defaultModel : envFile.getOrDefault("HF_MODEL", "");

    this.token = resolvedToken;
    this.defaultModel = (resolvedModel != null && !resolvedModel.isBlank())
        ? resolvedModel
        : "black-forest-labs/FLUX.1-schnell";
    this.webClient = WebClient.builder().build();
  }

  public String getDefaultModel() {
    return defaultModel;
  }

  public String generateBase64Png(String prompt, int width, int height, String modelOverride) {
    if (token == null || token.isBlank()) {
      throw new IllegalStateException(
          "HF_TOKEN is required. Put it in ../.env (project root) or export HF_TOKEN. Get one free at https://huggingface.co/settings/tokens"
      );
    }

    String model = (modelOverride != null && !modelOverride.isBlank()) ? modelOverride : defaultModel;
    String url = apiBase + "/" + model;
    int seed = ThreadLocalRandom.current().nextInt(1, Integer.MAX_VALUE);

    log.info("Requesting image from HuggingFace: model={}, size={}x{}, seed={}", model, width, height, seed);
    log.debug("Prompt: {}", prompt);

    Map<String, Object> body = Map.of(
        "inputs", prompt,
        "parameters", Map.of(
            "width", width,
            "height", height,
            "num_inference_steps", 4,
            "seed", seed
        )
    );

    long startMs = System.currentTimeMillis();
    try {
      ResponseEntity<byte[]> resp = webClient
          .post()
          .uri(url)
          .header(HttpHeaders.AUTHORIZATION, "Bearer " + token)
          .contentType(MediaType.APPLICATION_JSON)
          .accept(MediaType.ALL)
          .bodyValue(body)
          .retrieve()
          .toEntity(byte[].class)
          .block();

      if (resp == null || resp.getBody() == null) {
        throw new IllegalStateException("HuggingFace returned empty response");
      }

      MediaType ct = resp.getHeaders().getContentType();
      String contentType = ct != null ? ct.toString() : "";

      long elapsedMs = System.currentTimeMillis() - startMs;

      if (contentType.startsWith("image/")) {
        log.info("HuggingFace returned image ({} bytes) in {}ms", resp.getBody().length, elapsedMs);
        return Base64.getEncoder().encodeToString(resp.getBody());
      }

      JsonNode node = objectMapper.readTree(resp.getBody());
      if (node.hasNonNull("image")) {
        log.info("HuggingFace returned base64 image in {}ms", elapsedMs);
        return node.get("image").asText();
      }
      if (node.isArray() && node.size() > 0 && node.get(0).hasNonNull("image")) {
        log.info("HuggingFace returned base64 image array in {}ms", elapsedMs);
        return node.get(0).get("image").asText();
      }

      throw new IllegalStateException("HuggingFace returned unexpected response format");
    } catch (WebClientResponseException e) {
      long elapsedMs = System.currentTimeMillis() - startMs;
      String errBody = e.getResponseBodyAsString();
      String message = "HuggingFace API error (" + e.getStatusCode().value() + ")";
      try {
        JsonNode parsed = objectMapper.readTree(errBody);
        if (parsed.hasNonNull("error")) message = parsed.get("error").asText();
        else if (parsed.hasNonNull("message")) message = parsed.get("message").asText();
      } catch (Exception ignore) {
        if (errBody != null && !errBody.isBlank()) {
          message = message + ": " + errBody.substring(0, Math.min(200, errBody.length()));
        }
      }
      log.error("HuggingFace API error after {}ms: {}", elapsedMs, message);
      throw new IllegalStateException(message);
    } catch (Exception e) {
      if (e instanceof RuntimeException re) throw re;
      throw new RuntimeException(e);
    }
  }

  private Map<String, String> readDotenvFallback() {
    Map<String, String> out = new HashMap<>();
    for (Path p : new Path[]{Path.of(".env"), Path.of("../.env")}) {
      try {
        if (!Files.exists(p)) continue;
        for (String line : Files.readAllLines(p, StandardCharsets.UTF_8)) {
          String trimmed = line.trim();
          if (trimmed.isEmpty() || trimmed.startsWith("#")) continue;
          int idx = trimmed.indexOf('=');
          if (idx <= 0) continue;
          String key = trimmed.substring(0, idx).trim();
          String value = trimmed.substring(idx + 1).trim();
          if ((value.startsWith("\"") && value.endsWith("\"")) || (value.startsWith("'") && value.endsWith("'"))) {
            value = value.substring(1, value.length() - 1);
          }
          if (!key.isBlank() && !value.isBlank() && !out.containsKey(key)) {
            out.put(key, value);
          }
        }
      } catch (IOException ignore) {}
    }
    return out;
  }
}

