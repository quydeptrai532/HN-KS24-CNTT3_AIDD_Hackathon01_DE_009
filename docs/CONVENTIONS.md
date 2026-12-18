# Project Conventions (`stockroom-supply`)

## 1. Language & Naming
- **Code & Schema**: All new files, classes, methods, variables, endpoints, database tables, and columns must use clear, meaningful English names (`PascalCase` for Java classes/React components, `camelCase` for Java/JS methods & variables, `snake_case` for MySQL tables/columns).
- **UI Text**: User-facing labels, buttons, statuses, and feedback banners in React use Vietnamese matching the existing UI (`Chờ duyệt`, `Đã duyệt`, `Đã xuất`, `Từ chối`).
- **API Error Messages**: Clear English error messages returned as JSON `{ "error": "..." }` via `ApiException`.

## 2. Architecture & Layering
- **Backend (`backend/`)**: Java 17, Spring Boot 3.3.5, Spring Data JPA, MySQL 8.
  - `controller/`: HTTP mapping, request/query param binding, response wrapping only. No business rules or direct repository access.
  - `service/`: Business validation, state transitions, fee calculations, `@Transactional` boundaries on multi-table writes (`increaseQuantity`, `issueRequest`).
  - `repository/`: Spring Data JPA interfaces (`JpaRepository`).
  - `model/`: JPA entities and enums (`@Entity`, `@Table`).
  - `dto/`: Request/response payload classes.
- **Frontend (`frontend/`)**: React 18 + Vite 5.
  - All HTTP calls live in `frontend/src/api/requestsApi.js` using `parseResponse`.
  - UI components live in `frontend/src/` using the existing clean card/table/form styling in `frontend/src/styles.css`.

## 3. Core System Invariants (Verifiable)
- **System Date (`TODAY`)**: Never call `LocalDate.now()`. Always use `issueRequestService.getToday()` configured from `STOCKROOM_TODAY` (`2026-12-18`).
- **HTTP Error Mapping**:
  - `400 Bad Request`: Invalid/missing input, invalid `YYYY-MM-DD` or `YYYY-MM`, non-positive quantity, quantity not a multiple of `packSize`, `newQuantity <= currentQuantity`, `addedUnits > 60`, invalid `deliveryType`.
  - `404 Not Found`: Unknown `materialId` or `requestId`.
  - `409 Conflict`: Invalid status transition, `neededDate < TODAY`, modification count limit exceeded (`>= 3`), requested quantity exceeds `stockQuantity`, or insufficient stock at issue time.
- **Money**: All amounts and fees are integer VND (`int`).
- **Dataset Independence**: Never hardcode material IDs, request IDs, dates, or sample amounts. All logic must compute dynamically from database records.
- **Database Compatibility**: Keep `database/init.sql` unmodified. New tables (such as `quantity_increase_logs`) must be declared as JPA `@Entity` classes so `spring.jpa.hibernate.ddl-auto=update` creates them automatically after `init.sql` resets the database.

## 4. Verification & Git Hygiene
- Every feature step must be verified with:
  1. Backend unit/integration tests (`.\gradlew.bat test`) and live API calls against MySQL (`curl.exe`).
  2. Frontend production build (`npm run build`) with zero errors and manual/browser UI verification.
- Never commit `.env`, `backend/build/`, `backend/.gradle/`, `frontend/node_modules/`, or `frontend/dist/`.
- Keep `sample-agent.diff` completely unmodified.
