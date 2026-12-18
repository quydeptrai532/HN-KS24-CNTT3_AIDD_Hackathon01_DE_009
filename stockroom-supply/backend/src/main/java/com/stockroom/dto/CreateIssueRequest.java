package com.stockroom.dto;

public class CreateIssueRequest {
  private Long materialId;
  private String departmentName;
  private String neededDate;
  private Integer quantity;

  public Long getMaterialId() { return materialId; }
  public void setMaterialId(Long materialId) { this.materialId = materialId; }

  public String getDepartmentName() { return departmentName; }
  public void setDepartmentName(String departmentName) { this.departmentName = departmentName; }

  public String getNeededDate() { return neededDate; }
  public void setNeededDate(String neededDate) { this.neededDate = neededDate; }

  public Integer getQuantity() { return quantity; }
  public void setQuantity(Integer quantity) { this.quantity = quantity; }
}
