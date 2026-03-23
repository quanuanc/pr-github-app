package dev.cheng.githubapp.controller;

import com.fasterxml.jackson.databind.ObjectMapper;
import dev.cheng.githubapp.config.GitHubAppProperties;
import dev.cheng.githubapp.dto.WebhookPayload;
import dev.cheng.githubapp.service.PRReviewService;
import dev.cheng.githubapp.util.WebhookSignatureValidator;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/webhook")
@Slf4j
public class WebhookController {
    private final GitHubAppProperties properties;
    private final PRReviewService prReviewService;
    private final ObjectMapper objectMapper;

    public WebhookController(GitHubAppProperties properties, PRReviewService prReviewService) {
        this.properties = properties;
        this.prReviewService = prReviewService;
        this.objectMapper = new ObjectMapper();
    }

    @PostMapping
    public ResponseEntity<String> handleWebhook(
            @RequestHeader("X-Hub-Signature-256") String signature,
            @RequestBody String payload) {

        if (!WebhookSignatureValidator.validate(payload, signature, properties.getWebhookSecret())) {
            return ResponseEntity.status(401).body("Invalid signature");
        }

        try {
            WebhookPayload webhookPayload = objectMapper.readValue(payload, WebhookPayload.class);
            String action = webhookPayload.getAction();

            if (("opened".equals(action) || "synchronize".equals(action)) && webhookPayload.getPullRequest() != null) {
                String repoFullName = webhookPayload.getRepository().getFullName();
                int prNumber = webhookPayload.getPullRequest().getNumber();
                long installationId = webhookPayload.getInstallation().getId();

                prReviewService.reviewPRAsync(repoFullName, prNumber, installationId);
            }
        } catch (Exception e) {
            log.error("Error processing webhook request", e);
            return ResponseEntity.status(500).body("Error processing webhook");
        }

        return ResponseEntity.ok("OK");
    }
}
