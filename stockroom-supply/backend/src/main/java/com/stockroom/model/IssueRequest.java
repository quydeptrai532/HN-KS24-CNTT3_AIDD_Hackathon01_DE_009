package com.stockroom.model;

import jakarta.persistence.*;
import java.time.LocalDate;

@Entity
@Table(name = "issue_requests")
public class IssueRequest {
  @Id
  @GeneratedValue(strategy = GenerationType.IDENTITY)
  private Long id;

  @ManyToOne(fetch = FetchType.EAGER, optional = false)
  @JoinColumn(name = "material_id", nullable = false)
  private Material material;

  @Column(name = "department_name", nullable = false, length = 100)
  private String departmentName;

  @Column(name = "needed_date", nullable = false)
  private LocalDate neededDate;

  @Column(nullable = false)
  private int quantity;

  @Column(name = "unit_price", nullable = false)
  private int unitPrice;

  @Column(name = "base_amount", nullable = false)
  private int baseAmount;

  @Enumerated(EnumType.STRING)
  @Column(nullable = false, length = 20)
  private RequestStatus status = RequestStatus.PENDING;

  @Column(name = "modify_count", nullable = false)
  private int modifyCount = 0;

  @Column(name = "added_amount", nullable = false)
  private int addedAmount = 0;

  @Enumerated(EnumType.STRING)
  @Column(name = "delivery_type", length = 10)
  private DeliveryType deliveryType;

  @Column(name = "handling_fee", nullable = false)
  private int handlingFee = 0;

  @Column(name = "delivery_fee", nullable = false)
  private int deliveryFee = 0;

  @Column(name = "total_amount", nullable = false)
  private int totalAmount = 0;

  @Column(name = "issued_date")
  private LocalDate issuedDate;

  public Long getId() { return id; }
  public void setId(Long id) { this.id = id; }

  public Material getMaterial() { return material; }
  public void setMaterial(Material material) { this.material = material; }

  public String getDepartmentName() { return departmentName; }
  public void setDepartmentName(String departmentName) { this.departmentName = departmentName; }

  public LocalDate getNeededDate() { return neededDate; }
  public void setNeededDate(LocalDate neededDate) { this.neededDate = neededDate; }

  public int getQuantity() { return quantity; }
  public void setQuantity(int quantity) { this.quantity = quantity; }

  public int getUnitPrice() { return unitPrice; }
  public void setUnitPrice(int unitPrice) { this.unitPrice = unitPrice; }

  public int getBaseAmount() { return baseAmount; }
  public void setBaseAmount(int baseAmount) { this.baseAmount = baseAmount; }

  public RequestStatus getStatus() { return status; }
  public void setStatus(RequestStatus status) { this.status = status; }

  public int getModifyCount() { return modifyCount; }
  public void setModifyCount(int modifyCount) { this.modifyCount = modifyCount; }

  public int getAddedAmount() { return addedAmount; }
  public void setAddedAmount(int addedAmount) { this.addedAmount = addedAmount; }

  public DeliveryType getDeliveryType() { return deliveryType; }
  public void setDeliveryType(DeliveryType deliveryType) { this.deliveryType = deliveryType; }

  public int getHandlingFee() { return handlingFee; }
  public void setHandlingFee(int handlingFee) { this.handlingFee = handlingFee; }

  public int getDeliveryFee() { return deliveryFee; }
  public void setDeliveryFee(int deliveryFee) { this.deliveryFee = deliveryFee; }

  public int getTotalAmount() { return totalAmount; }
  public void setTotalAmount(int totalAmount) { this.totalAmount = totalAmount; }

  public LocalDate getIssuedDate() { return issuedDate; }
  public void setIssuedDate(LocalDate issuedDate) { this.issuedDate = issuedDate; }
}
