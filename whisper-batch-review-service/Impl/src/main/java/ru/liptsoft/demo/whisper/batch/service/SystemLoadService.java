package ru.liptsoft.demo.whisper.batch.service;

import com.sun.management.OperatingSystemMXBean;
import org.springframework.stereotype.Service;
import ru.liptsoft.demo.whisper.batch.internal.SystemLoadSnapshot;

import java.lang.management.ManagementFactory;
import java.lang.management.MemoryMXBean;
import java.lang.management.MemoryUsage;

@Service
public class SystemLoadService {
    public SystemLoadSnapshot snapshot() {
        MemoryMXBean memoryMXBean = ManagementFactory.getMemoryMXBean();
        MemoryUsage heapUsage = memoryMXBean.getHeapMemoryUsage();
        return new SystemLoadSnapshot(
                cpuLoadPercent(true),
                cpuLoadPercent(false),
                heapUsage.getUsed(),
                heapUsage.getCommitted(),
                heapUsage.getMax()
        );
    }

    private double cpuLoadPercent(boolean process) {
        java.lang.management.OperatingSystemMXBean bean = ManagementFactory.getOperatingSystemMXBean();
        if (bean instanceof OperatingSystemMXBean osBean) {
            double raw = process ? osBean.getProcessCpuLoad() : osBean.getCpuLoad();
            if (raw >= 0.0d) {
                return raw * 100.0d;
            }
        }
        return -1.0d;
    }
}
