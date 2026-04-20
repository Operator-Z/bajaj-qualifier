package com.bajaj.qualifier;

import com.bajaj.qualifier.service.WebhookService;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;

@SpringBootApplication
public class BajajQualifierApplication implements ApplicationRunner {
    private final WebhookService webhookService;

    public BajajQualifierApplication(WebhookService webhookService) {
        this.webhookService = webhookService;
    }

    public static void main(String[] args) {
        SpringApplication.run(BajajQualifierApplication.class, args);
    }

    /**
     * Triggered automatically on app startup via ApplicationRunner.
     * No controller/endpoint required — flow runs purely at boot time.
     */
    @Override
    public void run(ApplicationArguments args) {
        webhookService.execute();
    }
}
