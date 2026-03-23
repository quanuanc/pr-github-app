# CLAUDE.md

This file provides guidance to Claude Code (claude.ai/code) when working with code in this repository.

## Project Overview

GitHub App that automatically reviews pull requests for sensitive information leaks in log statements. Uses OpenAI API to analyze code diffs and posts review comments when issues are found.

## Development Commands

Build the project:
```bash
mvn clean install
```

Run the application:
```bash
mvn spring-boot:run
```

Run tests:
```bash
mvn test
```

Run a single test class:
```bash
mvn test -Dtest=ClassName
```

Run a single test method:
```bash
mvn test -Dtest=ClassName#methodName
```

Package the application:
```bash
mvn package
```

## Architecture

**Webhook Flow:**
1. GitHub sends webhook to `/webhook` endpoint when PR is opened/synchronized
2. `WebhookController` validates signature and extracts PR details
3. `PRReviewService` orchestrates the review process
4. `GitHubService` fetches PR diff using GitHub App authentication
5. `OpenAIService` analyzes diff for sensitive info (names, IDs, phones, emails, addresses)
6. `GitHubService` posts review comments if issues found

**GitHub App Authentication:**
- Uses JWT signed with private key for app-level auth (`GitHubAppAuthenticator`)
- Exchanges JWT for installation token to access specific repositories
- Token generation and GitHub API calls handled by `GitHubService`

**Key Dependencies:**
- `github-api` (1.321) - GitHub API client
- `jjwt` (0.12.5) - JWT generation for GitHub App auth
- `okhttp3` (4.12.0) - HTTP client for OpenAI API
- `bouncycastle` (1.78) - PEM private key parsing

## Configuration

Required environment variables in `application.yaml`:
- `GITHUB_APP_ID` - GitHub App ID
- `GITHUB_PRIVATE_KEY_PATH` - Path to GitHub App private key file
- `GITHUB_WEBHOOK_SECRET` - Webhook signature validation secret
- `OPENAI_API_KEY` - OpenAI API key
- OpenAI model: `gpt-5.1-codex-mini` (custom endpoint at `https://xcode.best/v1`)

## Key Details

- Java version: 21
- Spring Boot version: 3.5.12
- Package: `dev.cheng.githubapp`
- Main class: `GithubAppApplication`
