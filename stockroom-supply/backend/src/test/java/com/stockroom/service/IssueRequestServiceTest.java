package com.stockroom.service;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

import com.stockroom.dto.CreateIssueRequest;
import com.stockroom.exception.ApiException;
import com.stockroom.model.DeliveryType;
import com.stockroom.model.IssueRequest;
import com.stockroom.model.Material;
import com.stockroom.model.MaterialCategory;
import com.stockroom.model.QuantityIncreaseLog;
import com.stockroom.model.RequestStatus;
import com.stockroom.repository.IssueRequestRepository;
import com.stockroom.repository.MaterialRepository;
import com.stockroom.repository.QuantityIncreaseLogRepository;
import java.time.LocalDate;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.HttpStatus;

@ExtendWith(MockitoExtension.class)
class IssueRequestServiceTest {
  @Mock
  private IssueRequestRepository issueRequestRepository;

  @Mock
  private MaterialRepository materialRepository;

  @Mock
  private QuantityIncreaseLogRepository quantityIncreaseLogRepository;

  private IssueRequestService service;

  @BeforeEach
  void setUp() {
    service = new IssueRequestService(
        issueRequestRepository, materialRepository, quantityIncreaseLogRepository, "2026-12-18");
  }

  private Material material(Long id, MaterialCategory category, int packSize, int unitPrice, int stock) {
    Material m = new Material();
    m.setId(id);
    m.setName("Material " + id);
    m.setCategory(category);
    m.setUnit("pcs");
    m.setPackSize(packSize);
    m.setUnitPrice(unitPrice);
    m.setStockQuantity(stock);
    return m;
  }

  private IssueRequest request(Long id, Material m, String neededDate, int qty, RequestStatus status) {
    IssueRequest r = new IssueRequest();
    r.setId(id);
    r.setMaterial(m);
    r.setDepartmentName("Dept");
    r.setNeededDate(LocalDate.parse(neededDate));
    r.setQuantity(qty);
    r.setUnitPrice(m.getUnitPrice());
    r.setBaseAmount(qty * m.getUnitPrice());
    r.setStatus(status);
    return r;
  }

  @Test
  void createRequestRejectsNonMultipleOfPackSize() {
    Material pen = material(2L, MaterialCategory.OFFICE, 10, 4000, 300);
    when(materialRepository.findById(2L)).thenReturn(Optional.of(pen));

    CreateIssueRequest dto = new CreateIssueRequest();
    dto.setMaterialId(2L);
    dto.setDepartmentName("Nhan su");
    dto.setNeededDate("2026-12-22");
    dto.setQuantity(25);

    ApiException ex = assertThrows(ApiException.class, () -> service.createRequest(dto));
    assertEquals(HttpStatus.BAD_REQUEST, ex.getStatus());
  }

  @Test
  void createRequestAcceptsValidMultipleOfPackSize() {
    Material pen = material(2L, MaterialCategory.OFFICE, 10, 4000, 300);
    when(materialRepository.findById(2L)).thenReturn(Optional.of(pen));
    when(issueRequestRepository.save(any())).thenAnswer(inv -> inv.getArgument(0));

    CreateIssueRequest dto = new CreateIssueRequest();
    dto.setMaterialId(2L);
    dto.setDepartmentName("Nhan su");
    dto.setNeededDate("2026-12-18");
    dto.setQuantity(30);

    IssueRequest created = service.createRequest(dto);
    assertEquals(30, created.getQuantity());
    assertEquals(120000, created.getBaseAmount());
    assertEquals(RequestStatus.PENDING, created.getStatus());
  }

  @Test
  void listRequestsFiltersByExactYearAndMonthCombinedWithStatus() {
    Material m = material(1L, MaterialCategory.OFFICE, 5, 72000, 150);
    IssueRequest rDec2026Approved = request(4L, m, "2026-12-21", 10, RequestStatus.APPROVED);
    IssueRequest rJan2027Approved = request(9L, m, "2027-01-05", 30, RequestStatus.APPROVED);
    IssueRequest rDec2025Approved = request(20L, m, "2025-12-10", 50, RequestStatus.APPROVED);
    IssueRequest rDec2026Pending = request(1L, m, "2026-12-18", 20, RequestStatus.PENDING);

    when(issueRequestRepository.findAllByOrderByIdAsc())
        .thenReturn(List.of(rDec2026Pending, rDec2026Approved, rJan2027Approved, rDec2025Approved));

    List<IssueRequest> filtered = service.listRequests("APPROVED", "2026-12");
    assertEquals(1, filtered.size());
    assertEquals(4L, filtered.get(0).getId());
  }

  @Test
  void listRequestsRejectsInvalidMonth() {
    ApiException ex = assertThrows(ApiException.class, () -> service.listRequests(null, "2026-13"));
    assertEquals(HttpStatus.BAD_REQUEST, ex.getStatus());
  }

  @Test
  void approveRequestAllowsTodayAndRejectsPastOrInvalidStatusOrMissing() {
    Material gloves = material(6L, MaterialCategory.CLEANING, 2, 18000, 30);
    IssueRequest todayReq = request(1L, gloves, "2026-12-18", 40, RequestStatus.PENDING);
    IssueRequest pastReq = request(3L, gloves, "2026-12-17", 8, RequestStatus.PENDING);
    IssueRequest approvedReq = request(4L, gloves, "2026-12-21", 10, RequestStatus.APPROVED);

    when(issueRequestRepository.findById(1L)).thenReturn(Optional.of(todayReq));
    when(issueRequestRepository.findById(3L)).thenReturn(Optional.of(pastReq));
    when(issueRequestRepository.findById(4L)).thenReturn(Optional.of(approvedReq));
    when(issueRequestRepository.findById(999L)).thenReturn(Optional.empty());
    when(issueRequestRepository.save(any())).thenAnswer(inv -> inv.getArgument(0));

    IssueRequest approved = service.approveRequest(1L);
    assertEquals(RequestStatus.APPROVED, approved.getStatus());
    assertEquals(30, gloves.getStockQuantity());

    assertEquals(HttpStatus.CONFLICT,
        assertThrows(ApiException.class, () -> service.approveRequest(3L)).getStatus());
    assertEquals(HttpStatus.CONFLICT,
        assertThrows(ApiException.class, () -> service.approveRequest(4L)).getStatus());
    assertEquals(HttpStatus.NOT_FOUND,
        assertThrows(ApiException.class, () -> service.approveRequest(999L)).getStatus());
  }

  @Test
  void calculateIncreaseFeeAppliesTieredDiscounts() {
    assertEquals(60000, IssueRequestService.calculateIncreaseFee(6000, 10));
    assertEquals(120000, IssueRequestService.calculateIncreaseFee(6000, 20));
    assertEquals(120000 + 54000, IssueRequestService.calculateIncreaseFee(6000, 30));
    assertEquals(276000, IssueRequestService.calculateIncreaseFee(6000, 50));
  }

  @Test
  void increaseQuantityPersistsLogAndEnforcesLimitsAndStock() {
    Material cartridge = material(8L, MaterialCategory.IT, 1, 1150000, 12);
    IssueRequest req6 = request(6L, cartridge, "2026-12-28", 6, RequestStatus.PENDING);

    when(issueRequestRepository.findById(6L)).thenReturn(Optional.of(req6));
    when(issueRequestRepository.save(any())).thenAnswer(inv -> inv.getArgument(0));
    when(quantityIncreaseLogRepository.save(any())).thenAnswer(inv -> inv.getArgument(0));
    when(quantityIncreaseLogRepository.findByRequestIdOrderByIdAsc(6L)).thenReturn(List.of(new QuantityIncreaseLog()));

    // Exceeds stock (13 > 12) -> 409, quantity unchanged
    assertEquals(HttpStatus.CONFLICT,
        assertThrows(ApiException.class, () -> service.increaseQuantity(6L, 13)).getStatus());
    assertEquals(6, req6.getQuantity());

    // Equal to stock (12 == 12) -> succeeds
    Map<String, Object> result = service.increaseQuantity(6L, 12);
    assertEquals(12, req6.getQuantity());
    assertEquals(1, req6.getModifyCount());
    assertEquals(6900000, result.get("fee"));

    // 4th modification blocked -> 409
    req6.setModifyCount(3);
    cartridge.setStockQuantity(20);
    assertEquals(HttpStatus.CONFLICT,
        assertThrows(ApiException.class, () -> service.increaseQuantity(6L, 13)).getStatus());

    // Missing request -> 404
    when(issueRequestRepository.findById(999L)).thenReturn(Optional.empty());
    assertEquals(HttpStatus.NOT_FOUND,
        assertThrows(ApiException.class, () -> service.increaseQuantity(999L, 10)).getStatus());
  }

  @Test
  void increaseQuantityValidatesInputsStatusAndPastDates() {
    Material paper = material(1L, MaterialCategory.OFFICE, 5, 72000, 150);
    IssueRequest active = request(1L, paper, "2026-12-18", 20, RequestStatus.APPROVED);
    IssueRequest past = request(3L, paper, "2026-12-17", 20, RequestStatus.PENDING);
    IssueRequest issued = request(13L, paper, "2026-12-20", 20, RequestStatus.ISSUED);

    when(issueRequestRepository.findById(1L)).thenReturn(Optional.of(active));
    when(issueRequestRepository.findById(3L)).thenReturn(Optional.of(past));
    when(issueRequestRepository.findById(13L)).thenReturn(Optional.of(issued));

    assertEquals(HttpStatus.BAD_REQUEST,
        assertThrows(ApiException.class, () -> service.increaseQuantity(1L, null)).getStatus());
    assertEquals(HttpStatus.BAD_REQUEST,
        assertThrows(ApiException.class, () -> service.increaseQuantity(1L, 20)).getStatus());
    assertEquals(HttpStatus.BAD_REQUEST,
        assertThrows(ApiException.class, () -> service.increaseQuantity(1L, 22)).getStatus());
    assertEquals(HttpStatus.BAD_REQUEST,
        assertThrows(ApiException.class, () -> service.increaseQuantity(1L, 85)).getStatus());
    assertEquals(HttpStatus.CONFLICT,
        assertThrows(ApiException.class, () -> service.increaseQuantity(3L, 25)).getStatus());
    assertEquals(HttpStatus.CONFLICT,
        assertThrows(ApiException.class, () -> service.increaseQuantity(13L, 25)).getStatus());
  }

  @Test
  void calculateFeesFollowFloorMinimumAndFreeDeliveryThreshold() {
    assertEquals(24000, IssueRequestService.calculateHandlingFee(1234000));
    assertEquals(10000, IssueRequestService.calculateHandlingFee(420000));
    assertEquals(30000, IssueRequestService.calculateHandlingFee(1500000));

    assertEquals(0, IssueRequestService.calculateDeliveryFee(DeliveryType.PICKUP, 420000));
    assertEquals(30000, IssueRequestService.calculateDeliveryFee(DeliveryType.DOOR, 420000));
    assertEquals(0, IssueRequestService.calculateDeliveryFee(DeliveryType.DOOR, 1500000));
  }

  @Test
  void issueRequestDeductsStockAndBlocksInsufficientStockAndSubsequentMutations() {
    Material tissue = material(5L, MaterialCategory.CLEANING, 10, 6000, 400);
    IssueRequest approved = request(5L, tissue, "2026-12-23", 100, RequestStatus.APPROVED);

    Material gloves = material(6L, MaterialCategory.CLEANING, 2, 18000, 30);
    IssueRequest insufficient = request(8L, gloves, "2026-12-24", 40, RequestStatus.APPROVED);

    IssueRequest pending = request(1L, tissue, "2026-12-18", 20, RequestStatus.PENDING);

    when(issueRequestRepository.findById(5L)).thenReturn(Optional.of(approved));
    when(issueRequestRepository.findById(8L)).thenReturn(Optional.of(insufficient));
    when(issueRequestRepository.findById(1L)).thenReturn(Optional.of(pending));
    when(issueRequestRepository.findById(999L)).thenReturn(Optional.empty());
    when(materialRepository.save(any())).thenAnswer(inv -> inv.getArgument(0));
    when(issueRequestRepository.save(any())).thenAnswer(inv -> inv.getArgument(0));

    // Invalid delivery type -> 400
    assertEquals(HttpStatus.BAD_REQUEST,
        assertThrows(ApiException.class, () -> service.issueRequest(5L, "EXPRESS")).getStatus());

    // Non-APPROVED -> 409; missing -> 404
    assertEquals(HttpStatus.CONFLICT,
        assertThrows(ApiException.class, () -> service.issueRequest(1L, "PICKUP")).getStatus());
    assertEquals(HttpStatus.NOT_FOUND,
        assertThrows(ApiException.class, () -> service.issueRequest(999L, "PICKUP")).getStatus());

    // Custom rule: insufficient stock -> 409, status & stock unchanged
    assertEquals(HttpStatus.CONFLICT,
        assertThrows(ApiException.class, () -> service.issueRequest(8L, "DOOR")).getStatus());
    assertEquals(RequestStatus.APPROVED, insufficient.getStatus());
    assertEquals(30, gloves.getStockQuantity());

    // Valid issue (DOOR, subtotal 600,000 -> handling 12,000, delivery 30,000, total 642,000)
    IssueRequest issued = service.issueRequest(5L, "DOOR");
    assertEquals(RequestStatus.ISSUED, issued.getStatus());
    assertEquals(DeliveryType.DOOR, issued.getDeliveryType());
    assertEquals(12000, issued.getHandlingFee());
    assertEquals(30000, issued.getDeliveryFee());
    assertEquals(642000, issued.getTotalAmount());
    assertEquals(LocalDate.of(2026, 12, 18), issued.getIssuedDate());
    assertEquals(300, tissue.getStockQuantity());

    // Cannot approve or increase after ISSUED
    assertEquals(HttpStatus.CONFLICT,
        assertThrows(ApiException.class, () -> service.approveRequest(5L)).getStatus());
    assertEquals(HttpStatus.CONFLICT,
        assertThrows(ApiException.class, () -> service.increaseQuantity(5L, 110)).getStatus());
  }

  @Test
  @SuppressWarnings("unchecked")
  void monthlyReportGroupsAllThreeCategoriesForExactYearAndMonth() {
    Material paper = material(1L, MaterialCategory.OFFICE, 5, 72000, 150);
    Material mouse = material(7L, MaterialCategory.IT, 1, 250000, 25);

    IssueRequest rDec2026 = request(13L, paper, "2026-12-02", 40, RequestStatus.ISSUED);
    rDec2026.setIssuedDate(LocalDate.of(2026, 12, 2));
    rDec2026.setTotalAmount(2937000);

    IssueRequest rDec2025 = request(20L, paper, "2025-12-10", 50, RequestStatus.ISSUED);
    rDec2025.setIssuedDate(LocalDate.of(2025, 12, 10));
    rDec2025.setTotalAmount(3672000);

    IssueRequest rDec2026It = request(18L, mouse, "2026-12-16", 4, RequestStatus.ISSUED);
    rDec2026It.setIssuedDate(LocalDate.of(2026, 12, 16));
    rDec2026It.setTotalAmount(1050000);

    when(issueRequestRepository.findAllByOrderByIdAsc()).thenReturn(List.of(rDec2026, rDec2025, rDec2026It));

    assertEquals(HttpStatus.BAD_REQUEST,
        assertThrows(ApiException.class, () -> service.getMonthlyReport(null)).getStatus());
    assertEquals(HttpStatus.BAD_REQUEST,
        assertThrows(ApiException.class, () -> service.getMonthlyReport("2026-13")).getStatus());

    Map<String, Object> report = service.getMonthlyReport("2026-12");
    assertEquals(2, report.get("totalRequests"));
    assertEquals(3987000, report.get("totalAmount"));
    List<Map<String, Object>> categories = (List<Map<String, Object>>) report.get("categories");
    assertEquals(3, categories.size());
    assertEquals("OFFICE", categories.get(0).get("category"));
    assertEquals(40, categories.get(0).get("totalQuantity"));
    assertEquals("CLEANING", categories.get(1).get("category"));
    assertEquals(0, categories.get(1).get("requestCount"));
    assertEquals("IT", categories.get(2).get("category"));
    assertEquals(1050000, categories.get(2).get("totalAmount"));
  }
}
