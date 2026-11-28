package com.josef.sectorwatch.repository;

import com.josef.sectorwatch.model.DailyCandle;
import org.springframework.data.jpa.repository.JpaRepository;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

public interface DailyCandleRepository extends JpaRepository<DailyCandle, Long> {

    boolean existsBySymbolAndTradeDate(String symbol, LocalDate tradeDate);

    List<DailyCandle> findAllBySymbolInOrderByTradeDateAsc(List<String> symbols);

    Optional<DailyCandle> findTopBySymbolOrderByTradeDateDesc(String symbol);

    Optional<DailyCandle> findTopBySymbolOrderByTradeDateAsc(String symbol);

    long countBySymbol(String symbol);
}
