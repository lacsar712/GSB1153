package com.accountsystem.controller;

import com.accountsystem.common.Result;
import com.accountsystem.entity.User;
import com.accountsystem.service.StatisticsService;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDate;
import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/statistics")
public class StatisticsController {
    
    private final StatisticsService statisticsService;
    
    public StatisticsController(StatisticsService statisticsService) {
        this.statisticsService = statisticsService;
    }
    
    @GetMapping("/overview")
    public Result<Map<String, Object>> getOverview(@AuthenticationPrincipal User currentUser) {
        Map<String, Object> overview = statisticsService.getOverview(currentUser.getId());
        return Result.success(overview);
    }
    
    @GetMapping("/by-category")
    public Result<Map<String, Object>> getByCategory(@AuthenticationPrincipal User currentUser,
                                                     @RequestParam(defaultValue = "2") Integer type) {
        Map<String, Object> stats = statisticsService.getByCategory(currentUser.getId(), type);
        return Result.success(stats);
    }
    
    @GetMapping("/monthly")
    public Result<List<Map<String, Object>>> getMonthlyStats(@AuthenticationPrincipal User currentUser,
                                                              @RequestParam(defaultValue = "6") Integer months) {
        List<Map<String, Object>> stats = statisticsService.getMonthlyStats(currentUser.getId(), months);
        return Result.success(stats);
    }
    
    @GetMapping("/by-date-range")
    public Result<Map<String, Object>> getByDateRange(@AuthenticationPrincipal User currentUser,
                                                      @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate startDate,
                                                      @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate endDate) {
        Map<String, Object> stats = statisticsService.getByDateRange(currentUser.getId(), startDate, endDate);
        return Result.success(stats);
    }
}
