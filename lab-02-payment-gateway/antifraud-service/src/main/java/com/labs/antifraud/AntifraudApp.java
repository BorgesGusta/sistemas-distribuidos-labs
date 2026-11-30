package com.labs.antifraud;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.web.bind.annotation.*;
import java.util.Map;

@SpringBootApplication
@RestController
public class AntifraudApp {
    public static void main(String[] args) { SpringApplication.run(AntifraudApp.class, args); }

    @PostMapping("/analyze")
    public Map<String, Object> analyze(@RequestBody Map<String, Object> payload) throws InterruptedException {
        Thread.sleep(50);
        double amount = Double.parseDouble(payload.getOrDefault("amount", "0").toString());
        boolean approved = amount <= 5000.0;
        return Map.of("approved", approved, "riskScore", approved ? 12 : 95);
    }
}