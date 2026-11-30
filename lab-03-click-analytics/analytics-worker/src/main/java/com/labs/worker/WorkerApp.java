package com.labs.worker;
import org.springframework.amqp.core.Queue;
import org.springframework.amqp.rabbit.annotation.RabbitListener;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.context.annotation.Bean;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.scheduling.annotation.*;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.atomic.LongAdder;

@SpringBootApplication
@EnableScheduling
public class WorkerApp {
    private final JdbcTemplate jdbc;
    private final ConcurrentHashMap<Integer, LongAdder> buffer = new ConcurrentHashMap<>();

    public WorkerApp(JdbcTemplate jdbc) { this.jdbc = jdbc; }
    public static void main(String[] args) { SpringApplication.run(WorkerApp.class, args); }

    @Bean public Queue clicksQueue() { return new Queue("clicks.queue", true); }

    @RabbitListener(queues = "clicks.queue")
    public void onClick(String campaignId) {
        buffer.computeIfAbsent(Integer.parseInt(campaignId), k -> new LongAdder()).increment();
    }

    @Scheduled(fixedRate = 1000)
    public void flushToDatabase() {
        buffer.forEach((id, adder) -> {
            long count = adder.sumThenReset();
            if (count > 0) {
                jdbc.update("UPDATE campaign_stats SET clicks = clicks + ? WHERE campaign_id = ?", count, id);
            }
        });
    }
}