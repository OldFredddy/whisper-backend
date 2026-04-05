package ru.liptsoft.demo.observability.dashboard.service;

import com.sun.management.OperatingSystemMXBean;
import org.springframework.stereotype.Service;
import ru.liptsoft.demo.observability.dashboard.model.SystemLoadSnapshot;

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

    public SystemLoadSnapshot snapshot() {
        SystemLoadSnapshot snapshot = new SystemLoadSnapshot();
        snapshot.setProcessCpuLoadPercent(cpu(operatingSystemMXBean == null ? -1.0d : operatingSystemMXBean.getProcessCpuLoad()));
        snapshot.setSystemCpuLoadPercent(cpu(operatingSystemMXBean == null ? -1.0d : operatingSystemMXBean.getCpuLoad()));
        snapshot.setHeapUsedBytes(memoryMXBean.getHeapMemoryUsage().getUsed());
        snapshot.setHeapCommittedBytes(memoryMXBean.getHeapMemoryUsage().getCommitted());
        snapshot.setHeapMaxBytes(memoryMXBean.getHeapMemoryUsage().getMax());
        return snapshot;
    }

    private double cpu(double raw) {
        if (raw < 0.0d) {
            return 0.0d;
        }
        return Math.round(raw * 10000.0d) / 100.0d;
    }
}
