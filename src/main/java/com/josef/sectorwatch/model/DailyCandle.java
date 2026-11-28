package com.josef.sectorwatch.model;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;
import java.time.LocalDate;

@Entity
@Table(uniqueConstraints = @UniqueConstraint(columnNames = { "trade_date", "symbol" }))
@Getter
@NoArgsConstructor
public class DailyCandle {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    private LocalDate tradeDate;
    private String symbol;

    @Column(precision = 12, scale = 2)
    private BigDecimal openPrice;

    @Column(precision = 12, scale = 2)
    private BigDecimal highPrice;

    @Column(precision = 12, scale = 2)
    private BigDecimal lowPrice;

    @Column(precision = 12, scale = 2)
    private BigDecimal closePrice;

    public DailyCandle(
            LocalDate tradeDate,
            String symbol,
            BigDecimal openPrice,
            BigDecimal highPrice,
            BigDecimal lowPrice,
            BigDecimal closePrice) {
        this.tradeDate = tradeDate;
        this.symbol = symbol;
        this.openPrice = openPrice;
        this.highPrice = highPrice;
        this.lowPrice = lowPrice;
        this.closePrice = closePrice;
    }
}
