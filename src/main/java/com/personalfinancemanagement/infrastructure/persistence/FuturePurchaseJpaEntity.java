package com.personalfinancemanagement.infrastructure.persistence;

import com.personalfinancemanagement.application.futurepurchase.FuturePurchasePriority;
import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.math.BigDecimal;
import java.time.Instant;

@Entity
@Table(name = "future_purchases")
@Getter
@Setter
@NoArgsConstructor
public class FuturePurchaseJpaEntity {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "user_id", nullable = false)
    private UserJpaEntity user;

    @Column(nullable = false, length = 120)
    private String name;

    @Column(name = "estimated_price", nullable = false, precision = 14, scale = 2)
    private BigDecimal estimatedPrice;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 12)
    private FuturePurchasePriority priority;

    @Column(length = 1000)
    private String notes;

    @Column(name = "added_to_canvas", nullable = false)
    private boolean addedToCanvas;

    @Column(nullable = false)
    private boolean active = true;

    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt;

    @PrePersist
    void setCreatedAt() {
        if (createdAt == null) {
            createdAt = Instant.now();
        }
    }
}
