package dev.cheng.githubapp.service;

import dev.cheng.githubapp.config.GitHubAppProperties;
import dev.cheng.githubapp.dto.SensitiveInfoFinding;
import dev.cheng.githubapp.util.GitHubAppAuthenticator;
import org.kohsuke.github.*;
import org.springframework.stereotype.Service;

import java.util.List;

@Service
public class GitHubService {
    private final GitHubAppProperties properties;

    public GitHubService(GitHubAppProperties properties) {
        this.properties = properties;
    }

    public String getPRDiff(String repoFullName, int prNumber, long installationId) throws Exception {
        GitHub github = getGitHubForInstallation(installationId);
        GHRepository repo = github.getRepository(repoFullName);
        GHPullRequest pr = repo.getPullRequest(prNumber);

        StringBuilder diff = new StringBuilder();
        for (GHPullRequestFileDetail file : pr.listFiles()) {
            diff.append("File: ").append(file.getFilename()).append("\n");
            diff.append("Position mapping:\n");

            String patch = file.getPatch();
            if (patch != null) {
                String[] lines = patch.split("\n");
                int position = 0;
                int rightLineNumber = 0;

                for (String line : lines) {
                    if (line.startsWith("@@")) {
                        String[] parts = line.split(" ");
                        for (String part : parts) {
                            if (part.startsWith("+")) {
                                String[] range = part.substring(1).split(",");
                                rightLineNumber = Integer.parseInt(range[0]) - 1;
                                break;
                            }
                        }
                    } else if (!line.startsWith("-")) {
                        rightLineNumber++;
                        diff.append("Line ").append(rightLineNumber).append(" -> Position ").append(position).append("\n");
                    }
                    position++;
                }
            }

            diff.append("\nPatch:\n").append(patch).append("\n\n");
        }
        return diff.toString();
    }

    public void postReview(String repoFullName, int prNumber, long installationId,
                           List<SensitiveInfoFinding> findings) throws Exception {
        GitHub github = getGitHubForInstallation(installationId);
        GHRepository repo = github.getRepository(repoFullName);
        GHPullRequest pr = repo.getPullRequest(prNumber);

        GHPullRequestReviewBuilder reviewBuilder = pr.createReview()
                .event(GHPullRequestReviewEvent.REQUEST_CHANGES)
                .body("发现敏感信息泄漏，请修复后再提交。");

        for (SensitiveInfoFinding finding : findings) {
            if (finding.getPosition() != null) {
                reviewBuilder.comment(finding.getReason(), finding.getFilePath(), finding.getPosition());
            }
        }

        reviewBuilder.create();
    }

    private GitHub getGitHubForInstallation(long installationId) throws Exception {
        String jwt = GitHubAppAuthenticator.generateJWT(properties.getId(), properties.getPrivateKeyPath());
        GitHub app = new GitHubBuilder().withJwtToken(jwt).build();
        GHAppInstallation installation = app.getApp().getInstallationById(installationId);
        GHAppInstallationToken token = installation.createToken().create();
        return new GitHubBuilder().withAppInstallationToken(token.getToken()).build();
    }
}
