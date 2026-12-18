package com.stockroom.service;

import com.stockroom.dto.CreateIssueRequest;
import com.stockroom.exception.ApiException;
import com.stockroom.model.IssueRequest;
import com.stockroom.model.Material;
import com.stockroom.model.QuantityIncreaseLog;
import com.stockroom.model.RequestStatus;
import com.stockroom.repository.IssueRequestRepository;
import com.stockroom.repository.MaterialRepository;
import com.stockroom.repository.QuantityIncreaseLogRepository;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.time.YearMonth;
import java.time.format.DateTimeParseException;
import java.util.List;
import java.util.Map;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class IssueRequestService {
  public static final int MAX_INCREASE_COUNT = 3;
  public static final int MAX_ADDED_UNITS = 60;
  public static final int FULL_PRICE_UNITS = 20;
  public static final int SECOND_TIER_LAST_UNIT = 40;

  private final IssueRequestRepository issueRequestRepository;
  private final MaterialRepository materialRepository;
  private final QuantityIncreaseLogRepository quantityIncreaseLogRepository;
  private final String configuredToday;

  public IssueRequestService(
      IssueRequestRepository issueRequestRepository,
      MaterialRepository materialRepository,
      QuantityIncreaseLogRepository quantityIncreaseLogRepository,
      @Value("${stockroom.today:2026-12-18}") String configuredToday) {
    this.issueRequestRepository = issueRequestRepository;
    this.materialRepository = materialRepository;
    this.quantityIncreaseLogRepository = quantityIncreaseLogRepository;
    this.configuredToday = configuredToday;
  }

  public LocalDate getToday() {
    return LocalDate.parse(configuredToday);
  }

  public LocalDate parseStrictDate(String rawDate, String fieldName) {
    if (rawDate == null || !rawDate.matches("^\\d{4}-\\d{2}-\\d{2}$")) {
      throw new ApiException(HttpStatus.BAD_REQUEST, fieldName + " must be a valid YYYY-MM-DD date");
    }
    try {
      return LocalDate.parse(rawDate);
    } catch (DateTimeParseException ex) {
      throw new ApiException(HttpStatus.BAD_REQUEST, fieldName + " is not a valid calendar date");
    }
  }

  public YearMonth parseStrictMonth(String rawMonth, String fieldName) {
    if (rawMonth == null || !rawMonth.matches("^\\d{4}-\\d{2}$")) {
      throw new ApiException(HttpStatus.BAD_REQUEST, fieldName + " must be a valid YYYY-MM month");
    }
    try {
      return YearMonth.parse(rawMonth);
    } catch (DateTimeParseException ex) {
      throw new ApiException(HttpStatus.BAD_REQUEST, fieldName + " is not a valid month");
    }
  }

  public List<Material> listMaterials() {
    return materialRepository.findAllByOrderByIdAsc();
  }

  public List<IssueRequest> listRequests(String statusFilter, String monthFilter) {
    RequestStatus status = null;
    if (statusFilter != null && !statusFilter.isEmpty()) {
      try {
        status = RequestStatus.valueOf(statusFilter);
      } catch (IllegalArgumentException ex) {
        throw new ApiException(HttpStatus.BAD_REQUEST, "Invalid status filter");
      }
    }
    YearMonth month = null;
    if (monthFilter != null && !monthFilter.isEmpty()) {
      month = parseStrictMonth(monthFilter, "month");
    }

    List<IssueRequest> requests = issueRequestRepository.findAllByOrderByIdAsc();
    if (status != null) {
      final RequestStatus targetStatus = status;
      requests = requests.stream().filter(r -> r.getStatus() == targetStatus).toList();
    }
    if (month != null) {
      final YearMonth targetMonth = month;
      requests = requests.stream()
          .filter(r -> YearMonth.from(r.getNeededDate()).equals(targetMonth))
          .toList();
    }
    return requests;
  }

  private IssueRequest findRequest(Long requestId) {
    return issueRequestRepository.findById(requestId)
        .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "Request not found"));
  }

  public IssueRequest createRequest(CreateIssueRequest payload) {
    if (payload == null || payload.getDepartmentName() == null || payload.getDepartmentName().isBlank()) {
      throw new ApiException(HttpStatus.BAD_REQUEST, "departmentName is required");
    }
    if (payload.getMaterialId() == null) {
      throw new ApiException(HttpStatus.BAD_REQUEST, "materialId is required");
    }
    Material material = materialRepository.findById(payload.getMaterialId())
        .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "Material not found"));
    LocalDate neededDate = parseStrictDate(payload.getNeededDate(), "neededDate");
    if (neededDate.isBefore(getToday())) {
      throw new ApiException(HttpStatus.BAD_REQUEST, "neededDate cannot be in the past");
    }
    Integer quantity = payload.getQuantity();
    if (quantity == null || quantity < 1) {
      throw new ApiException(HttpStatus.BAD_REQUEST, "quantity must be a whole number >= 1");
    }
    if (quantity % material.getPackSize() != 0) {
      throw new ApiException(
          HttpStatus.BAD_REQUEST,
          "quantity must be a multiple of packSize (" + material.getPackSize() + ")");
    }
    if (quantity > material.getStockQuantity()) {
      throw new ApiException(HttpStatus.CONFLICT, "Not enough stock for this material");
    }

    IssueRequest request = new IssueRequest();
    request.setMaterial(material);
    request.setDepartmentName(payload.getDepartmentName().trim());
    request.setNeededDate(neededDate);
    request.setQuantity(quantity);
    request.setUnitPrice(material.getUnitPrice());
    request.setBaseAmount(quantity * material.getUnitPrice());
    request.setStatus(RequestStatus.PENDING);
    return issueRequestRepository.save(request);
  }

  /** Added units 1-20 cost 100%, 21-40 cost 90%, from unit 41 cost 80% of request unitPrice. */
  public static int calculateIncreaseFee(int unitPrice, int addedUnits) {
    int fullPriceUnits = Math.min(addedUnits, FULL_PRICE_UNITS);
    int secondTierUnits = Math.min(
        Math.max(addedUnits - FULL_PRICE_UNITS, 0),
        SECOND_TIER_LAST_UNIT - FULL_PRICE_UNITS);
    int thirdTierUnits = Math.max(addedUnits - SECOND_TIER_LAST_UNIT, 0);

    BigDecimal price = BigDecimal.valueOf(unitPrice);
    BigDecimal total = price.multiply(BigDecimal.valueOf(fullPriceUnits))
        .add(price.multiply(new BigDecimal("0.9")).multiply(BigDecimal.valueOf(secondTierUnits)))
        .add(price.multiply(new BigDecimal("0.8")).multiply(BigDecimal.valueOf(thirdTierUnits)));
    return total.setScale(0, RoundingMode.HALF_UP).intValueExact();
  }

  public Map<String, Object> getRequestDetail(Long requestId) {
    IssueRequest request = findRequest(requestId);
    List<QuantityIncreaseLog> history = quantityIncreaseLogRepository.findByRequestIdOrderByIdAsc(requestId);
    return Map.of("request", request, "history", history);
  }

  public IssueRequest approveRequest(Long requestId) {
    IssueRequest request = findRequest(requestId);
    if (request.getStatus() != RequestStatus.PENDING) {
      throw new ApiException(HttpStatus.CONFLICT, "Only PENDING requests can be approved");
    }
    if (request.getNeededDate().isBefore(getToday())) {
      throw new ApiException(HttpStatus.CONFLICT, "The needed date has passed");
    }
    request.setStatus(RequestStatus.APPROVED);
    return issueRequestRepository.save(request);
  }

  @Transactional
  public Map<String, Object> increaseQuantity(Long requestId, Integer newQuantity) {
    IssueRequest request = findRequest(requestId);
    if (request.getStatus() != RequestStatus.PENDING && request.getStatus() != RequestStatus.APPROVED) {
      throw new ApiException(HttpStatus.CONFLICT, "Only PENDING or APPROVED requests can be increased");
    }
    int oldQuantity = request.getQuantity();
    if (newQuantity == null || newQuantity <= oldQuantity) {
      throw new ApiException(HttpStatus.BAD_REQUEST, "newQuantity must be greater than the current quantity");
    }
    int addedUnits = newQuantity - oldQuantity;
    if (addedUnits > MAX_ADDED_UNITS) {
      throw new ApiException(HttpStatus.BAD_REQUEST, "One increase adds at most 60 units");
    }
    Material material = request.getMaterial();
    if (newQuantity % material.getPackSize() != 0) {
      throw new ApiException(
          HttpStatus.BAD_REQUEST,
          "newQuantity must be a multiple of packSize (" + material.getPackSize() + ")");
    }
    LocalDate today = getToday();
    if (request.getNeededDate().isBefore(today)) {
      throw new ApiException(HttpStatus.CONFLICT, "The needed date has passed");
    }
    if (request.getModifyCount() >= MAX_INCREASE_COUNT) {
      throw new ApiException(HttpStatus.CONFLICT, "Maximum increase limit (3) reached");
    }
    if (newQuantity > material.getStockQuantity()) {
      throw new ApiException(HttpStatus.CONFLICT, "Not enough stock for the new quantity");
    }

    int fee = calculateIncreaseFee(request.getUnitPrice(), addedUnits);
    request.setQuantity(newQuantity);
    request.setModifyCount(request.getModifyCount() + 1);
    request.setAddedAmount(request.getAddedAmount() + fee);
    IssueRequest saved = issueRequestRepository.save(request);

    QuantityIncreaseLog log = new QuantityIncreaseLog();
    log.setRequestId(requestId);
    log.setOldQuantity(oldQuantity);
    log.setNewQuantity(newQuantity);
    log.setAddedQuantity(addedUnits);
    log.setFee(fee);
    log.setCreatedAt(today);
    quantityIncreaseLogRepository.save(log);

    List<QuantityIncreaseLog> history = quantityIncreaseLogRepository.findByRequestIdOrderByIdAsc(requestId);
    return Map.of("request", saved, "fee", fee, "history", history);
  }
}
