package com.example.cap.config;

import com.example.cap.service.OutputStorageService;
import org.springframework.context.annotation.Configuration;
import org.springframework.web.servlet.config.annotation.ResourceHandlerRegistry;
import org.springframework.web.servlet.config.annotation.WebMvcConfigurer;

@Configuration
public class OutputsStaticConfig implements WebMvcConfigurer {

  private final OutputStorageService storageService;

  public OutputsStaticConfig(OutputStorageService storageService) {
    this.storageService = storageService;
  }

  @Override
  public void addResourceHandlers(ResourceHandlerRegistry registry) {
    String location = storageService.getOutputRoot().toUri().toString();
    registry
        .addResourceHandler("/outputs/**")
        .addResourceLocations(location.endsWith("/") ? location : location + "/");
  }
}
