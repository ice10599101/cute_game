package com.ice.cute_game.controller;

import com.ice.cute_game.entity.Result;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.core.ParameterizedTypeReference;
import org.springframework.http.*;
import org.springframework.http.client.SimpleClientHttpRequestFactory;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.client.RestTemplate;
import org.springframework.web.util.UriComponentsBuilder;

import java.net.URI;
import java.util.Map;

@RestController
@RequestMapping("/api/stock")
@Tag(name = "股票数据", description = "股票数据分析代理接口")
public class StockController {

    private static final ParameterizedTypeReference<Map<String, Object>> MAP_TYPE =
            new ParameterizedTypeReference<>() {};

    @Value("${stock.service.url:http://localhost:8000}")
    private String stockServiceUrl;

    private final RestTemplate restTemplate;

    public StockController() {
        SimpleClientHttpRequestFactory factory = new SimpleClientHttpRequestFactory();
        factory.setConnectTimeout(5000);
        factory.setReadTimeout(60000);
        this.restTemplate = new RestTemplate(factory);
    }

    @GetMapping("/dates")
    @Operation(summary = "获取可用数据日期列表")
    public Result<?> getAvailableDates() {
        return proxyGet("/api/stocks/dates");
    }

    @GetMapping("/overview")
    @Operation(summary = "获取市场概况")
    public Result<?> getMarketOverview(@RequestParam String date) {
        return proxyGet("/api/stocks/overview?date=" + date);
    }

    @GetMapping("/search")
    @Operation(summary = "搜索股票")
    public Result<?> searchStocks(@RequestParam String date,
                                  @RequestParam(required = false) String keyword,
                                  @RequestParam(required = false, defaultValue = "close_change") String sort_by,
                                  @RequestParam(required = false, defaultValue = "desc") String sort_order,
                                  @RequestParam(required = false, defaultValue = "100") Integer limit) {
        UriComponentsBuilder builder = UriComponentsBuilder.fromUriString(stockServiceUrl + "/api/stocks/search")
                .queryParam("date", date)
                .queryParam("sort_by", sort_by)
                .queryParam("sort_order", sort_order)
                .queryParam("limit", limit);
        if (keyword != null && !keyword.isEmpty()) builder.queryParam("keyword", keyword);
        return proxyGetUri(builder.build().encode().toUri());
    }

    @GetMapping("/limit-up")
    @Operation(summary = "获取涨停复盘数据")
    public Result<?> getLimitUpAnalysis(@RequestParam String date) {
        return proxyGet("/api/stocks/limit-up?date=" + date);
    }

    @GetMapping("/limit-down")
    @Operation(summary = "获取跌停分析")
    public Result<?> getLimitDownAnalysis(@RequestParam String date) {
        return proxyGet("/api/stocks/limit-down?date=" + date);
    }

    @GetMapping("/sectors")
    @Operation(summary = "获取板块统计")
    public Result<?> getSectorStatistics(@RequestParam String date,
                                         @RequestParam(required = false, defaultValue = "20") Integer top_n) {
        return proxyGet("/api/stocks/sectors?date=" + date + "&top_n=" + top_n);
    }

    @GetMapping("/capital-flow")
    @Operation(summary = "获取资金流向")
    public Result<?> getCapitalFlow(@RequestParam String date,
                                    @RequestParam(required = false, defaultValue = "20") Integer top_n) {
        return proxyGet("/api/stocks/capital-flow?date=" + date + "&top_n=" + top_n);
    }

    @GetMapping("/index-quotes")
    @Operation(summary = "获取大盘指数行情")
    public Result<?> getIndexQuotes(@RequestParam String date) {
        return proxyGet("/api/stocks/index-quotes?date=" + date);
    }

    @GetMapping("/dragon-tiger")
    @Operation(summary = "获取龙虎榜数据")
    public Result<?> getDragonTiger(@RequestParam String date) {
        return proxyGet("/api/stocks/dragon-tiger?date=" + date);
    }

    @GetMapping("/margin-trading")
    @Operation(summary = "获取融资融券数据")
    public Result<?> getMarginTrading(@RequestParam String date,
                                      @RequestParam(required = false, defaultValue = "20") Integer top_n) {
        return proxyGet("/api/stocks/margin-trading?date=" + date + "&top_n=" + top_n);
    }

    @GetMapping("/strong-pool")
    @Operation(summary = "获取强势股池数据")
    public Result<?> getStrongPool(@RequestParam String date) {
        return proxyGet("/api/stocks/strong-pool?date=" + date);
    }

    @GetMapping("/block-trade")
    @Operation(summary = "获取大宗交易数据")
    public Result<?> getBlockTrade(@RequestParam String date) {
        return proxyGet("/api/stocks/block-trade?date=" + date);
    }

    @GetMapping("/market-sentiment")
    @Operation(summary = "获取市场情绪指标")
    public Result<?> getMarketSentiment(@RequestParam String date) {
        return proxyGet("/api/stocks/market-sentiment?date=" + date);
    }

    @GetMapping("/kline")
    @Operation(summary = "获取个股K线数据")
    public Result<?> getStockKline(@RequestParam String code,
                                   @RequestParam(required = false, defaultValue = "daily") String period,
                                   @RequestParam(required = false, defaultValue = "120") Integer limit) {
        return proxyGet("/api/stocks/kline?code=" + code + "&period=" + period + "&limit=" + limit);
    }

    @GetMapping("/intraday-changes")
    @Operation(summary = "获取盘中异动数据")
    public Result<?> getIntradayChanges() {
        return proxyGet("/api/stocks/intraday-changes");
    }

    @GetMapping("/previous-limit-up")
    @Operation(summary = "获取昨日涨停股池表现")
    public Result<?> getPreviousLimitUp(@RequestParam String date) {
        return proxyGet("/api/stocks/previous-limit-up?date=" + date);
    }

    @GetMapping("/dragon-tiger-statistic")
    @Operation(summary = "获取龙虎榜个股统计")
    public Result<?> getDragonTigerStatistic(@RequestParam String symbol) {
        return proxyGet("/api/stocks/dragon-tiger-statistic?symbol=" + symbol);
    }

    @GetMapping("/individual-fund-flow")
    @Operation(summary = "获取个股资金流向")
    public Result<?> getIndividualFundFlow(@RequestParam String code) {
        return proxyGet("/api/stocks/individual-fund-flow?code=" + code);
    }

    @GetMapping("/stock-diagnosis")
    @Operation(summary = "获取个股三维体检")
    public Result<?> getStockDiagnosis(@RequestParam String code) {
        return proxyGet("/api/stocks/stock-diagnosis?code=" + code);
    }

    @GetMapping("/sector-heatmap")
    @Operation(summary = "获取板块热力图数据")
    public Result<?> getSectorHeatmap(@RequestParam String date) {
        return proxyGet("/api/stocks/sector-heatmap?date=" + date);
    }

    @PostMapping("/download/daily-stock")
    @Operation(summary = "下载股票日线数据")
    public Result<?> downloadDailyStock(@RequestBody Map<String, Object> body) {
        return proxyPost("/api/download/daily-stock", body);
    }

    @GetMapping("/download/task-status")
    @Operation(summary = "查询下载任务状态")
    public Result<?> getTaskStatus(@RequestParam String task_id) {
        return proxyGet("/api/download/task-status?task_id=" + task_id);
    }

    @PostMapping("/reports/generate")
    @Operation(summary = "生成每日报告")
    public Result<?> generateReport(@RequestBody Map<String, Object> body) {
        return proxyPost("/api/reports/generate", body);
    }

    @GetMapping("/reports/list")
    @Operation(summary = "获取报告列表")
    public Result<?> getReportList(@RequestParam(required = false, defaultValue = "30") Integer limit) {
        return proxyGet("/api/reports/list?limit=" + limit);
    }

    @GetMapping("/reports/detail")
    @Operation(summary = "获取报告详情")
    public Result<?> getReportDetail(@RequestParam String date) {
        return proxyGet("/api/reports/detail?date=" + date);
    }

    @GetMapping("/watchlist/list")
    @Operation(summary = "获取自选股列表")
    public Result<?> getWatchlist(@RequestParam(required = false) String date) {
        String path = "/api/watchlist/list";
        if (date != null && !date.isEmpty()) path += "?date=" + date;
        return proxyGet(path);
    }

    @PostMapping("/watchlist/add")
    @Operation(summary = "添加自选股")
    public Result<?> addWatchlist(@RequestBody Map<String, Object> body) {
        return proxyPost("/api/watchlist/add", body);
    }

    @DeleteMapping("/watchlist/remove")
    @Operation(summary = "删除自选股")
    public Result<?> removeWatchlist(@RequestParam String code) {
        return proxyDelete("/api/watchlist/remove?code=" + code);
    }

    @PutMapping("/watchlist/update")
    @Operation(summary = "更新自选股信息")
    public Result<?> updateWatchlist(@RequestBody Map<String, Object> body) {
        return proxyPut("/api/watchlist/update", body);
    }

    @GetMapping("/watchlist/alerts/check")
    @Operation(summary = "检查预警")
    public Result<?> checkAlerts(@RequestParam String date) {
        return proxyGet("/api/watchlist/alerts/check?date=" + date);
    }

    @GetMapping("/watchlist/alerts/logs")
    @Operation(summary = "获取预警日志")
    public Result<?> getAlertLogs(@RequestParam(required = false, defaultValue = "50") Integer limit) {
        return proxyGet("/api/watchlist/alerts/logs?limit=" + limit);
    }

    private Result<?> proxyGet(String path) {
        try {
            String url = path.startsWith("http") ? path : stockServiceUrl + path;
            ResponseEntity<Map<String, Object>> response = restTemplate.exchange(url, HttpMethod.GET, null, MAP_TYPE);
            return convertResponse(response.getBody());
        } catch (Exception e) {
            return Result.error("股票服务连接失败: " + e.getMessage());
        }
    }

    private Result<?> proxyGetUri(URI uri) {
        try {
            ResponseEntity<Map<String, Object>> response = restTemplate.exchange(uri, HttpMethod.GET, null, MAP_TYPE);
            return convertResponse(response.getBody());
        } catch (Exception e) {
            return Result.error("股票服务连接失败: " + e.getMessage());
        }
    }

    private Result<?> proxyPost(String path, Object body) {
        try {
            String url = stockServiceUrl + path;
            HttpHeaders headers = new HttpHeaders();
            headers.setContentType(MediaType.APPLICATION_JSON);
            HttpEntity<Object> entity = new HttpEntity<>(body, headers);
            ResponseEntity<Map<String, Object>> response = restTemplate.exchange(url, HttpMethod.POST, entity, MAP_TYPE);
            return convertResponse(response.getBody());
        } catch (Exception e) {
            return Result.error("股票服务连接失败: " + e.getMessage());
        }
    }

    private Result<?> proxyPut(String path, Object body) {
        try {
            String url = stockServiceUrl + path;
            HttpHeaders headers = new HttpHeaders();
            headers.setContentType(MediaType.APPLICATION_JSON);
            HttpEntity<Object> entity = new HttpEntity<>(body, headers);
            ResponseEntity<Map<String, Object>> response = restTemplate.exchange(url, HttpMethod.PUT, entity, MAP_TYPE);
            return convertResponse(response.getBody());
        } catch (Exception e) {
            return Result.error("股票服务连接失败: " + e.getMessage());
        }
    }

    private Result<?> proxyDelete(String path) {
        try {
            String url = stockServiceUrl + path;
            ResponseEntity<Map<String, Object>> response = restTemplate.exchange(url, HttpMethod.DELETE, null, MAP_TYPE);
            return convertResponse(response.getBody());
        } catch (Exception e) {
            return Result.error("股票服务连接失败: " + e.getMessage());
        }
    }

    @SuppressWarnings("unchecked")
    private Result<?> convertResponse(Map<String, Object> body) {
        if (body == null) return Result.error("股票服务无响应");
        Integer code = (Integer) body.get("code");
        String message = (String) body.get("message");
        Object data = body.get("data");
        if (code != null && (code == 0 || code == 200)) {
            return Result.success(data);
        }
        return Result.error(message != null ? message : "股票服务错误");
    }
}
