package com.example.cap.service;

import com.example.cap.model.CampaignBrief;
import com.example.cap.model.ComplianceResult;
import com.example.cap.model.LegalCheckResult;
import com.example.cap.model.OutputImage;
import com.example.cap.model.PipelineRequest;
import com.example.cap.model.ProductResult;
import com.example.cap.model.Product;
import java.awt.image.BufferedImage;
import java.io.IOException;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Base64;
import java.util.List;
import java.util.Map;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;

@Service
public class PipelineService {

  private static final Logger log = LoggerFactory.getLogger(PipelineService.class);

  private final HuggingFaceImageService hf;
  private final ImageComposer imageComposer;
  private final BrandComplianceService complianceService;
  private final OutputStorageService storage;
  private final PromptBuilder promptBuilder;

  public PipelineService(
      HuggingFaceImageService hf,
      ImageComposer imageComposer,
      BrandComplianceService complianceService,
      OutputStorageService storage,
      PromptBuilder promptBuilder
  ) {
    this.hf = hf;
    this.imageComposer = imageComposer;
    this.complianceService = complianceService;
    this.storage = storage;
    this.promptBuilder = promptBuilder;
  }

  public List<ProductResult> execute(PipelineRequest req, LegalCheckResult legalCheck) throws IOException {
    CampaignBrief brief = req.brief();
    List<Product> products = brief.products() == null ? List.of() : brief.products();
    String campaignMessage = brief.campaignMessage() == null ? "" : brief.campaignMessage();
    List<String> brandColors = brief.brandColors() == null ? List.of() : brief.brandColors();
    boolean hasLogo = req.logoImage() != null;

    log.info("Starting pipeline execution: {} product(s), brandColors={}, hasLogo={}, message=\"{}\"",
        products.size(), brandColors, hasLogo,
        campaignMessage.length() > 80 ? campaignMessage.substring(0, 80) + "…" : campaignMessage);

    List<ProductResult> results = new ArrayList<>();

    for (int i = 0; i < products.size(); i++) {
      Product product = products.get(i);
      if (product == null) continue;
      log.info("Processing product {}/{}: \"{}\" (id={})",
          i + 1, products.size(), product.name(), product.id());
      long productStart = System.currentTimeMillis();
      ProductResult result = processProduct(product, req, campaignMessage, brandColors, hasLogo, legalCheck);
      long productMs = System.currentTimeMillis() - productStart;
      log.info("Product \"{}\" completed in {}ms: {} image(s) generated", product.name(), productMs, result.images().size());
      results.add(result);
    }

    log.info("Pipeline execution finished: {} product result(s) produced", results.size());
    return results;
  }

  private ProductResult processProduct(
      Product product, PipelineRequest req,
      String campaignMessage, List<String> brandColors, boolean hasLogo,
      LegalCheckResult legalCheck
  ) throws IOException {
    String productName = product.name() == null ? "" : product.name();
    String productId = product.id() == null ? "" : product.id();
    String slug = storage.sanitizeName(productName);
    Path productDir = storage.ensureProductDir(productName);

    byte[] uploadedAsset = req.assetsByProductId().get(productId);
    boolean shouldRegenerate = req.regenerateIds().contains(productId);

    List<OutputImage> outputImages = new ArrayList<>();
    ComplianceResult lastCompliance = null;

    for (Map.Entry<String, int[]> entry : storage.getDimensions().entrySet()) {
      String ratio = entry.getKey();
      int[] dims = entry.getValue();
      int w = dims[0];
      int h = dims[1];
      String filename = ratio.replace(":", "x") + ".png";
      Path outputFile = productDir.resolve(filename);

      BufferedImage finalImg = resolveImage(
          shouldRegenerate, uploadedAsset, outputFile,
          req, productName, ratio, brandColors, w, h, campaignMessage
      );

      if (req.logoImage() != null) {
        finalImg = imageComposer.overlayLogo(finalImg, req.logoImage());
      }

      byte[] png = imageComposer.writePng(finalImg);
      storage.saveImage(outputFile, png);

      lastCompliance = complianceService.check(finalImg, brandColors, hasLogo);
      outputImages.add(new OutputImage(ratio, storage.buildOutputUrl(slug, filename)));
    }

    if (lastCompliance == null) {
      lastCompliance = complianceService.check(
          new BufferedImage(1, 1, BufferedImage.TYPE_INT_ARGB), brandColors, hasLogo);
    }

    ComplianceResult withLegal = new ComplianceResult(
        lastCompliance.logoPresent(),
        lastCompliance.colorCoverage(),
        lastCompliance.colorsPassed(),
        legalCheck);

    return new ProductResult(productName, outputImages, withLegal);
  }

  private BufferedImage resolveImage(
      boolean shouldRegenerate, byte[] uploadedAsset, Path outputFile,
      PipelineRequest req, String productName, String ratio,
      List<String> brandColors, int w, int h, String campaignMessage
  ) throws IOException {
    if (shouldRegenerate) {
      log.info("  [{}] Regenerating image for ratio {} ({}x{})", productName, ratio, w, h);
      return generateCreative(req, productName, ratio, brandColors, w, h, campaignMessage);
    }
    if (uploadedAsset != null && uploadedAsset.length > 0) {
      log.info("  [{}] Using uploaded asset for ratio {} ({}x{})", productName, ratio, w, h);
      return composeCreative(uploadedAsset, w, h, campaignMessage);
    }
    if (storage.exists(outputFile)) {
      log.info("  [{}] Reusing existing output for ratio {}: {}", productName, ratio, outputFile);
      return imageComposer.readImage(storage.readFile(outputFile));
    }
    log.info("  [{}] Generating new image for ratio {} ({}x{})", productName, ratio, w, h);
    return generateCreative(req, productName, ratio, brandColors, w, h, campaignMessage);
  }

  private BufferedImage generateCreative(
      PipelineRequest req, String productName, String ratio,
      List<String> brandColors, int w, int h, String campaignMessage
  ) throws IOException {
    CampaignBrief brief = req.brief();
    String b64 = null;
    if (req.generatedImages().containsKey(productName)) {
      b64 = req.generatedImages().get(productName).get(ratio);
    }
    if (b64 == null || b64.isBlank()) {
      String prompt = promptBuilder.buildWithVariation(
          productName, brief.targetAudience(), brief.targetRegion(), brandColors);
      b64 = hf.generateBase64Png(prompt, w, h, req.modelOverride());
    }
    return composeCreative(Base64.getDecoder().decode(b64), w, h, campaignMessage);
  }

  private BufferedImage composeCreative(byte[] imageBytes, int w, int h, String message) throws IOException {
    var src = imageComposer.readImage(imageBytes);
    var resized = imageComposer.resizeCover(src, w, h);
    return imageComposer.overlayText(resized, message);
  }
}
