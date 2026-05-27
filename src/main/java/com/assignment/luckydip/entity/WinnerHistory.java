package com.assignment.luckydip.entity;

import com.assignment.luckydip.enums.WinnerStatus;
import jakarta.persistence.*;
import lombok.*;
import org.hibernate.annotations.CreationTimestamp;
import org.hibernate.annotations.UpdateTimestamp;

import java.time.LocalDateTime;

@Entity
@Table(name = "winner_history", uniqueConstraints = {
        @UniqueConstraint(name = "uk_winner_lucky_dip_user", columnNames = {"lucky_dip_id", "user_id"})
})
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class WinnerHistory {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "lucky_dip_id", nullable = false)
    private LuckyDip luckyDip;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "user_id", nullable = false)
    private UserIdentity user;

    @Column(nullable = false)
    private Integer scoreAtSelection;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private WinnerStatus status;

    @Column(nullable = false)
    private LocalDateTime selectedAt;

    @Column(nullable = false)
    private LocalDateTime paymentExpiresAt;

    private LocalDateTime paymentCompletedAt;

    @CreationTimestamp
    @Column(nullable = false, updatable = false)
    private LocalDateTime createdAt;

    @UpdateTimestamp
    @Column(nullable = false)
    private LocalDateTime updatedAt;
}
