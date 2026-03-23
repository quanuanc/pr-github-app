package dev.cheng.githubapp.service;

import dev.cheng.githubapp.dto.SensitiveInfoFinding;
import lombok.extern.slf4j.Slf4j;
import org.springframework.scheduling.annotation.Async;
import org.springframework.stereotype.Service;

import java.util.List;

@Service
@Slf4j
public class PRReviewService {
    private final GitHubService gitHubService;
    private final OpenAIService openAIService;

    public PRReviewService(GitHubService gitHubService, OpenAIService openAIService) {
        this.gitHubService = gitHubService;
        this.openAIService = openAIService;
    }

    @Async
    public void reviewPRAsync(String repoFullName, int prNumber, long installationId) {
        log.info("Starting async PR review for {}/#{}", repoFullName, prNumber);
        reviewPR(repoFullName, prNumber, installationId);
    }

    public void reviewPR(String repoFullName, int prNumber, long installationId) {
        try {
            String diff = gitHubService.getPRDiff(repoFullName, prNumber, installationId);
            List<SensitiveInfoFinding> findings = openAIService.analyzeCode(diff);

            if (!findings.isEmpty()) {
                gitHubService.postReview(repoFullName, prNumber, installationId, findings);
            }
        } catch (Exception e) {
            log.error("Failed to review PR {}/#{}", repoFullName, prNumber, e);
        }
    }
}
