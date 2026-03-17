package com.example.cap.service;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.stream.Stream;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

@Service
public class OutputStorageService {

  private static final Logger log = LoggerFactory.getLogger(OutputStorageService.class);

  private static final Map<String, int[]> DIMENSIONS = Map.of(
      "1:1", new int[]{1024, 1024},
      "9:16", new int[]{576, 1024},
      "16:9", new int[]{1024, 576}
  );

  private final Path outputRoot;

  public OutputStorageService(@Value("${app.outputs-dir}") String outputsDir) {
    this.outputRoot = Path.of(outputsDir).toAbsolutePath().normalize();
  }

  public Map<String, int[]> getDimensions() {
    return DIMENSIONS;
  }

  public Path getOutputRoot() {
    return outputRoot;
  }

  public Map<String, List<String>> scanExistingOutputs() {
    Map<String, List<String>> existing = new HashMap<>();
    if (!Files.isDirectory(outputRoot)) return existing;

    try (Stream<Path> dirs = Files.list(outputRoot)) {
      dirs.filter(Files::isDirectory).forEach(dir -> {
        String slug = dir.getFileName().toString();
        List<String> ratios = new ArrayList<>();
        for (String ratio : DIMENSIONS.keySet()) {
          String filename = ratio.replace(":", "x") + ".png";
          if (Files.exists(dir.resolve(filename))) {
            ratios.add(ratio);
          }
        }
        if (!ratios.isEmpty()) {
          existing.put(slug, ratios);
        }
      });
    } catch (IOException e) {
      log.warn("Could not scan outputs directory", e);
    }
    return existing;
  }

  public Path ensureProductDir(String productName) throws IOException {
    Files.createDirectories(outputRoot);
    String slug = sanitizeName(productName);
    Path productDir = outputRoot.resolve(slug);
    Files.createDirectories(productDir);
    return productDir;
  }

  public String sanitizeName(String name) {
    if (name == null) return "product";
    return name.replaceAll("[^a-zA-Z0-9]", "_").toLowerCase(Locale.ROOT);
  }

  public void saveImage(Path dest, byte[] png) throws IOException {
    Files.write(dest, png);
  }

  public byte[] readFile(Path path) throws IOException {
    return Files.readAllBytes(path);
  }

  public boolean exists(Path path) {
    return Files.exists(path);
  }

  public String buildOutputUrl(String slug, String filename) {
    return "/outputs/" + slug + "/" + filename + "?t=" + System.currentTimeMillis();
  }
}
