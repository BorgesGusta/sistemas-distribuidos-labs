package com.labs.clickapi;
import org.springframework.amqp.core.Queue;
import org.springframework.amqp.rabbit.core.RabbitTemplate;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.context.annotation.Bean;
import org.springframework.http.ResponseEntity;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.web.bind.annotation.*;
import java.util.Map;

@SpringBootApplication
@RestController
public class ClickApiApp {
    private final JdbcTemplate jdbc;
    private final RabbitTemplate rabbit;
    private final boolean asyncMode;

    public ClickApiApp(JdbcTemplate jdbc, RabbitTemplate rabbit, @Value("${APP_ASYNC_MODE:false}") boolean asyncMode) {
        this.jdbc = jdbc; this.rabbit = rabbit; this.asyncMode = asyncMode;
    }

    public static void main(String[] args) { SpringApplication.run(ClickApiApp.class, args); }

    @Bean public Queue clicksQueue() { return new Queue("clicks.queue", true); }

    @PostMapping("/clicks/{id}")
    public ResponseEntity<Map<String, Object>> trackClick(@PathVariable int id) {
        if (asyncMode) {
            rabbit.convertAndSend("clicks.queue", String.valueOf(id));
            return ResponseEntity.accepted().body(Map.of("status", "QUEUED", "campaignId", id));
        }
        jdbc.update("UPDATE campaign_stats SET clicks = clicks + 1 WHERE campaign_id = ?", id);
        return ResponseEntity.ok(Map.of("status", "RECORDED_SYNC", "campaignId", id));
    }

    @GetMapping("/stats")
    public Object stats() {
        return jdbc.queryForList("SELECT campaign_id, clicks FROM campaign_stats ORDER BY campaign_id");
    }
}