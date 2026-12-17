package com.javabuilder.javabuilderdevops.controller;

import com.javabuilder.javabuilderdevops.dto.response.ApiResponse;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.Map;

@RestController
@RequestMapping("/api/v1/monitoring")
@Slf4j(topic = "MONITORING-CONTROLLER")
public class MonitoringController {

    @GetMapping("/error-500")
    public ApiResponse<Void> simulateInternalServerError() {
        log.error("Simulating HTTP 500 Internal Server Error");
        throw new IllegalStateException("Simulated 500 Internal Server Error for monitoring");
    }

    @GetMapping("/slow")
    public ApiResponse<Map<String, Object>> simulateSlowResponse(@RequestParam(defaultValue = "5500") long delayMs) throws InterruptedException {
        long clampedDelay = Math.max(delayMs, 0);
        log.warn("Simulating slow API response: delayMs={}", clampedDelay);

        Thread.sleep(clampedDelay);

        log.info("Slow API response completed: delayMs={}", clampedDelay);
        return ApiResponse.<Map<String, Object>>builder()
                .status(HttpStatus.OK.value())
                .message("Slow response completed")
                .data(Map.of("delayMs", clampedDelay))
                .build();
    }
}
