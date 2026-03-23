package dev.cheng.githubapp.service;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import dev.cheng.githubapp.config.OpenAIProperties;
import dev.cheng.githubapp.dto.SensitiveInfoFinding;
import okhttp3.*;
import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.List;

@Service
public class OpenAIService {
    private final OpenAIProperties properties;
    private final OkHttpClient client;
    private final ObjectMapper objectMapper;

    public OpenAIService(OpenAIProperties properties) {
        this.properties = properties;
        this.client = new OkHttpClient.Builder()
                .connectTimeout(30, java.util.concurrent.TimeUnit.SECONDS)
                .readTimeout(60, java.util.concurrent.TimeUnit.SECONDS)
                .writeTimeout(30, java.util.concurrent.TimeUnit.SECONDS)
                .build();
        this.objectMapper = new ObjectMapper();
    }

    public List<SensitiveInfoFinding> analyzeCode(String diff) throws Exception {
        String prompt = "分析以下代码变更中的日志语句，检测是否记录了用户敏感个人信息。" +
                "敏感信息包括：姓名、身份证号、手机号、邮箱、地址等。" +
                "每个文件都提供了行号到position的映射关系（Line X -> Position Y）。" +
                "对于每个发现的问题，返回JSON数组格式：" +
                "[{\"filePath\": \"文件路径\", \"lineNumber\": 行号, \"position\": position值, \"logStatement\": \"日志语句\", \"reason\": \"泄漏原因\"}]" +
                "注意：必须根据映射关系找到对应的position值。" +
                "\n\n代码变更：\n" + diff;

        String requestBody = String.format(
                "{\"model\":\"%s\",\"messages\":[{\"role\":\"user\",\"content\":\"%s\"}]}",
                properties.getModel(),
                prompt.replace("\"", "\\\"").replace("\n", "\\n")
        );

        Request request = new Request.Builder()
                .url(properties.getBaseUrl() + "/chat/completions")
                .addHeader("Authorization", "Bearer " + properties.getKey())
                .addHeader("Content-Type", "application/json")
                .post(RequestBody.create(requestBody, MediaType.parse("application/json")))
                .build();

        try (Response response = client.newCall(request).execute()) {
            if (!response.isSuccessful()) {
                throw new RuntimeException("OpenAI API call failed: " + response.code());
            }

            String responseBody = response.body().string();
            JsonNode root = objectMapper.readTree(responseBody);
            String content = root.path("choices").get(0).path("message").path("content").asText();

            return parseFindings(content);
        }
    }

    private List<SensitiveInfoFinding> parseFindings(String content) {
        List<SensitiveInfoFinding> findings = new ArrayList<>();
        try {
            int start = content.indexOf('[');
            int end = content.lastIndexOf(']');
            if (start >= 0 && end > start) {
                String json = content.substring(start, end + 1);
                JsonNode array = objectMapper.readTree(json);
                for (JsonNode node : array) {
                    SensitiveInfoFinding finding = new SensitiveInfoFinding();
                    finding.setFilePath(node.path("filePath").asText());
                    finding.setLineNumber(node.path("lineNumber").asInt());
                    finding.setPosition(node.path("position").asInt());
                    finding.setLogStatement(node.path("logStatement").asText());
                    finding.setReason(node.path("reason").asText());
                    findings.add(finding);
                }
            }
        } catch (Exception e) {
            // Log parsing error but don't fail
        }
        return findings;
    }
}
