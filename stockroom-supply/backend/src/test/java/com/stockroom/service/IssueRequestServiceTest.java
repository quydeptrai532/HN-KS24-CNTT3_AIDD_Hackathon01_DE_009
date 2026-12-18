package com.stockroom.service;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

import com.stockroom.dto.CreateIssueRequest;
import com.stockroom.exception.ApiException;
import com.stockroom.model.IssueRequest;
import com.stockroom.model.Material;
import com.stockroom.model.MaterialCategory;
import com.stockroom.model.RequestStatus;
import com.stockroom.repository.IssueRequestRepository;
import com.stockroom.repository.MaterialRepository;
import java.time.LocalDate;
import java.util.List;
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

  private IssueRequestService service;

  @BeforeEach
  void setUp() {
    service = new IssueRequestService(issueRequestRepository, materialRepository, "2026-12-18");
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
}
