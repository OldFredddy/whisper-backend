package ru.liptsoft.demo.whisper.batch;

public final class EndpointConstants {
    public static final String API_ROOT = "/api/v1";
    public static final String INTERNAL_API_ROOT = "/api/internal/v1";

    public static final String CLIENT_INFO_PATH = API_ROOT + "/client-info";
    public static final String JOBS_PATH = API_ROOT + "/jobs";
    public static final String JOB_ID = "/{jobId}";
    public static final String JOB_CANCEL_PATH = JOB_ID + "/cancel";
    public static final String JOB_ARTIFACT_DOWNLOAD_PATH = JOB_ID + "/artifacts/{artifactId}";

    public static final String INTERNAL_JOBS_PATH = INTERNAL_API_ROOT + "/jobs";
    public static final String INTERNAL_JOB_CANCEL_PATH = INTERNAL_JOBS_PATH + JOB_ID + "/cancel";
    public static final String INTERNAL_SNAPSHOT_PATH = INTERNAL_API_ROOT + "/snapshot";

    public static final String WEBSOCKET_PROGRESS_PATH = "/ws/progress";

    private EndpointConstants() {
        throw new IllegalStateException("No instances");
    }
}
