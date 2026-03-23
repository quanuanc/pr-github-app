package dev.cheng.githubapp.dto;

import lombok.Data;

@Data
public class SensitiveInfoFinding {
    private String filePath;
    private Integer lineNumber;
    private Integer position;
    private String logStatement;
    private String reason;
}
