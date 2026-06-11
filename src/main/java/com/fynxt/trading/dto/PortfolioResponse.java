package com.fynxt.trading.dto;

import java.util.Map;

public record PortfolioResponse(
        String traderId,
        Map<String, Integer> positions,        // stock  → quantity
        Map<String, Integer> sectorBreakdown   // sector → total quantity
) {}
