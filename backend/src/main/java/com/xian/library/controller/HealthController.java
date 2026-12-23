package com.xian.library.controller;

import com.xian.library.common.Result;
import org.springframework.http.ResponseEntity;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;

import java.time.LocalDateTime;
import java.util.LinkedHashMap;
import java.util.Map;

@RestController
public class HealthController {

    private final JdbcTemplate jdbcTemplate;

    public HealthController(JdbcTemplate jdbcTemplate) {
        this.jdbcTemplate = jdbcTemplate;
    }

    /**
     * 部署验证接口：数据库可用返回 200，不可用返回 503；响应不包含账号、密码或连接串。
     */
    @GetMapping("/api/health")
    public ResponseEntity<Result<Map<String, Object>>> health() {
        Map<String, Object> data = new LinkedHashMap<>();
        data.put("time", LocalDateTime.now().toString());
        try {
            Integer probe = jdbcTemplate.queryForObject("SELECT 1", Integer.class);
            boolean up = probe != null && probe == 1;
            data.put("status", up ? "UP" : "DOWN");
            data.put("db", up ? "UP" : "DOWN");
            if (!up) {
                return ResponseEntity.status(503).body(Result.fail(503, "数据库不可用"));
            }
            return ResponseEntity.ok(Result.ok(data));
        } catch (Exception e) {
            data.put("status", "DOWN");
            data.put("db", "DOWN");
            return ResponseEntity.status(503).body(Result.fail(503, "数据库不可用"));
        }
    }
}
