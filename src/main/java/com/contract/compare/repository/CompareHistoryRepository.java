package com.contract.compare.repository;

import com.contract.compare.entity.CompareHistory;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface CompareHistoryRepository extends JpaRepository<CompareHistory, Long> {
    
    Page<CompareHistory> findAllByOrderByCompareTimeDesc(Pageable pageable);
    
    List<CompareHistory> findTop10ByOrderByCompareTimeDesc();
}
