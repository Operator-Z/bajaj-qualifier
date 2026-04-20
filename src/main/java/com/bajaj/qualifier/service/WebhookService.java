package com.bajaj.qualifier.service;

import com.bajaj.qualifier.model.SubmitRequest;
import com.bajaj.qualifier.model.WebhookRequest;
import com.bajaj.qualifier.model.WebhookResponse;
import org.springframework.http.*;
import org.springframework.stereotype.Service;
import org.springframework.web.client.RestTemplate;

@Service
public class WebhookService {

    // ─── API Endpoints ────────────────────────────────────────────────────────
    private static final String GENERATE_URL =
            "https://bfhldevapigw.healthrx.co.in/hiring/generateWebhook/JAVA";

    // ─── Your Details ─────────────────────────────────────────────────────────
    private static final String NAME    = "Prajwal Zurange";
    private static final String REG_NO  = "ADT23SOCB1388";
    private static final String EMAIL   = "prajwalzurange3005@gmail.com";

    /**
     * SQL QUERY — Question 2 (regNo last 2 digits = 88, even)
     *
     * Problem: For each employee, count the number of employees in the SAME
     * department who are YOUNGER (i.e., have a later/greater DOB).
     *
     * Output columns : EMP_ID, FIRST_NAME, LAST_NAME, DEPARTMENT_NAME,
     *                  YOUNGER_EMPLOYEES_COUNT
     * Ordered by     : EMP_ID DESC
     */
    private static final String FINAL_SQL_QUERY =
            "SELECT " +
            "    e1.EMP_ID, " +
            "    e1.FIRST_NAME, " +
            "    e1.LAST_NAME, " +
            "    d.DEPARTMENT_NAME, " +
            "    COUNT(e2.EMP_ID) AS YOUNGER_EMPLOYEES_COUNT " +
            "FROM EMPLOYEE e1 " +
            "JOIN DEPARTMENT d ON e1.DEPARTMENT = d.DEPARTMENT_ID " +
            "LEFT JOIN EMPLOYEE e2 " +
            "    ON e1.DEPARTMENT = e2.DEPARTMENT " +
            "    AND e2.DOB > e1.DOB " +
            "GROUP BY e1.EMP_ID, e1.FIRST_NAME, e1.LAST_NAME, d.DEPARTMENT_NAME " +
            "ORDER BY e1.EMP_ID DESC";

    // ─── Max retries for submission ────────────────────────────────────────────
    private static final int MAX_RETRIES = 4;

    private final RestTemplate restTemplate;

    public WebhookService() {
        this.restTemplate = new RestTemplate();
    }

    /**
     * Main entry point — called once at application startup.
     */
    public void execute() {
        System.out.println("=== Bajaj Qualifier — Starting ===");

        // STEP 1: Generate Webhook
        WebhookResponse webhookResponse = generateWebhook();
        if (webhookResponse == null || webhookResponse.getWebhook() == null) {
            System.err.println("[ERROR] Failed to obtain webhook URL. Aborting.");
            return;
        }

        String webhookUrl  = webhookResponse.getWebhook();
        String accessToken = webhookResponse.getAccessToken();

        System.out.println("[INFO] Webhook URL   : " + webhookUrl);
        System.out.println("[INFO] Access Token  : " + accessToken);
        System.out.println("[INFO] SQL Query     : " + FINAL_SQL_QUERY);

        // STEP 2: Submit SQL Query (with retry)
        submitAnswer(webhookUrl, accessToken);

        System.out.println("=== Bajaj Qualifier — Done ===");
    }

    // ─── Step 1: POST to generateWebhook ──────────────────────────────────────
    private WebhookResponse generateWebhook() {
        try {
            System.out.println("[INFO] Calling generateWebhook...");

            HttpHeaders headers = new HttpHeaders();
            headers.setContentType(MediaType.APPLICATION_JSON);

            WebhookRequest requestBody = new WebhookRequest(NAME, REG_NO, EMAIL);
            HttpEntity<WebhookRequest> entity = new HttpEntity<>(requestBody, headers);

            ResponseEntity<WebhookResponse> response =
                    restTemplate.postForEntity(GENERATE_URL, entity, WebhookResponse.class);

            System.out.println("[INFO] generateWebhook status: " + response.getStatusCode());
            return response.getBody();

        } catch (Exception e) {
            System.err.println("[ERROR] generateWebhook failed: " + e.getMessage());
            return null;
        }
    }

    // ─── Step 2: POST finalQuery to webhook URL (with retry) ──────────────────
    private void submitAnswer(String webhookUrl, String accessToken) {
        SubmitRequest submitBody = new SubmitRequest(FINAL_SQL_QUERY);

        for (int attempt = 1; attempt <= MAX_RETRIES; attempt++) {
            try {
                System.out.println("[INFO] Submitting answer (attempt " + attempt + "/" + MAX_RETRIES + ")...");

                HttpHeaders headers = new HttpHeaders();
                headers.setContentType(MediaType.APPLICATION_JSON);
                // Authorization header — raw token as specified in the task
                headers.set("Authorization", accessToken);

                HttpEntity<SubmitRequest> entity = new HttpEntity<>(submitBody, headers);

                ResponseEntity<String> response =
                        restTemplate.postForEntity(webhookUrl, entity, String.class);

                System.out.println("[SUCCESS] Submission response (" + response.getStatusCode() + "): "
                        + response.getBody());

                // 2xx = success, no need to retry
                if (response.getStatusCode().is2xxSuccessful()) {
                    return;
                }

            } catch (Exception e) {
                System.err.println("[WARN] Attempt " + attempt + " failed: " + e.getMessage());

                if (attempt < MAX_RETRIES) {
                    try {
                        System.out.println("[INFO] Retrying in 2 seconds...");
                        Thread.sleep(2000);
                    } catch (InterruptedException ie) {
                        Thread.currentThread().interrupt();
                    }
                }
            }
        }

        System.err.println("[ERROR] All " + MAX_RETRIES + " submission attempts failed.");
    }
}
