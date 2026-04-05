package ru.liptsoft.demo.whisper.batch.internal;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class SystemLoadSnapshot {
    private double processCpuLoadPercent;
    private double systemCpuLoadPercent;
    private long heapUsedBytes;
    private long heapCommittedBytes;
    private long heapMaxBytes;
}
