package com.fynxt.trading.dto;

import java.util.List;

public record SectorOverlapResponse(
        List<OverlapEntry> overlaps,
        String dominantBasket,
        String riskFlag
) {
    public record OverlapEntry(
            String basket,
            String overlap   // formatted as "60.00%"
    ) {}
}
