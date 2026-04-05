package org.oldfr.whisper.faster.service;

import com.sun.management.OperatingSystemMXBean;
import org.springframework.stereotype.Service;

import java.lang.management.ManagementFactory;
import java.lang.management.MemoryMXBean;

@Service
public class SystemLoadService {
    private final MemoryMXBean memoryMXBean = ManagementFactory.getMemoryMXBean();
    private final OperatingSystemMXBean operatingSystemMXBean;

    public SystemLoadService() {
        OperatingSystemMXBean bean = null;
        java.lang.management.OperatingSystemMXBean rawBean = ManagementFactory.getOperatingSystemMXBean();
        if (rawBean instanceof OperatingSystemMXBean castBean) {
            bean = castBean;
        }
        this.operatingSystemMXBean = bean;
    }

    public double processCpuLoadPercent() {
        if (operatingSystemMXBean == null) {
            return 0.0d;
        }
        double value = operatingSystemMXBean.getProcessCpuLoad();
        return value < 0.0d ? 0.0d : roundTwo(value * 100.0d);
    }

    public double systemCpuLoadPercent() {
        if (operatingSystemMXBean == null) {
            return 0.0d;
        }
        double value = operatingSystemMXBean.getCpuLoad();
        return value < 0.0d ? 0.0d : roundTwo(value * 100.0d);
    }

    public long heapUsedBytes() {
        return memoryMXBean.getHeapMemoryUsage().getUsed();
    }

    public long heapCommittedBytes() {
        return memoryMXBean.getHeapMemoryUsage().getCommitted();
    }

    public long heapMaxBytes() {
        return memoryMXBean.getHeapMemoryUsage().getMax();
    }

    private double roundTwo(double value) {
        return Math.round(value * 100.0d) / 100.0d;
    }
}
