
package com.ecommerce.api.promotion.infrastructure.adapter.output.persistence.entity;

import jakarta.persistence.*;

import lombok.AccessLevel;
import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;
import java.time.LocalDateTime;

/**
 * Representa la configuración promocional persistida.
 */
@Entity
@Table(name = "promotion_windows")
@Getter
@AllArgsConstructor
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class PromotionEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "promotion_window_id")
    private Long promotionWindowId;

    @Column(nullable = false, length = 120)
    private String name;

    @Column(name = "starts_at", nullable = false)
    private LocalDateTime startsAt;

    @Column(name = "ends_at", nullable = false)
    private LocalDateTime endsAt;

    @Column(
            name = "standard_discount_pct",
            precision = 5,
            scale = 2,
            nullable = false
    )
    private BigDecimal standardDiscountPct;

    @Column(
            name = "random_discount_pct",
            precision = 5,
            scale = 2,
            nullable = false
    )
    private BigDecimal randomDiscountPct;

    @Column(
            name = "frequent_customer_discount_pct",
            precision = 5,
            scale = 2,
            nullable = false
    )
    private BigDecimal frequentCustomerDiscountPct;
}
