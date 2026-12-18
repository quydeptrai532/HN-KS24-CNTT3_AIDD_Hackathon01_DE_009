package com.stockroom.controller;

import com.stockroom.service.IssueRequestService;
import java.util.Map;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api")
public class HealthController {
  private final IssueRequestService issueRequestService;

  public HealthController(IssueRequestService issueRequestService) {
    this.issueRequestService = issueRequestService;
  }

  @GetMapping("/health")
  public Map<String, Object> health() {
    return Map.of("ok", true, "today", issueRequestService.getToday().toString());
  }
}
