package com.stockroom.repository;

import com.stockroom.model.QuantityIncreaseLog;
import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;

public interface QuantityIncreaseLogRepository extends JpaRepository<QuantityIncreaseLog, Long> {
  List<QuantityIncreaseLog> findByRequestIdOrderByIdAsc(Long requestId);
}
