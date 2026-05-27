package com.assignment.luckydip.repository;

import com.assignment.luckydip.entity.WinnerHistory;
import com.assignment.luckydip.enums.WinnerStatus;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.Collection;
import java.util.List;
import java.util.Optional;

public interface WinnerHistoryRepository extends JpaRepository<WinnerHistory, Long> {

    List<WinnerHistory> findByLuckyDipIdAndStatus(Long luckyDipId, WinnerStatus status);

    Optional<WinnerHistory> findByLuckyDipIdAndUserIdAndStatus(
            Long luckyDipId, Long userId, WinnerStatus status);

    boolean existsByLuckyDipIdAndStatus(Long luckyDipId, WinnerStatus status);

    @Query("""
            SELECT wh FROM WinnerHistory wh
            JOIN FETCH wh.user
            WHERE wh.luckyDip.id IN :luckyDipIds
              AND wh.status = :status
            """)
    List<WinnerHistory> findByLuckyDipIdInAndStatus(
            @Param("luckyDipIds") List<Long> luckyDipIds,
            @Param("status") WinnerStatus status);

    @Query("""
            SELECT wh FROM WinnerHistory wh
            JOIN FETCH wh.user
            WHERE wh.luckyDip.id IN :luckyDipIds
              AND wh.status IN :statuses
            """)
    List<WinnerHistory> findByLuckyDipIdInAndStatusIn(
            @Param("luckyDipIds") List<Long> luckyDipIds,
            @Param("statuses") Collection<WinnerStatus> statuses);

    @Query("SELECT wh.user.id FROM WinnerHistory wh WHERE wh.luckyDip.id = :luckyDipId")
    List<Long> findUserIdsByLuckyDipId(@Param("luckyDipId") Long luckyDipId);
}
