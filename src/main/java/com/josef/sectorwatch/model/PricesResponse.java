package com.josef.sectorwatch.model;

import java.util.List;
import java.util.Map;

public record PricesResponse(
        Map<String, List<CandleDto>> candles,
        int pendingCount,
        long retryAfterSeconds) {
}
