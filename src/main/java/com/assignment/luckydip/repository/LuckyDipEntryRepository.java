package com.assignment.luckydip.repository;

import com.assignment.luckydip.entity.LuckyDipEntry;
import com.assignment.luckydip.enums.EntryStatus;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

public interface LuckyDipEntryRepository extends JpaRepository<LuckyDipEntry, Long> {

    @Query("""
            SELECT e FROM LuckyDipEntry e
            JOIN FETCH e.user
            JOIN FETCH e.luckyDip
            WHERE e.luckyDip.id = :luckyDipId AND e.user.id = :userId
            """)
    Optional<LuckyDipEntry> findByLuckyDipIdAndUserId(
            @Param("luckyDipId") Long luckyDipId,
            @Param("userId") Long userId);

    @Query("""
            SELECT e FROM LuckyDipEntry e
            JOIN FETCH e.user
            WHERE e.luckyDip.id = :luckyDipId AND e.status = :status
            ORDER BY e.createdAt ASC
            """)
    List<LuckyDipEntry> findByLuckyDipIdAndStatusOrderByCreatedAtAsc(
            @Param("luckyDipId") Long luckyDipId,
            @Param("status") EntryStatus status);

    long countByUserIdAndCreatedAtAfter(Long userId, LocalDateTime createdAtAfter);

    @Query("""
            SELECT e FROM LuckyDipEntry e
            JOIN FETCH e.user u
            WHERE e.luckyDip.id = :luckyDipId
              AND e.status = :entryStatus
              AND e.score IS NOT NULL
              AND e.user.id NOT IN (
                  SELECT wh.user.id FROM WinnerHistory wh
                  WHERE wh.luckyDip.id = :luckyDipId
              )
            ORDER BY e.score DESC
            """)
    List<LuckyDipEntry> findEligibleEntriesForWinnerSelection(
            @Param("luckyDipId") Long luckyDipId,
            @Param("entryStatus") EntryStatus entryStatus);

    @Query("""
            SELECT e FROM LuckyDipEntry e
            JOIN FETCH e.user u
            WHERE e.luckyDip.id = :luckyDipId
              AND e.status = :entryStatus
              AND e.score IS NOT NULL
              AND e.user.id NOT IN (
                  SELECT wh.user.id FROM WinnerHistory wh
                  WHERE wh.luckyDip.id = :luckyDipId
              )
              AND e.user.id NOT IN :excludedUserIds
            ORDER BY e.score DESC
            """)
    List<LuckyDipEntry> findEligibleEntriesForWinnerSelectionExcludingUsers(
            @Param("luckyDipId") Long luckyDipId,
            @Param("entryStatus") EntryStatus entryStatus,
            @Param("excludedUserIds") List<Long> excludedUserIds);
}
