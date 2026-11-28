package com.josef.sectorwatch.model;

import java.math.BigDecimal;
import java.time.LocalDate;

public record CandleDto(
        LocalDate time,
        BigDecimal open,
        BigDecimal high,
        BigDecimal low,
        BigDecimal close) {

    public static CandleDto from(DailyCandle candle) {
        return new CandleDto(
                candle.getTradeDate(),
                candle.getOpenPrice(),
                candle.getHighPrice(),
                candle.getLowPrice(),
                candle.getClosePrice());
    }
}
