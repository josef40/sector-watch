package com.josef.sectorwatch.service;

import com.josef.sectorwatch.model.CandleDto;
import com.josef.sectorwatch.model.DailyCandle;
import com.josef.sectorwatch.model.PricesResponse;
import com.josef.sectorwatch.repository.DailyCandleRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientResponseException;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.DayOfWeek;
import java.time.Duration;
import java.time.Instant;
import java.time.LocalDate;
import java.time.LocalTime;
import java.time.ZoneId;
import java.time.ZonedDateTime;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
public class AppService {

    public static final List<String> SYMBOLS = List.of(
            "XLK", "XLC", "XLV", "XLY", "XLP", "XLF", "XLRE", "XLE", "XLB", "XLU", "XLI");
    private static final ZoneId NEW_YORK = ZoneId.of("America/New_York");
    private static final int TARGET_CANDLES = 200;
    private static final int UPDATE_OUTPUT_SIZE = 30;
    private static final Duration RATE_LIMIT_COOLDOWN = Duration.ofSeconds(60);

    record TimeSeries(List<Bar> values, Integer code, String message) {
        record Bar(String datetime, String open, String high, String low, String close) {
        }
    }

    @Value("${twelvedata.api.key}")
    private String key;

    private final DailyCandleRepository repo;
    private final RestClient client = RestClient.create("https://api.twelvedata.com");
    private volatile Instant rateLimitedUntil = Instant.EPOCH;

    public synchronized PricesResponse getCandles() {
        ensureMinimumCandles();

        LocalDate lastClosed = lastClosedDay();
        Map<String, List<CandleDto>> bySymbol = repo.findAllBySymbolInOrderByTradeDateAsc(SYMBOLS).stream()
                .collect(Collectors.groupingBy(
                        DailyCandle::getSymbol,
                        Collectors.mapping(CandleDto::from, Collectors.toList())));

        Map<String, List<CandleDto>> result = new LinkedHashMap<>();
        int pendingCount = 0;
        for (String symbol : SYMBOLS) {
            List<CandleDto> candles = bySymbol.getOrDefault(symbol, List.of());
            boolean needsBackfill = candles.size() < TARGET_CANDLES;
            boolean needsUpdate = candles.isEmpty()
                    || candles.getLast().time().isBefore(lastClosed);
            if (needsBackfill || needsUpdate) {
                pendingCount++;
            }
            if (candles.size() > TARGET_CANDLES) {
                candles = candles.subList(candles.size() - TARGET_CANDLES, candles.size());
            }
            result.put(symbol, candles);
        }
        return new PricesResponse(result, pendingCount, remainingCooldownSeconds());
    }

    // fetch newest days for each symbol, skipping if we already have the last
    // closed day or if the symbol still needs initial backfill (handled by getCandles)
    public synchronized void update() {
        if (remainingCooldownSeconds() > 0) {
            return;
        }
        LocalDate lastClosed = lastClosedDay();
        for (String symbol : SYMBOLS) {
            if (repo.countBySymbol(symbol) < TARGET_CANDLES) {
                continue;
            }
            Optional<DailyCandle> latest = repo.findTopBySymbolOrderByTradeDateDesc(symbol);
            if (latest.isPresent() && !latest.get().getTradeDate().isBefore(lastClosed)) {
                continue;
            }
            if (!fetchAndSave(symbol, null, UPDATE_OUTPUT_SIZE)) {
                break;
            }
        }
    }

    // ensure at least TARGET_CANDLES trading days are stored per symbol
    private void ensureMinimumCandles() {
        if (remainingCooldownSeconds() > 0) {
            return;
        }
        for (String symbol : SYMBOLS) {
            long existing = repo.countBySymbol(symbol);
            if (existing >= TARGET_CANDLES) {
                continue;
            }
            int needed = (int) (TARGET_CANDLES - existing);
            LocalDate endDate = repo.findTopBySymbolOrderByTradeDateAsc(symbol)
                    .map(c -> c.getTradeDate().minusDays(1))
                    .orElse(null);
            // add 1 when fetching latest in case today's unclosed bar is returned and
            // skipped
            int outputSize = endDate == null ? needed + 1 : needed;
            if (!fetchAndSave(symbol, endDate, outputSize)) {
                break;
            }
        }
    }

    private boolean fetchAndSave(String symbol, LocalDate endDate, int outputSize) {
        LocalDate lastClosed = lastClosedDay();
        TimeSeries series;
        try {
            series = fetch(symbol, endDate, outputSize);
        } catch (RestClientResponseException ex) {
            if (ex.getStatusCode().value() == HttpStatus.TOO_MANY_REQUESTS.value()) {
                markRateLimited();
                return false;
            }
            throw ex;
        }

        if (series == null || series.values() == null) {
            if (isRateLimitResponse(series)) {
                markRateLimited();
                return false;
            }
            String msg = series == null ? "Empty response" : series.message();
            throw new IllegalStateException("Twelve Data (" + symbol + "): " + msg);
        }

        List<DailyCandle> toSave = new ArrayList<>();
        for (TimeSeries.Bar bar : series.values()) {
            LocalDate date = LocalDate.parse(bar.datetime());
            if (date.isAfter(lastClosed) || repo.existsBySymbolAndTradeDate(symbol, date)) {
                continue;
            }
            toSave.add(new DailyCandle(
                    date,
                    symbol,
                    price(bar.open()),
                    price(bar.high()),
                    price(bar.low()),
                    price(bar.close())));
        }
        if (!toSave.isEmpty()) {
            repo.saveAll(toSave);
        }
        return true;
    }

    private void markRateLimited() {
        rateLimitedUntil = Instant.now().plus(RATE_LIMIT_COOLDOWN);
    }

    private long remainingCooldownSeconds() {
        long seconds = Duration.between(Instant.now(), rateLimitedUntil).toSeconds();
        return Math.max(0, seconds);
    }

    private static boolean isRateLimitResponse(TimeSeries series) {
        if (series == null) {
            return false;
        }
        if (Integer.valueOf(HttpStatus.TOO_MANY_REQUESTS.value()).equals(series.code())) {
            return true;
        }
        String msg = series.message();
        return msg != null && msg.toLowerCase().contains("api credits");
    }

    private static BigDecimal price(String value) {
        return new BigDecimal(value).setScale(2, RoundingMode.HALF_UP);
    }

    private TimeSeries fetch(String symbol, LocalDate endDate, int outputSize) {
        return client.get()
                .uri(b -> {
                    b.path("/time_series")
                            .queryParam("symbol", symbol)
                            .queryParam("interval", "1day")
                            .queryParam("outputsize", outputSize)
                            .queryParam("apikey", key);
                    if (endDate != null) {
                        b.queryParam("end_date", endDate);
                    }
                    return b.build();
                })
                .retrieve()
                .body(TimeSeries.class);
    }

    // most recent weekday whose market close has passed (ignores holidays)
    private LocalDate lastClosedDay() {
        ZonedDateTime ny = ZonedDateTime.now(NEW_YORK);
        LocalDate day = ny.toLocalDate();
        if (ny.toLocalTime().isBefore(LocalTime.of(16, 30))) {
            day = day.minusDays(1);
        }
        while (day.getDayOfWeek() == DayOfWeek.SATURDAY || day.getDayOfWeek() == DayOfWeek.SUNDAY) {
            day = day.minusDays(1);
        }
        return day;
    }
}
