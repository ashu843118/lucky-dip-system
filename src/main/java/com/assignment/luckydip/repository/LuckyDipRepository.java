package com.assignment.luckydip.repository;

import com.assignment.luckydip.entity.LuckyDip;
import com.assignment.luckydip.enums.LuckyDipStatus;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.LocalDateTime;
import java.util.List;

public interface LuckyDipRepository extends JpaRepository<LuckyDip, Long> {

    @Query("""
            SELECT ld FROM LuckyDip ld
            WHERE ld.status = :status
              AND ld.startTime < :currentStartTime
            ORDER BY ld.startTime DESC
            """)
    List<LuckyDip> findLastCompletedBeforeStartTime(
            @Param("status") LuckyDipStatus status,
            @Param("currentStartTime") LocalDateTime currentStartTime,
            Pageable pageable);

    @Query("""
            SELECT ld FROM LuckyDip ld
            WHERE ld.startTime < :currentStartTime
            ORDER BY ld.startTime DESC
            """)
    List<LuckyDip> findLastFiveBeforeStartTime(
            @Param("currentStartTime") LocalDateTime currentStartTime,
            Pageable pageable);
}
