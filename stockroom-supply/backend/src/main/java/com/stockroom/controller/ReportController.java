package com.stockroom.controller;

import com.stockroom.service.IssueRequestService;
import java.util.Map;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/reports")
public class ReportController {
  private final IssueRequestService issueRequestService;

  public ReportController(IssueRequestService issueRequestService) {
    this.issueRequestService = issueRequestService;
  }

  @GetMapping("/monthly")
  public Map<String, Object> getMonthlyReport(@RequestParam(required = false) String month) {
    return issueRequestService.getMonthlyReport(month);
  }
}
