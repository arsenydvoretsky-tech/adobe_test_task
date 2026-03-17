package com.example.cap.web;

import com.example.cap.model.LegalCheckResult;
import com.example.cap.model.PipelineRequest;
import com.example.cap.model.PipelineResponse;
import com.example.cap.model.ProductResult;
import com.example.cap.service.LegalComplianceService;
import com.example.cap.service.OutputStorageService;
import com.example.cap.service.PipelineService;
import jakarta.servlet.http.HttpServletRequest;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;

@RestController
public class ApiController {

  private static final Logger log = LoggerFactory.getLogger(ApiController.class);

  private final PipelineService pipelineService;
  private final PipelineRequestMapper requestMapper;
  private final LegalComplianceService legalService;
  private final OutputStorageService storageService;

  public ApiController(
      PipelineService pipelineService,
      PipelineRequestMapper requestMapper,
      LegalComplianceService legalService,
      OutputStorageService storageService
  ) {
    this.pipelineService = pipelineService;
    this.requestMapper = requestMapper;
    this.legalService = legalService;
    this.storageService = storageService;
  }

  @GetMapping("/api/models")
  public Map<String, Object> models() {
    return Map.of("models", List.of(
        Map.of("id", "black-forest-labs/FLUX.1-schnell", "name", "FLUX.1 Schnell (fast)"),
        Map.of("id", "black-forest-labs/FLUX.1-dev", "name", "FLUX.1 Dev (high quality)"),
        Map.of("id", "stabilityai/stable-diffusion-xl-base-1.0", "name", "Stable Diffusion XL"),
        Map.of("id", "ByteDance/SDXL-Lightning", "name", "SDXL Lightning (fast)"),
        Map.of("id", "ByteDance/Hyper-SD", "name", "Hyper-SD")
    ));
  }

  @GetMapping("/api/existing-outputs")
  public Map<String, Object> existingOutputs() {
    return Map.of("existing", storageService.scanExistingOutputs());
  }

  @PostMapping(value = "/api/pipeline", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
  public ResponseEntity<?> pipeline(
      @RequestParam("brief") String briefJson,
      @RequestParam(value = "model", required = false) String modelOverride,
      @RequestParam(value = "generatedImages", required = false) String generatedImagesRaw,
      @RequestParam(value = "regenerate", required = false) String regenerateRaw,
      @RequestParam(value = "logo", required = false) MultipartFile logoFile,
      HttpServletRequest request
  ) {
    try {
      PipelineRequest req = requestMapper.map(
          briefJson, modelOverride, generatedImagesRaw, regenerateRaw, logoFile, request);

      String campaignName = req.brief().campaignName() != null ? req.brief().campaignName() : "unnamed";
      int productCount = req.brief().products() != null ? req.brief().products().size() : 0;
      log.info("Pipeline request received: campaign=\"{}\", products={}, hasLogo={}, model={}",
          campaignName, productCount, logoFile != null && !logoFile.isEmpty(),
          modelOverride != null ? modelOverride : "default");

      LegalCheckResult legalCheck = legalService.checkAll(
          req.brief().campaignMessage(),
          req.brief().prohibitedWords());

      int errorCount = legalCheck.errors().size();
      int warningCount = legalCheck.warnings().size();
      log.info("Legal compliance check complete: passed={}, errors={}, warnings={}",
          legalCheck.passed(), errorCount, warningCount);

      if (legalCheck.hasErrors()) {
        String errorSummary = legalCheck.errors().stream()
            .map(i -> i.description())
            .collect(Collectors.joining("; "));
        log.warn("Pipeline blocked by legal errors: {}", errorSummary);
        return ResponseEntity.badRequest()
            .body(Map.of("error", errorSummary, "legalCheck", legalCheck));
      }

      long startMs = System.currentTimeMillis();
      List<ProductResult> results = pipelineService.execute(req, legalCheck);
      long elapsedMs = System.currentTimeMillis() - startMs;

      log.info("Pipeline completed successfully: {} product(s) processed in {}ms", results.size(), elapsedMs);
      for (ProductResult pr : results) {
        var c = pr.compliance();
        log.info("  Product \"{}\": images={}, logoPresent={}, colorsPassed={}, legalPassed={}",
            pr.product(), pr.images().size(),
            c != null && c.logoPresent(),
            c != null && c.colorsPassed(),
            c != null && c.legalCheck() != null && c.legalCheck().passed());
      }

      return ResponseEntity.ok(PipelineResponse.ok(results, legalCheck));
    } catch (Exception e) {
      log.error("Pipeline failed with exception: {}", e.getMessage(), e);
      String msg = e.getMessage() != null ? e.getMessage() : "Internal server error";
      return ResponseEntity.status(500).body(Map.of("error", msg));
    }
  }
}
