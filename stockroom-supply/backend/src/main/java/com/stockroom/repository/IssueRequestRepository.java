package com.stockroom.repository;

import com.stockroom.model.IssueRequest;
import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;

public interface IssueRequestRepository extends JpaRepository<IssueRequest, Long> {
  List<IssueRequest> findAllByOrderByIdAsc();
}
