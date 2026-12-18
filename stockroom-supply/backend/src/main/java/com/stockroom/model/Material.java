package com.stockroom.model;

import jakarta.persistence.*;

@Entity
@Table(name = "materials")
public class Material {
  @Id
  @GeneratedValue(strategy = GenerationType.IDENTITY)
  private Long id;

  @Column(nullable = false, length = 100)
  private String name;

  @Enumerated(EnumType.STRING)
  @Column(nullable = false, length = 10)
  private MaterialCategory category;

  @Column(nullable = false, length = 20)
  private String unit;

  @Column(name = "pack_size", nullable = false)
  private int packSize;

  @Column(name = "unit_price", nullable = false)
  private int unitPrice;

  @Column(name = "stock_quantity", nullable = false)
  private int stockQuantity;

  public Long getId() { return id; }
  public void setId(Long id) { this.id = id; }

  public String getName() { return name; }
  public void setName(String name) { this.name = name; }

  public MaterialCategory getCategory() { return category; }
  public void setCategory(MaterialCategory category) { this.category = category; }

  public String getUnit() { return unit; }
  public void setUnit(String unit) { this.unit = unit; }

  public int getPackSize() { return packSize; }
  public void setPackSize(int packSize) { this.packSize = packSize; }

  public int getUnitPrice() { return unitPrice; }
  public void setUnitPrice(int unitPrice) { this.unitPrice = unitPrice; }

  public int getStockQuantity() { return stockQuantity; }
  public void setStockQuantity(int stockQuantity) { this.stockQuantity = stockQuantity; }
}
