package com.accountsystem.service;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.web.client.RestTemplate;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

@Service
public class ExchangeRateService {
    
    private static final Logger logger = LoggerFactory.getLogger(ExchangeRateService.class);
    
    @Value("${exchange.api.key}")
    private String apiKey;
    
    @Value("${exchange.api.base-url}")
    private String baseUrl;
    
    private final RestTemplate restTemplate = new RestTemplate();
    
    // 简单的缓存，避免频繁API调用
    private final Map<String, ExchangeRateCache> rateCache = new ConcurrentHashMap<>();
    private static final long CACHE_DURATION_MS = 3600000; // 1小时缓存
    
    /**
     * 获取汇率
     * @param fromCurrency 源货币
     * @param toCurrency 目标货币
     * @return 汇率
     */
    public BigDecimal getExchangeRate(String fromCurrency, String toCurrency) {
        if (fromCurrency.equals(toCurrency)) {
            return BigDecimal.ONE;
        }
        
        String cacheKey = fromCurrency + "_" + toCurrency;
        ExchangeRateCache cached = rateCache.get(cacheKey);
        
        if (cached != null && System.currentTimeMillis() - cached.timestamp < CACHE_DURATION_MS) {
            return cached.rate;
        }
        
        try {
            String url = String.format("%s/%s/latest/%s", baseUrl, apiKey, fromCurrency);
            @SuppressWarnings("unchecked")
            Map<String, Object> response = restTemplate.getForObject(url, Map.class);
            
            if (response != null && "success".equals(response.get("result"))) {
                @SuppressWarnings("unchecked")
                Map<String, Object> rates = (Map<String, Object>) response.get("conversion_rates");
                if (rates != null && rates.containsKey(toCurrency)) {
                    Object rateObj = rates.get(toCurrency);
                    BigDecimal rate;
                    if (rateObj instanceof Double) {
                        rate = BigDecimal.valueOf((Double) rateObj);
                    } else if (rateObj instanceof Integer) {
                        rate = BigDecimal.valueOf((Integer) rateObj);
                    } else {
                        rate = new BigDecimal(rateObj.toString());
                    }
                    
                    rateCache.put(cacheKey, new ExchangeRateCache(rate, System.currentTimeMillis()));
                    logger.info("获取汇率成功: {} -> {} = {}", fromCurrency, toCurrency, rate);
                    return rate;
                }
            }
        } catch (Exception e) {
            logger.error("获取汇率失败: {} -> {}", fromCurrency, toCurrency, e);
        }
        
        // 如果API调用失败，返回预设默认汇率
        return getDefaultRate(fromCurrency, toCurrency);
    }
    
    /**
     * 将金额换算为美元
     * @param amount 金额
     * @param fromCurrency 源货币
     * @return 美元金额和汇率
     */
    public ConversionResult convertToUsd(BigDecimal amount, String fromCurrency) {
        if ("USD".equals(fromCurrency)) {
            return new ConversionResult(amount, BigDecimal.ONE);
        }
        
        BigDecimal rate = getExchangeRate(fromCurrency, "USD");
        BigDecimal usdAmount = amount.multiply(rate).setScale(2, RoundingMode.HALF_UP);
        
        return new ConversionResult(usdAmount, rate);
    }
    
    /**
     * 获取默认汇率（当API不可用时使用）
     */
    private BigDecimal getDefaultRate(String fromCurrency, String toCurrency) {
        // 预设一些常用汇率
        if ("CNY".equals(fromCurrency) && "USD".equals(toCurrency)) {
            return new BigDecimal("0.14");
        }
        if ("USD".equals(fromCurrency) && "CNY".equals(toCurrency)) {
            return new BigDecimal("7.20");
        }
        if ("EUR".equals(fromCurrency) && "USD".equals(toCurrency)) {
            return new BigDecimal("1.08");
        }
        if ("GBP".equals(fromCurrency) && "USD".equals(toCurrency)) {
            return new BigDecimal("1.27");
        }
        if ("JPY".equals(fromCurrency) && "USD".equals(toCurrency)) {
            return new BigDecimal("0.0067");
        }
        return BigDecimal.ONE;
    }
    
    private static class ExchangeRateCache {
        BigDecimal rate;
        long timestamp;
        
        ExchangeRateCache(BigDecimal rate, long timestamp) {
            this.rate = rate;
            this.timestamp = timestamp;
        }
    }
    
    public static class ConversionResult {
        private final BigDecimal amount;
        private final BigDecimal rate;
        
        public ConversionResult(BigDecimal amount, BigDecimal rate) {
            this.amount = amount;
            this.rate = rate;
        }
        
        public BigDecimal getAmount() {
            return amount;
        }
        
        public BigDecimal getRate() {
            return rate;
        }
    }
}
