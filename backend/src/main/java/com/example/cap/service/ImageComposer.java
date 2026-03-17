package com.example.cap.service;

import java.awt.AlphaComposite;
import java.awt.Color;
import java.awt.Font;
import java.awt.FontMetrics;
import java.awt.GradientPaint;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.image.BufferedImage;
import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.util.ArrayList;
import java.util.List;
import javax.imageio.ImageIO;
import org.springframework.stereotype.Service;

@Service
public class ImageComposer {
  public BufferedImage readImage(byte[] bytes) throws IOException {
    BufferedImage img = ImageIO.read(new ByteArrayInputStream(bytes));
    if (img == null) {
      throw new IOException("Unsupported image format");
    }
    if (img.getType() == BufferedImage.TYPE_CUSTOM) {
      BufferedImage copy = new BufferedImage(img.getWidth(), img.getHeight(), BufferedImage.TYPE_INT_ARGB);
      Graphics2D g = copy.createGraphics();
      g.drawImage(img, 0, 0, null);
      g.dispose();
      return copy;
    }
    return img;
  }

  public byte[] writePng(BufferedImage img) throws IOException {
    ByteArrayOutputStream out = new ByteArrayOutputStream();
    ImageIO.write(img, "png", out);
    return out.toByteArray();
  }

  public BufferedImage resizeCover(BufferedImage src, int targetW, int targetH) {
    int sw = src.getWidth();
    int sh = src.getHeight();
    double scale = Math.max(targetW / (double) sw, targetH / (double) sh);
    int scaledW = (int) Math.ceil(sw * scale);
    int scaledH = (int) Math.ceil(sh * scale);

    BufferedImage scaled = new BufferedImage(scaledW, scaledH, BufferedImage.TYPE_INT_ARGB);
    Graphics2D g = scaled.createGraphics();
    g.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_BICUBIC);
    g.setRenderingHint(RenderingHints.KEY_RENDERING, RenderingHints.VALUE_RENDER_QUALITY);
    g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
    g.drawImage(src, 0, 0, scaledW, scaledH, null);
    g.dispose();

    int x = Math.max(0, (scaledW - targetW) / 2);
    int y = Math.max(0, (scaledH - targetH) / 2);
    BufferedImage cropped = new BufferedImage(targetW, targetH, BufferedImage.TYPE_INT_ARGB);
    Graphics2D g2 = cropped.createGraphics();
    g2.drawImage(scaled, -x, -y, null);
    g2.dispose();
    return cropped;
  }

  public BufferedImage overlayLogo(BufferedImage img, BufferedImage logo) {
    int w = img.getWidth();
    int h = img.getHeight();
    BufferedImage out = new BufferedImage(w, h, BufferedImage.TYPE_INT_ARGB);
    Graphics2D g = out.createGraphics();
    g.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_BICUBIC);
    g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
    g.drawImage(img, 0, 0, null);

    int logoTargetW = (int) (w * 0.12);
    double scale = logoTargetW / (double) logo.getWidth();
    int logoTargetH = (int) (logo.getHeight() * scale);

    int padding = (int) (w * 0.02);
    int x = w - logoTargetW - padding;
    int y = padding;

    g.setComposite(AlphaComposite.SrcOver.derive(0.85f));
    g.drawImage(logo, x, y, logoTargetW, logoTargetH, null);
    g.dispose();
    return out;
  }

  public BufferedImage overlayText(BufferedImage img, String text) {
    if (text == null || text.isBlank()) return img;

    int w = img.getWidth();
    int h = img.getHeight();
    BufferedImage out = new BufferedImage(w, h, BufferedImage.TYPE_INT_ARGB);
    Graphics2D g = out.createGraphics();
    g.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
    g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
    g.setRenderingHint(RenderingHints.KEY_RENDERING, RenderingHints.VALUE_RENDER_QUALITY);
    g.drawImage(img, 0, 0, null);

    int sidePadding = (int) (w * 0.06);
    int maxTextWidth = w - sidePadding * 2;
    int fontSize = Math.max(24, Math.round(w * 0.046f));
    Font font = new Font("SansSerif", Font.BOLD, fontSize);
    g.setFont(font);
    FontMetrics fm = g.getFontMetrics();

    List<String> lines = wrapText(text.trim(), fm, maxTextWidth);

    int lineHeight = fm.getHeight();
    int lineSpacing = (int) (lineHeight * 0.15);
    int textBlockHeight = lines.size() * lineHeight + (lines.size() - 1) * lineSpacing;
    int verticalPadding = (int) (lineHeight * 0.8);
    int barH = textBlockHeight + verticalPadding * 2;
    int gradientH = barH + (int) (barH * 0.6);

    Color transparent = new Color(0, 0, 0, 0);
    Color darkBottom = new Color(0, 0, 0, 180);
    GradientPaint gradient = new GradientPaint(
        0, h - gradientH, transparent,
        0, h, darkBottom);
    g.setComposite(AlphaComposite.SrcOver);
    g.setPaint(gradient);
    g.fillRect(0, h - gradientH, w, gradientH);

    int baseY = h - barH + verticalPadding + fm.getAscent();
    for (int i = 0; i < lines.size(); i++) {
      String line = lines.get(i);
      int lineW = fm.stringWidth(line);
      int x = (w - lineW) / 2;
      int y = baseY + i * (lineHeight + lineSpacing);

      g.setComposite(AlphaComposite.SrcOver.derive(0.5f));
      g.setColor(Color.BLACK);
      g.drawString(line, x + 2, y + 2);

      g.setComposite(AlphaComposite.SrcOver);
      g.setColor(Color.WHITE);
      g.drawString(line, x, y);
    }

    g.dispose();
    return out;
  }

  private List<String> wrapText(String text, FontMetrics fm, int maxWidth) {
    List<String> lines = new ArrayList<>();
    String[] words = text.split("\\s+");
    StringBuilder current = new StringBuilder();

    for (String word : words) {
      if (current.isEmpty()) {
        current.append(word);
        continue;
      }
      String candidate = current + " " + word;
      if (fm.stringWidth(candidate) <= maxWidth) {
        current.append(' ').append(word);
      } else {
        lines.add(current.toString());
        current = new StringBuilder(word);
      }
    }
    if (!current.isEmpty()) {
      lines.add(current.toString());
    }
    if (lines.isEmpty()) {
      lines.add(text);
    }
    return lines;
  }
}

