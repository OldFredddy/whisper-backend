package ru.liptsoft.demo.observability.dashboard;

public final class EndpointConstants {
    public static final String API_ROOT = "/api/v1";
    public static final String DASHBOARD_ROOT = API_ROOT + "/dashboard";
    public static final String SNAPSHOT_PATH = DASHBOARD_ROOT + "/snapshot";
    public static final String BATCH_CANCEL_PATH = DASHBOARD_ROOT + "/batch/jobs/{jobId}/cancel";
    public static final String WHISPER_CANCEL_PATH = DASHBOARD_ROOT + "/whisper/tasks/{taskId}/cancel";

    private EndpointConstants() {
        throw new IllegalStateException("No instances");
    }
}
