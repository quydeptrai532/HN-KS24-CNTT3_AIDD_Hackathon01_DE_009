package com.stockroom.controller;

import com.stockroom.dto.CreateIssueRequest;
import com.stockroom.dto.IncreaseQuantityRequest;
import com.stockroom.dto.IssueStockRequest;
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
  public Map<String, List<IssueRequest>> listRequests(
      @RequestParam(required = false) String status,
      @RequestParam(required = false) String month) {
    return Map.of("requests", issueRequestService.listRequests(status, month));
  }

  @GetMapping("/{id}")
  public Map<String, Object> getRequestDetail(@PathVariable Long id) {
    return issueRequestService.getRequestDetail(id);
  }

  @PostMapping
  public ResponseEntity<Map<String, IssueRequest>> createRequest(@RequestBody CreateIssueRequest request) {
    IssueRequest created = issueRequestService.createRequest(request);
    return ResponseEntity.status(HttpStatus.CREATED).body(Map.of("request", created));
  }

  @PostMapping("/{id}/approve")
  public Map<String, IssueRequest> approveRequest(@PathVariable Long id) {
    return Map.of("request", issueRequestService.approveRequest(id));
  }

  @PostMapping("/{id}/increase")
  public Map<String, Object> increaseQuantity(
      @PathVariable Long id,
      @RequestBody(required = false) IncreaseQuantityRequest request) {
    Integer newQuantity = request != null ? request.getNewQuantity() : null;
    return issueRequestService.increaseQuantity(id, newQuantity);
  }

  @PostMapping("/{id}/issue")
  public Map<String, IssueRequest> issueRequest(
      @PathVariable Long id,
      @RequestBody(required = false) IssueStockRequest request) {
    String deliveryType = request != null ? request.getDeliveryType() : null;
    return Map.of("request", issueRequestService.issueRequest(id, deliveryType));
  }
}
