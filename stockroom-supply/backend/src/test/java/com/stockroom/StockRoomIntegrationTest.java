package com.stockroom;

import static org.hamcrest.Matchers.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

import java.nio.file.Files;
import java.nio.file.Path;
import java.sql.Connection;
import java.sql.Statement;
import javax.sql.DataSource;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("h2test")
class StockRoomIntegrationTest {
  @Autowired
  private MockMvc mockMvc;

  @Autowired
  private DataSource dataSource;

  @BeforeEach
  void resetDatabaseFromInitSql() throws Exception {
    Path initSqlPath = Path.of("../database/init.sql");
    String sql = Files.readString(initSqlPath);
    String[] statements = sql.split(";");
    try (Connection conn = dataSource.getConnection(); Statement stmt = conn.createStatement()) {
      stmt.execute("SET REFERENTIAL_INTEGRITY FALSE");
      stmt.execute("TRUNCATE TABLE quantity_increase_logs");
      stmt.execute("TRUNCATE TABLE issue_requests");
      stmt.execute("TRUNCATE TABLE materials");
      stmt.execute("SET REFERENTIAL_INTEGRITY TRUE");
      for (String raw : statements) {
        String trimmed = raw.replaceAll("(?m)^--.*$", "").trim();
        if (trimmed.isEmpty()) continue;
        String upper = trimmed.toUpperCase();
        if (upper.startsWith("DROP DATABASE")
            || upper.startsWith("CREATE DATABASE")
            || upper.startsWith("USE ")
            || upper.startsWith("CREATE TABLE")) {
          continue;
        }
        stmt.execute(trimmed);
      }
      stmt.execute("ALTER TABLE materials ALTER COLUMN id RESTART WITH 9");
      stmt.execute("ALTER TABLE issue_requests ALTER COLUMN id RESTART WITH 23");
      stmt.execute("ALTER TABLE quantity_increase_logs ALTER COLUMN id RESTART WITH 1");
    }
  }

  @Test
  void baselineHealthMaterialsAndCreateValidationWork() throws Exception {
    mockMvc.perform(get("/api/health"))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.ok").value(true))
        .andExpect(jsonPath("$.today").value("2026-12-18"));

    mockMvc.perform(get("/api/materials"))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.materials", hasSize(8)))
        .andExpect(jsonPath("$.materials[1].packSize").value(10));

    // Exceeds stock (310 > 300) -> 409
    mockMvc.perform(post("/api/requests")
            .contentType(MediaType.APPLICATION_JSON)
            .content("{\"materialId\":2,\"departmentName\":\"IT\",\"neededDate\":\"2026-12-20\",\"quantity\":310}"))
        .andExpect(status().isConflict())
        .andExpect(jsonPath("$.error", not(emptyString())));
  }

  @Test
  void section41CreatePackSizeFilterAndApprove() throws Exception {
    // Non-multiple of packSize (25 for packSize 10) -> 400
    mockMvc.perform(post("/api/requests")
            .contentType(MediaType.APPLICATION_JSON)
            .content("{\"materialId\":2,\"departmentName\":\"Nhan su\",\"neededDate\":\"2026-12-20\",\"quantity\":25}"))
        .andExpect(status().isBadRequest())
        .andExpect(jsonPath("$.error", containsString("packSize")));

    // Valid multiple of packSize (30 for packSize 10) -> 201
    mockMvc.perform(post("/api/requests")
            .contentType(MediaType.APPLICATION_JSON)
            .content("{\"materialId\":2,\"departmentName\":\"Nhan su\",\"neededDate\":\"2026-12-20\",\"quantity\":30}"))
        .andExpect(status().isCreated())
        .andExpect(jsonPath("$.request.id").value(23))
        .andExpect(jsonPath("$.request.quantity").value(30))
        .andExpect(jsonPath("$.request.baseAmount").value(120000));

    // Month + status filter: 2026-12 & APPROVED -> #4, #5, #8
    mockMvc.perform(get("/api/requests").param("month", "2026-12").param("status", "APPROVED"))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.requests[*].id", contains(4, 5, 8)));

    // Month 2025-12 only -> #20, #21 (does not mix with 2026-12)
    mockMvc.perform(get("/api/requests").param("month", "2025-12"))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.requests[*].id", contains(20, 21)));

    // Invalid month -> 400
    mockMvc.perform(get("/api/requests").param("month", "2026-13"))
        .andExpect(status().isBadRequest());

    // Approve request #1 (neededDate == TODAY 2026-12-18) -> 200
    mockMvc.perform(post("/api/requests/1/approve"))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.request.status").value("APPROVED"));

    // Approve request #3 (neededDate 2026-12-17 < TODAY) -> 409
    mockMvc.perform(post("/api/requests/3/approve"))
        .andExpect(status().isConflict());

    // Approve already APPROVED #4 -> 409; missing #999 -> 404
    mockMvc.perform(post("/api/requests/4/approve")).andExpect(status().isConflict());
    mockMvc.perform(post("/api/requests/999/approve")).andExpect(status().isNotFound());
  }

  @Test
  void section42IncreaseQuantityFeesLimitsAndHistory() throws Exception {
    // Request #5 (material 5, packSize 10, unitPrice 6000, qty 100, stock 400): +50 -> 150, fee 276,000
    mockMvc.perform(post("/api/requests/5/increase")
            .contentType(MediaType.APPLICATION_JSON)
            .content("{\"newQuantity\":150}"))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.fee").value(276000))
        .andExpect(jsonPath("$.request.quantity").value(150))
        .andExpect(jsonPath("$.request.modifyCount").value(1))
        .andExpect(jsonPath("$.request.addedAmount").value(276000))
        .andExpect(jsonPath("$.request.status").value("APPROVED"))
        .andExpect(jsonPath("$.history", hasSize(1)))
        .andExpect(jsonPath("$.history[0].addedQuantity").value(50));

    // Verify history persisted via GET /api/requests/5
    mockMvc.perform(get("/api/requests/5"))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.history", hasSize(1)))
        .andExpect(jsonPath("$.history[0].fee").value(276000));

    // Request #6 (material 8, stock 12, qty 6): 13 -> 409, stays 6; 12 -> 200
    mockMvc.perform(post("/api/requests/6/increase")
            .contentType(MediaType.APPLICATION_JSON)
            .content("{\"newQuantity\":13}"))
        .andExpect(status().isConflict());
    mockMvc.perform(get("/api/requests/6"))
        .andExpect(jsonPath("$.request.quantity").value(6));
    mockMvc.perform(post("/api/requests/6/increase")
            .contentType(MediaType.APPLICATION_JSON)
            .content("{\"newQuantity\":12}"))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.request.quantity").value(12));

    // Request #7 (modifyCount == 3): 4th increase -> 409
    mockMvc.perform(post("/api/requests/7/increase")
            .contentType(MediaType.APPLICATION_JSON)
            .content("{\"newQuantity\":70}"))
        .andExpect(status().isConflict());

    // Error cases: missing 999 -> 404; ISSUED #13 -> 409; REJECTED #11 -> 409; past #3 -> 409; >60 added -> 400
    mockMvc.perform(post("/api/requests/999/increase")
            .contentType(MediaType.APPLICATION_JSON).content("{\"newQuantity\":10}"))
        .andExpect(status().isNotFound());
    mockMvc.perform(post("/api/requests/13/increase")
            .contentType(MediaType.APPLICATION_JSON).content("{\"newQuantity\":45}"))
        .andExpect(status().isConflict());
    mockMvc.perform(post("/api/requests/11/increase")
            .contentType(MediaType.APPLICATION_JSON).content("{\"newQuantity\":16}"))
        .andExpect(status().isConflict());
    mockMvc.perform(post("/api/requests/3/increase")
            .contentType(MediaType.APPLICATION_JSON).content("{\"newQuantity\":12}"))
        .andExpect(status().isConflict());
    mockMvc.perform(post("/api/requests/10/increase")
            .contentType(MediaType.APPLICATION_JSON).content("{\"newQuantity\":110}"))
        .andExpect(status().isBadRequest());
  }

  @Test
  void section43IssueFeesCustomRuleAndMonthlyReport() throws Exception {
    // Request #5 (subtotal 600,000, DOOR): handling 12,000, delivery 30,000, total 642,000, stock 400 -> 300
    mockMvc.perform(post("/api/requests/5/issue")
            .contentType(MediaType.APPLICATION_JSON)
            .content("{\"deliveryType\":\"DOOR\"}"))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.request.status").value("ISSUED"))
        .andExpect(jsonPath("$.request.handlingFee").value(12000))
        .andExpect(jsonPath("$.request.deliveryFee").value(30000))
        .andExpect(jsonPath("$.request.totalAmount").value(642000))
        .andExpect(jsonPath("$.request.issuedDate").value("2026-12-18"));

    mockMvc.perform(get("/api/materials"))
        .andExpect(jsonPath("$.materials[4].stockQuantity").value(300));

    // After ISSUED: cannot approve or increase -> 409
    mockMvc.perform(post("/api/requests/5/approve")).andExpect(status().isConflict());
    mockMvc.perform(post("/api/requests/5/increase")
            .contentType(MediaType.APPLICATION_JSON).content("{\"newQuantity\":110}"))
        .andExpect(status().isConflict());

    // Request #4 (subtotal 2,500,000 >= 1,500,000, DOOR): handling 50,000, delivery 0, total 2,550,000
    mockMvc.perform(post("/api/requests/4/issue")
            .contentType(MediaType.APPLICATION_JSON)
            .content("{\"deliveryType\":\"DOOR\"}"))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.request.handlingFee").value(50000))
        .andExpect(jsonPath("$.request.deliveryFee").value(0))
        .andExpect(jsonPath("$.request.totalAmount").value(2550000));

    // Custom rule: Request #8 (qty 40 > stock 30) -> 409, status stays APPROVED, stock stays 30
    mockMvc.perform(post("/api/requests/8/issue")
            .contentType(MediaType.APPLICATION_JSON)
            .content("{\"deliveryType\":\"PICKUP\"}"))
        .andExpect(status().isConflict());
    mockMvc.perform(get("/api/requests/8"))
        .andExpect(jsonPath("$.request.status").value("APPROVED"));

    // Invalid deliveryType -> 400; non-APPROVED #1 -> 409; missing #999 -> 404
    mockMvc.perform(post("/api/requests/9/issue")
            .contentType(MediaType.APPLICATION_JSON).content("{\"deliveryType\":\"DRONE\"}"))
        .andExpect(status().isBadRequest());
    mockMvc.perform(post("/api/requests/1/issue")).andExpect(status().isConflict());
    mockMvc.perform(post("/api/requests/999/issue")).andExpect(status().isNotFound());

    // Monthly report for 2026-12 (includes initial #13-#18 + newly issued #4 and #5 = 8 requests)
    mockMvc.perform(get("/api/reports/monthly").param("month", "2026-12"))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.totalRequests").value(8))
        .andExpect(jsonPath("$.totalAmount").value(11374000))
        .andExpect(jsonPath("$.categories", hasSize(3)))
        .andExpect(jsonPath("$.categories[0].category").value("OFFICE"))
        .andExpect(jsonPath("$.categories[0].requestCount").value(2))
        .andExpect(jsonPath("$.categories[1].category").value("CLEANING"))
        .andExpect(jsonPath("$.categories[1].requestCount").value(3))
        .andExpect(jsonPath("$.categories[2].category").value("IT"))
        .andExpect(jsonPath("$.categories[2].requestCount").value(3));

    // Missing or invalid month on report -> 400
    mockMvc.perform(get("/api/reports/monthly")).andExpect(status().isBadRequest());
    mockMvc.perform(get("/api/reports/monthly").param("month", "2026-13")).andExpect(status().isBadRequest());
  }
}
