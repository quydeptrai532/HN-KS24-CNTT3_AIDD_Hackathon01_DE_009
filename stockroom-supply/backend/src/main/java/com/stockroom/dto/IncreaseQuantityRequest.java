package com.stockroom.dto;

public class IncreaseQuantityRequest {
  private Integer newQuantity;

  public Integer getNewQuantity() {
    return newQuantity;
  }

  public void setNewQuantity(Integer newQuantity) {
    this.newQuantity = newQuantity;
  }
}
