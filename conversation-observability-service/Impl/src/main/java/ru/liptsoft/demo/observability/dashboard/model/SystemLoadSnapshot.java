package ru.liptsoft.demo.observability.dashboard.model;

import lombok.Data;

@Data
public class SystemLoadSnapshot {
    private double processCpuLoadPercent;
    private double systemCpuLoadPercent;
    private long heapUsedBytes;
    private long heapCommittedBytes;
    private long heapMaxBytes;
}
