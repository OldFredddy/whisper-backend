package org.oldfr.whisper.faster;

public final class EndpointConstants {
    public static final String API_ROOT_HTTP = "/api/v1/whisper";
    public static final String TRANSCRIBE_ROOT_HTTP = API_ROOT_HTTP + "/transcribe";
    public static final String UPLOAD_HTTP = "/upload";
    public static final String PATH_HTTP = "/path";
    public static final String HEALTH_HTTP = API_ROOT_HTTP + "/health";

    public static final String INTERNAL_API_ROOT_HTTP = "/api/internal/v1";
    public static final String INTERNAL_SNAPSHOT_HTTP = INTERNAL_API_ROOT_HTTP + "/snapshot";
    public static final String INTERNAL_TASKS_HTTP = INTERNAL_API_ROOT_HTTP + "/tasks";
    public static final String INTERNAL_TASK_ID_HTTP = "/{taskId}";
    public static final String INTERNAL_TASK_CANCEL_HTTP = INTERNAL_TASKS_HTTP + INTERNAL_TASK_ID_HTTP + "/cancel";

    private EndpointConstants() {
        throw new IllegalStateException("No instances");
    }
}
