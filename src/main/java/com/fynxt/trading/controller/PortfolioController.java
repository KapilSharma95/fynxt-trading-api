package com.fynxt.trading.controller;

import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import com.fynxt.trading.dto.AddPositionRequest;
import com.fynxt.trading.dto.PortfolioResponse;
import com.fynxt.trading.dto.SectorOverlapResponse;
import com.fynxt.trading.service.PortfolioService;

import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;

/**
 * REST endpoints for portfolio operations.
 *
 * GET  /api/portfolio/{traderId}                  — get holdings summary
 * GET  /api/portfolio/{traderId}/sector-overlap   — sector overlap analysis
 * POST /api/portfolio/{traderId}/positions        — directly add holdings
 */
@RestController
@RequestMapping("/api/portfolio")
@RequiredArgsConstructor
public class PortfolioController {

    private final PortfolioService portfolioService;

	/** 4 · Get a trader's portfolio. */
    @GetMapping("/{traderId}")
    public PortfolioResponse getPortfolio(@PathVariable String traderId) {
        return portfolioService.getPortfolio(traderId);
    }

    /** 5 · Sector overlap analysis. */
    @GetMapping("/{traderId}/sector-overlap")
    public SectorOverlapResponse getSectorOverlap(@PathVariable String traderId) {
        return portfolioService.getSectorOverlap(traderId);
    }

    /** 6 · Add stock directly to a trader's portfolio. Returns 201 Created. */
    @PostMapping("/{traderId}/positions")
    @ResponseStatus(HttpStatus.CREATED)
    public PortfolioResponse addPosition(
            @PathVariable String traderId,
            @Valid @RequestBody AddPositionRequest request) {
        return portfolioService.addPosition(traderId, request);
    }
}
