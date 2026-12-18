package com.stockroom.controller;

import com.stockroom.dto.CreateIssueRequest;
import com.stockroom.model.IssueRequest;
import com.stockroom.service.IssueRequestService;
import java.util.List;
import java.util.Map;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/requests")
public class IssueRequestController {
  private final IssueRequestService issueRequestService;

  public IssueRequestController(IssueRequestService issueRequestService) {
    this.issueRequestService = issueRequestService;
  }

  @GetMapping
  public Map<String, List<IssueRequest>> listRequests(@RequestParam(required = false) String status) {
    return Map.of("requests", issueRequestService.listRequests(status));
  }

  @PostMapping
  public ResponseEntity<Map<String, IssueRequest>> createRequest(@RequestBody CreateIssueRequest request) {
    IssueRequest created = issueRequestService.createRequest(request);
    return ResponseEntity.status(HttpStatus.CREATED).body(Map.of("request", created));
  }
}
