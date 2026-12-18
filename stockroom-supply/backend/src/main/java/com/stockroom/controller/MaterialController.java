package com.stockroom.controller;

import com.stockroom.model.Material;
import com.stockroom.service.IssueRequestService;
import java.util.List;
import java.util.Map;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/materials")
public class MaterialController {
  private final IssueRequestService issueRequestService;

  public MaterialController(IssueRequestService issueRequestService) {
    this.issueRequestService = issueRequestService;
  }

  @GetMapping
  public Map<String, List<Material>> listMaterials() {
    return Map.of("materials", issueRequestService.listMaterials());
  }
}
