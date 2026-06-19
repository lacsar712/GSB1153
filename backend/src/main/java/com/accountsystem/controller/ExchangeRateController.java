package com.accountsystem.controller;

import com.accountsystem.common.Result;
import com.accountsystem.service.ExchangeRateService;
import org.springframework.web.bind.annotation.*;

import java.math.BigDecimal;
import java.util.HashMap;
import java.util.Map;

@RestController
@RequestMapping("/api/exchange")
public class ExchangeRateController {
    
    private final ExchangeRateService exchangeRateService;
    
    public ExchangeRateController(ExchangeRateService exchangeRateService) {
        this.exchangeRateService = exchangeRateService;
    }
    
    @GetMapping("/rate")
    public Result<Map<String, Object>> getExchangeRate(
            @RequestParam(defaultValue = "CNY") String from,
            @RequestParam(defaultValue = "USD") String to) {
        BigDecimal rate = exchangeRateService.getExchangeRate(from, to);
        
        Map<String, Object> result = new HashMap<>();
        result.put("from", from);
        result.put("to", to);
        result.put("rate", rate);
        
        return Result.success(result);
    }
    
    @GetMapping("/convert")
    public Result<Map<String, Object>> convert(
            @RequestParam BigDecimal amount,
            @RequestParam(defaultValue = "CNY") String from,
            @RequestParam(defaultValue = "USD") String to) {
        BigDecimal rate = exchangeRateService.getExchangeRate(from, to);
        BigDecimal convertedAmount = amount.multiply(rate);
        
        Map<String, Object> result = new HashMap<>();
        result.put("originalAmount", amount);
        result.put("from", from);
        result.put("convertedAmount", convertedAmount);
        result.put("to", to);
        result.put("rate", rate);
        
        return Result.success(result);
    }
}
