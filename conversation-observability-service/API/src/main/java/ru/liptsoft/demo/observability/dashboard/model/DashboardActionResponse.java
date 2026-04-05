package ru.liptsoft.demo.observability.dashboard.model;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.Instant;

@Data
@NoArgsConstructor
@AllArgsConstructor
@JsonIgnoreProperties(ignoreUnknown = true)
public class DashboardActionResponse {
    private Instant timestamp;
    private String targetType;
    private String targetId;
    private boolean success;
    private String message;
}
