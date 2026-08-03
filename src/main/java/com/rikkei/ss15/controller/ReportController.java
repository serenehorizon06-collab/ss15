package com.rikkei.ss15.controller;

import com.rikkei.ss15.dto.report.RevenueResponse;
import com.rikkei.ss15.service.ReportService;
import lombok.RequiredArgsConstructor;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/reports")
@RequiredArgsConstructor
public class ReportController {

    private final ReportService reportService;

    @GetMapping("/revenue")
    @PreAuthorize("hasRole('ADMIN')")
    public RevenueResponse revenue(@RequestParam(defaultValue = "month") String type) {
        return reportService.revenue(type);
    }
}
