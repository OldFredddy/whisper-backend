const state = {
    clientId: null,
    jobs: new Map(),
    selectedJobId: null,
    currentJob: null,
    socket: null,
    wsConnected: false,
    reconnectTimer: null,
    refreshTimer: null,
    snapshot: null,
};

const STAGE_LABELS = {
    QUEUED: 'В очереди',
    SCANNING_DIRECTORY: 'Сканирование каталога',
    TRANSCRIBING: 'Транскрибация',
    SCORING_INTEREST: 'Оценка интересности',
    GENERATING_OVERVIEW: 'Генерация обзора',
    TRANSLATING_TO_RUSSIAN: 'Перевод на русский',
    WRITING_FILES: 'Запись txt-файлов',
    PACKAGING_RESULTS: 'Сборка артефактов',
    CANCELLING: 'Отмена',
    COMPLETED: 'Завершено',
    FAILED: 'Ошибка',
    CANCELLED: 'Отменено',
};

const STATUS_CLASS = {
    QUEUED: 'running',
    RUNNING: 'running',
    CANCEL_REQUESTED: 'warning',
    COMPLETED: 'success',
    COMPLETED_WITH_ERRORS: 'warning',
    FAILED: 'error',
    CANCELLED: 'neutral',
    SUCCESS: 'success',
    SKIPPED: 'warning',
};

const STATUS_LABELS = {
    QUEUED: 'Queued',
    RUNNING: 'Running',
    CANCEL_REQUESTED: 'Cancel requested',
    COMPLETED: 'Completed',
    COMPLETED_WITH_ERRORS: 'Completed with errors',
    FAILED: 'Failed',
    CANCELLED: 'Cancelled',
    SUCCESS: 'OK',
    SKIPPED: 'Skipped',
};

document.addEventListener('DOMContentLoaded', async () => {
    bindActions();
    await loadClientInfo();
    connectWebSocket();
    await refreshAll();
    window.setInterval(async () => {
        try {
            await refreshSnapshot();
            if (!state.wsConnected) {
                await refreshAll();
            }
        } catch (error) {
            console.error('Periodic refresh failed', error);
        }
    }, 10000);
});

function bindActions() {
    document.getElementById('job-form').addEventListener('submit', submitJob);
    document.getElementById('refresh-button').addEventListener('click', () => refreshAll().catch(showError));
}

async function loadClientInfo() {
    const info = await apiRequest('/api/v1/client-info');
    state.clientId = info.clientId || info.ipAddress || 'unknown';
    document.getElementById('client-id').textContent = state.clientId;
}

function connectWebSocket() {
    if (state.socket && (state.socket.readyState === WebSocket.OPEN || state.socket.readyState === WebSocket.CONNECTING)) {
        return;
    }

    const protocol = window.location.protocol === 'https:' ? 'wss:' : 'ws:';
    const url = `${protocol}//${window.location.host}/ws/progress`;
    const socket = new WebSocket(url);
    state.socket = socket;

    socket.onopen = () => {
        state.wsConnected = true;
        setWsStatus('Онлайн');
    };

    socket.onmessage = event => {
        try {
            const payload = JSON.parse(event.data);
            handleSocketPayload(payload);
        } catch (error) {
            console.error('Unable to parse WebSocket payload', error);
        }
    };

    socket.onclose = () => {
        state.wsConnected = false;
        setWsStatus('Отключён');
        scheduleReconnect();
    };

    socket.onerror = () => {
        state.wsConnected = false;
        setWsStatus('Ошибка');
    };
}

function handleSocketPayload(payload) {
    if (!payload || !payload.type) {
        return;
    }
    if (payload.type === 'CONNECTED') {
        setWsStatus('Онлайн');
        return;
    }
    if (payload.type === 'JOB_UPDATED' && payload.job) {
        if (payload.clientId && state.clientId && payload.clientId !== state.clientId) {
            return;
        }
        upsertJobSummary(payload.job);
        render();
        scheduleRefresh(payload.job.id);
    }
}

function scheduleReconnect() {
    if (state.reconnectTimer) {
        window.clearTimeout(state.reconnectTimer);
    }
    state.reconnectTimer = window.setTimeout(() => connectWebSocket(), 3000);
}

function scheduleRefresh(updatedJobId) {
    if (state.refreshTimer) {
        return;
    }
    state.refreshTimer = window.setTimeout(async () => {
        state.refreshTimer = null;
        try {
            await refreshJobs();
            if (!state.selectedJobId || state.selectedJobId === updatedJobId || !state.currentJob) {
                await refreshCurrentJob();
            }
            await refreshSnapshot();
            render();
        } catch (error) {
            console.error('Scheduled refresh failed', error);
        }
    }, 350);
}

async function refreshAll() {
    await refreshJobs();
    await Promise.all([refreshCurrentJob(), refreshSnapshot()]);
    render();
}

async function refreshJobs() {
    const jobs = await apiRequest('/api/v1/jobs');
    state.jobs.clear();
    (jobs || []).forEach(upsertJobSummary);

    if (state.selectedJobId && !state.jobs.has(state.selectedJobId)) {
        state.selectedJobId = null;
        state.currentJob = null;
    }
    if (!state.selectedJobId) {
        const firstJob = sortedJobs()[0];
        state.selectedJobId = firstJob ? firstJob.id : null;
    }
}

async function refreshCurrentJob() {
    if (!state.selectedJobId) {
        state.currentJob = null;
        return;
    }
    try {
        state.currentJob = await apiRequest(`/api/v1/jobs/${encodeURIComponent(state.selectedJobId)}`);
    } catch (error) {
        if (String(error.message || '').includes('404')) {
            state.currentJob = null;
        } else {
            throw error;
        }
    }
}

async function refreshSnapshot() {
    state.snapshot = await apiRequest('/api/internal/v1/snapshot');
    const running = state.snapshot?.runningJobs ?? 0;
    const cancelRequested = state.snapshot?.cancelRequestedJobs ?? 0;
    const queued = state.snapshot?.queuedJobs ?? 0;
    const sessions = state.snapshot?.activeWebSocketSessions ?? 0;
    document.getElementById('service-snapshot').textContent = `running ${running}${cancelRequested ? ` + cancel ${cancelRequested}` : ''} / queued ${queued} / ws ${sessions}`;
}

async function submitJob(event) {
    event.preventDefault();
    const button = document.getElementById('submit-button');
    button.disabled = true;
    showNotice('Отправляю задачу...', false);
    try {
        const payload = buildPayloadFromForm();
        const response = await apiRequest('/api/v1/jobs', {
            method: 'POST',
            headers: {
                'Content-Type': 'application/json',
            },
            body: JSON.stringify(payload),
        });
        state.selectedJobId = response.jobId;
        showNotice(`Задача создана: ${response.jobId}`);
        await refreshAll();
    } catch (error) {
        showError(error.message || 'Не удалось создать задачу');
    } finally {
        button.disabled = false;
    }
}

async function cancelJob(jobId) {
    if (!jobId) {
        return;
    }
    try {
        showNotice(`Запрашиваю отмену задачи ${shortId(jobId)}...`);
        const response = await apiRequest(`/api/v1/jobs/${encodeURIComponent(jobId)}/cancel`, {
            method: 'POST',
        });
        upsertJobSummary(response);
        if (state.selectedJobId === jobId) {
            state.currentJob = response;
        }
        render();
        showNotice(`Отмена запрошена для задачи ${shortId(jobId)}`);
    } catch (error) {
        showError(error.message || 'Не удалось отменить задачу');
    }
}

function buildPayloadFromForm() {
    const payload = {
        directoryPath: normalizeDirectoryInput(document.getElementById('directory-path').value.trim()),
        whisperModelSize: document.getElementById('whisper-model-size').value,
        llmModelPreset: document.getElementById('llm-model-preset').value,
        whisperInputMode: document.getElementById('whisper-input-mode').value,
        recursive: document.getElementById('recursive').checked,
        overwriteExisting: document.getElementById('overwrite-existing').checked,
        stopOnError: document.getElementById('stop-on-error').checked,
    };

    const interestingnessPrompt = document.getElementById('interestingness-prompt').value.trim();
    const summaryPrompt = document.getElementById('summary-prompt').value.trim();
    const translationPrompt = document.getElementById('translation-prompt').value.trim();

    if (interestingnessPrompt) {
        payload.interestingnessPrompt = interestingnessPrompt;
    }
    if (summaryPrompt) {
        payload.summaryPrompt = summaryPrompt;
    }
    if (translationPrompt) {
        payload.translationPrompt = translationPrompt;
    }
    return payload;
}

function normalizeDirectoryInput(rawValue) {
    if (!rawValue) {
        return rawValue;
    }
    let value = rawValue.trim();
    if (value.startsWith('"') && value.endsWith('"') && value.length > 1) {
        value = value.slice(1, -1).trim();
    }
    if (looksJsonEscapedWindowsPath(value)) {
        value = value.replace(/\\\\/g, '\\');
    }
    return value;
}

function looksJsonEscapedWindowsPath(value) {
    return value.startsWith('\\\\\\\\') || /^[A-Za-z]:\\\\/.test(value) || value.includes('\\\\\\\\');
}

function upsertJobSummary(job) {
    if (!job || !job.id) {
        return;
    }
    const previous = state.jobs.get(job.id) || {};
    state.jobs.set(job.id, {
        ...previous,
        ...job,
    });
}

function render() {
    const jobs = sortedJobs();
    document.getElementById('job-count').textContent = String(jobs.length);
    renderJobsList(jobs);

    if (state.selectedJobId && state.currentJob && state.currentJob.id === state.selectedJobId) {
        renderCurrentJob(state.currentJob);
        return;
    }

    if (state.selectedJobId && state.jobs.has(state.selectedJobId) && !state.currentJob) {
        renderCurrentJobLoading(state.jobs.get(state.selectedJobId));
        return;
    }

    const fallback = jobs[0];
    if (fallback) {
        renderCurrentJobLoading(fallback);
    } else {
        renderCurrentJob(null);
    }
}

function sortedJobs() {
    return Array.from(state.jobs.values()).sort((left, right) => {
        const leftTime = left.createdAt || '';
        const rightTime = right.createdAt || '';
        return rightTime.localeCompare(leftTime);
    });
}

function renderJobsList(jobs) {
    const container = document.getElementById('jobs-list');
    if (!jobs.length) {
        container.className = 'jobs-list empty-state';
        container.textContent = 'История задач пока пустая.';
        return;
    }
    container.className = 'jobs-list';
    container.innerHTML = jobs.map(job => `
        <article class="job-card ${job.id === state.selectedJobId ? 'active' : ''}" data-job-id="${escapeHtml(job.id)}">
            <div class="job-card-top">
                <div class="job-id">${escapeHtml(shortId(job.id))}</div>
                ${renderStatusPill(job.status)}
            </div>
            <p><strong>Stage:</strong> ${escapeHtml(stageLabel(job.stage))}</p>
            <p><strong>Progress:</strong> ${job.progressPercent || 0}%</p>
            <p><strong>Files:</strong> ${job.processedFiles || 0}/${job.totalFiles || 0}</p>
            <p class="muted">${escapeHtml(job.directoryPath || '')}</p>
            ${isCancellable(job) ? `<button class="tiny-button" data-cancel-id="${escapeHtml(job.id)}" type="button">Отменить</button>` : ''}
        </article>
    `).join('');

    container.querySelectorAll('.job-card').forEach(card => {
        card.addEventListener('click', async event => {
            if (event.target.matches('[data-cancel-id]')) {
                return;
            }
            state.selectedJobId = card.dataset.jobId;
            await refreshCurrentJob().catch(showError);
            render();
        });
    });
    container.querySelectorAll('[data-cancel-id]').forEach(button => {
        button.addEventListener('click', event => {
            event.stopPropagation();
            cancelJob(button.dataset.cancelId).catch(showError);
        });
    });
}

function renderCurrentJob(job) {
    const container = document.getElementById('current-job');
    if (!job) {
        container.className = 'current-job empty-state';
        container.textContent = 'Пока нет задач. Создай первую слева.';
        return;
    }
    container.className = 'current-job';

    const artifacts = Array.isArray(job.artifacts) ? job.artifacts : [];
    const files = Array.isArray(job.files) ? job.files : [];
    const zipButton = job.zipDownloadUrl
        ? `<a class="download-button" href="${escapeHtml(job.zipDownloadUrl)}">Скачать ZIP</a>`
        : '';
    const cancelButton = isCancellable(job)
        ? `<button class="ghost-button" type="button" id="cancel-current-job">Отменить задачу</button>`
        : '';

    container.innerHTML = `
        <div class="job-summary">
            <div class="progress-card">
                <div class="progress-row">
                    <div>
                        <div class="summary-title">${escapeHtml(stageLabel(job.stage))}</div>
                        <div class="muted">${escapeHtml(job.message || 'Нет дополнительного статуса')}</div>
                    </div>
                    ${renderStatusPill(job.status)}
                </div>
                <div class="progress-bar">
                    <div class="progress-fill" style="width:${Math.max(0, Math.min(job.progressPercent || 0, 100))}%"></div>
                </div>
                <div class="progress-row">
                    <span>${job.processedFiles || 0} / ${job.totalFiles || 0} файлов</span>
                    <strong>${job.progressPercent || 0}%</strong>
                </div>
                <div class="actions-row">${cancelButton}${zipButton}</div>
            </div>

            <div class="job-meta-grid">
                <div class="meta-card">
                    <div class="meta-title">Каталог</div>
                    <div class="meta-value">${escapeHtml(job.directoryPath || '—')}</div>
                </div>
                <div class="meta-card">
                    <div class="meta-title">Whisper</div>
                    <div class="meta-value">${escapeHtml(job.whisperModelSize || '—')} / ${escapeHtml(job.whisperInputMode || '—')}</div>
                </div>
                <div class="meta-card">
                    <div class="meta-title">LLM preset</div>
                    <div class="meta-value">${escapeHtml(job.llmModelPreset || '—')}</div>
                </div>
                <div class="meta-card">
                    <div class="meta-title">Текущий файл</div>
                    <div class="meta-value">${escapeHtml(job.currentFileName || '—')}</div>
                </div>
                <div class="meta-card">
                    <div class="meta-title">Ошибки</div>
                    <div class="meta-value">${job.failedFiles || 0}</div>
                </div>
                <div class="meta-card">
                    <div class="meta-title">Output dir</div>
                    <div class="meta-value">${escapeHtml(job.outputDirectory || '—')}</div>
                </div>
            </div>

            <div class="section-block">
                <div class="section-title">Параметры задачи</div>
                <div class="job-tags">
                    <span class="tag">recursive: ${job.recursive ? 'true' : 'false'}</span>
                    <span class="tag">overwrite: ${job.overwriteExisting ? 'true' : 'false'}</span>
                    <span class="tag">stopOnError: ${job.stopOnError ? 'true' : 'false'}</span>
                    ${job.cancelRequested ? '<span class="tag tag-warn">cancel requested</span>' : ''}
                </div>
            </div>

            <div class="section-block">
                <div class="section-title">Артефакты</div>
                ${renderPreviewNote(job.displayedArtifactCount, job.totalArtifactCount, job.artifactsTruncated, 'артефактов')}
                <div class="artifact-list">
                    ${artifacts.length ? artifacts.map(renderArtifactCard).join('') : '<div class="artifact-card muted">Артефакты ещё не готовы.</div>'}
                </div>
            </div>

            <div class="section-block">
                <div class="section-title">Результаты по файлам</div>
                ${renderPreviewNote(job.displayedFileResultCount, job.totalFileResultCount, job.filesTruncated, 'файлов')}
                ${files.length ? renderFilesTable(files) : '<div class="file-table-wrap muted">Файлы ещё не обработаны.</div>'}
            </div>
        </div>
    `;

    const cancelButtonElement = document.getElementById('cancel-current-job');
    if (cancelButtonElement) {
        cancelButtonElement.addEventListener('click', () => cancelJob(job.id).catch(showError));
    }
}

function renderCurrentJobLoading(jobSummary) {
    const container = document.getElementById('current-job');
    container.className = 'current-job';
    container.innerHTML = `
        <div class="progress-card">
            <div class="progress-row">
                <div>
                    <div class="summary-title">${escapeHtml(stageLabel(jobSummary.stage))}</div>
                    <div class="muted">Детали задачи догружаются...</div>
                </div>
                ${renderStatusPill(jobSummary.status)}
            </div>
            <div class="progress-bar">
                <div class="progress-fill" style="width:${Math.max(0, Math.min(jobSummary.progressPercent || 0, 100))}%"></div>
            </div>
            <div class="progress-row">
                <span>${jobSummary.processedFiles || 0} / ${jobSummary.totalFiles || 0} файлов</span>
                <strong>${jobSummary.progressPercent || 0}%</strong>
            </div>
        </div>
    `;
}

function renderPreviewNote(displayed, total, truncated, noun) {
    if (!truncated) {
        return '';
    }
    return `<div class="preview-note">Показаны последние ${displayed || 0} из ${total || 0} ${noun}. Остальные уже лежат в папке результатов и в ZIP.</div>`;
}

function renderArtifactCard(artifact) {
    return `
        <div class="artifact-card">
            <div class="summary-title">${escapeHtml(artifact.fileName || artifact.type || 'artifact')}</div>
            <div class="file-meta">${escapeHtml(artifact.relativePath || '')}</div>
            <div class="file-meta">${formatBytes(artifact.sizeBytes || 0)}</div>
            ${artifact.downloadUrl ? `<a class="download-button" href="${escapeHtml(artifact.downloadUrl)}">Скачать</a>` : ''}
        </div>
    `;
}

function renderFilesTable(files) {
    return `
        <div class="file-table-wrap">
            <table class="file-table">
                <thead>
                    <tr>
                        <th>Файл</th>
                        <th>Status</th>
                        <th>Score</th>
                        <th>Обзор</th>
                        <th>Перевод</th>
                        <th>Ошибка</th>
                    </tr>
                </thead>
                <tbody>
                    ${files.map(renderFileRow).join('')}
                </tbody>
            </table>
        </div>
    `;
}

function renderFileRow(file) {
    const overview = file.overviewDownloadUrl
        ? `<a href="${escapeHtml(file.overviewDownloadUrl)}">${escapeHtml(file.overviewFileName || 'Скачать')}</a>`
        : '—';
    const translation = file.translationDownloadUrl
        ? `<a href="${escapeHtml(file.translationDownloadUrl)}">${escapeHtml(file.translationFileName || 'Скачать')}</a>`
        : '—';
    const score = file.keywordMatchOverride
        ? `${file.interestingnessScore ?? '—'} <span class="tag tag-hit">keyword 100/100</span>`
        : `${file.interestingnessScore ?? '—'}`;
    return `
        <tr>
            <td>
                <div>${escapeHtml(file.sourceFileName || '—')}</div>
                <div class="file-meta">${escapeHtml(file.sourceRelativePath || '')}</div>
                ${file.matchedKeyword ? `<div class="file-meta">keyword: ${escapeHtml(file.matchedKeyword)}</div>` : ''}
            </td>
            <td>${renderStatusPill(file.status || 'QUEUED')}</td>
            <td>${score}</td>
            <td>${overview}</td>
            <td>${translation}</td>
            <td>${escapeHtml(file.errorMessage || '—')}</td>
        </tr>
    `;
}

function renderStatusPill(status) {
    const css = STATUS_CLASS[status] || 'warning';
    const label = STATUS_LABELS[status] || status || '—';
    return `<span class="status-pill ${css}">${escapeHtml(label)}</span>`;
}

function isCancellable(job) {
    return job && ['QUEUED', 'RUNNING', 'CANCEL_REQUESTED'].includes(job.status);
}

function stageLabel(stage) {
    return STAGE_LABELS[stage] || stage || '—';
}

function shortId(id) {
    return id && id.length > 12 ? `${id.slice(0, 8)}…${id.slice(-4)}` : id;
}

function formatBytes(bytes) {
    const value = Number(bytes || 0);
    if (value < 1024) {
        return `${value} B`;
    }
    const units = ['KB', 'MB', 'GB', 'TB'];
    let size = value / 1024;
    let unitIndex = 0;
    while (size >= 1024 && unitIndex < units.length - 1) {
        size /= 1024;
        unitIndex += 1;
    }
    return `${size.toFixed(1)} ${units[unitIndex]}`;
}

function setWsStatus(text) {
    document.getElementById('ws-status').textContent = text;
}

function showNotice(message, error = false) {
    const notice = document.getElementById('notice');
    notice.classList.remove('hidden');
    notice.classList.toggle('error', error);
    notice.textContent = message;
}

function showError(error) {
    showNotice(error && error.message ? error.message : String(error), true);
}

async function apiRequest(url, options) {
    const response = await fetch(url, options);
    const contentType = response.headers.get('content-type') || '';
    let body;
    if (contentType.includes('application/json')) {
        body = await response.json();
    } else {
        body = await response.text();
    }
    if (!response.ok) {
        const message = typeof body === 'string'
            ? body
            : (body && body.message) || response.statusText;
        throw new Error(message || `HTTP ${response.status}`);
    }
    return body;
}

function escapeHtml(value) {
    return String(value ?? '')
        .replaceAll('&', '&amp;')
        .replaceAll('<', '&lt;')
        .replaceAll('>', '&gt;')
        .replaceAll('"', '&quot;')
        .replaceAll("'", '&#39;');
}
