package com.stockroom.repository;

import com.stockroom.model.Material;
import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;

public interface MaterialRepository extends JpaRepository<Material, Long> {
  List<Material> findAllByOrderByIdAsc();
}
