package ru.liptsoft.demo.whisper.batch.configuration;

import lombok.Data;
import org.springframework.boot.context.properties.ConfigurationProperties;
import ru.liptsoft.demo.whisper.batch.model.WhisperInputMode;

import java.math.BigDecimal;
import java.time.Duration;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

@Data
@ConfigurationProperties(prefix = "conversation-analysis")
public class BatchConversationAnalysisProperties {
    private Processing processing = new Processing();
    private Whisper whisper = new Whisper();
    private Ollama ollama = new Ollama();
    private Prompts prompts = new Prompts();
    private KeywordOverride keywordOverride = new KeywordOverride();

    @Data
    public static class Processing {
        private int maxParallelJobs = 1;
        private List<String> allowedExtensions = new ArrayList<>(List.of("wav"));
        private String outputDirectoryName = "_conversation_analysis";
        private boolean includeManifest = true;
        private boolean includeZipArchive = true;
        private boolean recursiveByDefault = false;
        private boolean overwriteExistingByDefault = true;
        private boolean stopOnErrorByDefault = false;
        private int maxFilesPerJob = 10_000;
        private boolean useJobSubdirectory = true;
        private int llmMaxInputCharacters = 48_000;
        private int filePreviewLimit = 5;
        private int artifactPreviewLimit = 5;
        private int externalStageHeartbeatSeconds = 15;
    }

    @Data
    public static class Whisper {
        private String baseUrl = "http://localhost:8020";
        private String pathEndpoint = "/api/v1/whisper/transcribe/path";
        private String uploadEndpoint = "/api/v1/whisper/transcribe/upload";
        private String internalTasksEndpoint = "/api/internal/v1/tasks";
        private WhisperInputMode inputMode = WhisperInputMode.PATH;
        private String defaultLanguage = "auto";
        private String defaultTask = "transcribe";
        private Integer defaultBeamSize = 5;
        private BigDecimal defaultTemperature;
        private String defaultInitialPrompt;
        private List<String> additionalArguments = new ArrayList<>();
        private String requestIdHeaderName = "X-Request-ID";
        private String forwardedForHeaderName = "X-Forwarded-For";
        private String pathFieldName = "path";
        private String parametersFieldName = "parameters";
        private String modelFieldName = "model";
        private String beamSizeFieldName = "beamSize";
        private String languageFieldName = "language";
        private String taskFieldName = "task";
        private String temperatureFieldName = "temperature";
        private String initialPromptFieldName = "initialPrompt";
        private String additionalArgumentsFieldName = "additionalArguments";
        private String uploadFilePartName = "file";
        private String uploadRequestPartName = "request";
        private Map<String, Object> defaultRequestFields = new LinkedHashMap<>();
        private List<String> responseTextJsonPointers = new ArrayList<>(List.of(
                "/text",
                "/transcription",
                "/content",
                "/data/text",
                "/result/text",
                "/response"
        ));
        private List<String> responsePathJsonPointers = new ArrayList<>(List.of(
                "/outputFilePath",
                "/transcriptionFilePath",
                "/textPath",
                "/txtPath",
                "/path",
                "/data/path",
                "/result/path"
        ));
        private List<PathMapping> pathMappings = new ArrayList<>();
        private String transcriptionFileCharset = "UTF-8";
        private Duration connectTimeout = Duration.ofSeconds(5);
        private Duration readTimeout = Duration.ofHours(6);
        private Duration recoveryPollDelay = Duration.ofSeconds(2);
        private int recoveryPollAttempts = 3;
    }

    @Data
    public static class PathMapping {
        private String remotePrefix;
        private String localPrefix;
    }

    @Data
    public static class Ollama {
        private String baseUrl = "http://localhost:11434";
        private String generateEndpoint = "/api/generate";
        private String ollamaDefaultModel = "llama3.1:8b";
        private String qwen3Model = "qwen3:8b";
        private String keepAlive = "15m";
        private double temperature = 0.2d;
        private int numCtx = 32_768;
        private boolean useStructuredScoreOutput = true;
        private Duration connectTimeout = Duration.ofSeconds(5);
        private Duration readTimeout = Duration.ofHours(2);
    }

    @Data
    public static class Prompts {
        private String interestingness = """
                Оцени эту транскрибацию на наличие полезной, значимой или потенциально интересной информации.
                Верни только JSON строго вида {"score": число от 0 до 100}.
                Никаких пояснений, текста до или после JSON не добавляй.
                """;
        private String summary = """
                Выпиши тезисно о чем беседовали и какие были темы разговора.
                Ответ дай на русском языке, кратко и по пунктам.
                """;
        private String translation = """
                Переведи этот разговор на русский язык.
                Сохрани смысл, порядок реплик и, если это возможно, разделение по говорящим.
                """;
    }

    @Data
    public static class KeywordOverride {
        private boolean enabled = true;
        private String jsonFile = "interest-keywords.json";
    }
}
