const snapshotUrl = '/api/v1/dashboard/snapshot';
const batchCancelTemplate = (jobId) => `/api/v1/dashboard/batch/jobs/${encodeURIComponent(jobId)}/cancel`;
const whisperCancelTemplate = (taskId) => `/api/v1/dashboard/whisper/tasks/${encodeURIComponent(taskId)}/cancel`;
const pollMs = 3000;

const kpiGrid = document.getElementById('kpiGrid');
const batchStatus = document.getElementById('batchStatus');
const whisperStatus = document.getElementById('whisperStatus');
const batchReachability = document.getElementById('batchReachability');
const whisperReachability = document.getElementById('whisperReachability');
const warningsEl = document.getElementById('warnings');
const batchTable = document.getElementById('batchTable');
const whisperTable = document.getElementById('whisperTable');
const batchCountBadge = document.getElementById('batchCountBadge');
const whisperCountBadge = document.getElementById('whisperCountBadge');
const lastUpdated = document.getElementById('lastUpdated');

function badgeClass(status) {
    const upper = String(status || '').toUpperCase();
    if (upper.includes('FAILED') || upper.includes('CANCELLED')) return 'status-pill bad';
    if (upper.includes('WITH_ERRORS') || upper.includes('CANCEL_REQUESTED') || upper.includes('CANCELLING') || upper.includes('QUEUED')) return 'status-pill warn';
    if (upper.includes('RUNNING') || upper.includes('TRANSCRIB') || upper.includes('TRANSLAT') || upper.includes('GENERAT')) return 'status-pill info';
    if (upper.includes('COMPLETED') || upper === 'OK') return 'status-pill ok';
    return 'status-pill';
}

function formatDate(value) {
    if (!value) return '—';
    const date = new Date(value);
    return Number.isNaN(date.getTime()) ? value : date.toLocaleString('ru-RU');
}

function formatNumber(value) {
    if (value === null || value === undefined) return '—';
    return new Intl.NumberFormat('ru-RU').format(value);
}

function formatPercent(value) {
    if (value === null || value === undefined) return '—';
    return `${Number(value).toFixed(2)}%`;
}

function renderKpis(aggregated) {
    const items = [
        ['Уникальных IP', formatNumber(aggregated.uniqueIpCount)],
        ['Web sessions', formatNumber(aggregated.activeWebSessions)],
        ['Batch jobs', formatNumber(aggregated.batchTotalJobs)],
        ['Whisper tasks', formatNumber(aggregated.whisperTotalTasks)],
        ['Обработано файлов', formatNumber(aggregated.totalProcessedFiles)],
        ['Сохранено txt', formatNumber(aggregated.totalStoredTranscriptions)],
        ['Локальный CPU', formatPercent(aggregated.localSystemCpuLoadPercent)],
        ['Max CPU', formatPercent(aggregated.maxObservedSystemCpuLoadPercent)]
    ];
    kpiGrid.innerHTML = items.map(([label, value]) => `
        <article class="kpi-card">
            <span>${label}</span>
            <strong>${value}</strong>
        </article>
    `).join('');
}

function renderStatusPanel(target, data, extraRows = []) {
    const rows = [
        ['Base URL', data.baseUrl],
        ['Сообщение', data.message],
        ['Источник snapshot', formatDate(data.sourceTimestamp)],
        ['Всего элементов', formatNumber(data.totalItems)],
        ['Running', formatNumber(data.runningItems)],
        ['Queued', formatNumber(data.queuedItems)],
        ['Cancel requested', formatNumber(data.cancelRequestedItems)],
        ['Executor active', formatNumber(data.executorActiveCount)],
        ['Executor queue', formatNumber(data.executorQueueSize)],
        ['Process CPU', formatPercent(data.processCpuLoadPercent)],
        ['System CPU', formatPercent(data.systemCpuLoadPercent)],
        ['Heap used', formatNumber(data.heapUsedBytes)],
        ['Heap committed', formatNumber(data.heapCommittedBytes)]
    ].concat(extraRows);
    target.innerHTML = rows.map(([label, value]) => `
        <div class="kv">
            <span>${label}</span>
            <strong>${escapeHtml(value || '—')}</strong>
        </div>
    `).join('');
}

function renderWarnings(items) {
    if (!items || items.length === 0) {
        warningsEl.innerHTML = '<div class="small-text">Предупреждений нет.</div>';
        return;
    }
    warningsEl.innerHTML = items.map(item => `<div class="warning-item">${escapeHtml(item)}</div>`).join('');
}

function escapeHtml(value) {
    return String(value || '')
        .replaceAll('&', '&amp;')
        .replaceAll('<', '&lt;')
        .replaceAll('>', '&gt;')
        .replaceAll('"', '&quot;')
        .replaceAll("'", '&#39;');
}

function canCancel(status) {
    const upper = String(status || '').toUpperCase();
    return ['QUEUED', 'RUNNING', 'CANCEL_REQUESTED'].includes(upper);
}

function renderBatchJobs(items) {
    batchCountBadge.textContent = formatNumber(items.length);
    if (!items.length) {
        batchTable.innerHTML = '<tr><td colspan="8" class="empty">Нет batch-задач.</td></tr>';
        return;
    }
    batchTable.innerHTML = items.map(item => {
        const percent = Math.max(0, Math.min(100, item.progressPercent || 0));
        return `
            <tr>
                <td><strong>${escapeHtml(item.id)}</strong><div class="small-text">${formatDate(item.createdAt)}</div></td>
                <td>${escapeHtml(item.clientId)}</td>
                <td><span class="${badgeClass(item.status)}">${escapeHtml(item.status)}</span></td>
                <td>${escapeHtml(item.stage || '—')}</td>
                <td>
                    <div class="progress-bar"><div class="progress-fill" style="width:${percent}%"></div></div>
                    <div class="progress-label">${percent}%</div>
                </td>
                <td><div>${item.processedFiles}/${item.totalFiles}</div><div class="small-text">errors: ${item.failedFiles}</div></td>
                <td><div>${escapeHtml(item.message || '—')}</div><div class="small-text">${escapeHtml(item.currentFileName || '')}</div></td>
                <td>${canCancel(item.status) ? `<button class="action-btn" data-kind="batch" data-id="${escapeHtml(item.id)}">Остановить</button>` : ''}</td>
            </tr>
        `;
    }).join('');
}

function renderExpandable(title, value) {
    if (!value) return '';
    return `
        <details class="expandable">
            <summary>${escapeHtml(title)}</summary>
            <pre class="mono-block">${escapeHtml(value)}</pre>
        </details>
    `;
}

function renderWhisperTasks(items) {
    whisperCountBadge.textContent = formatNumber(items.length);
    if (!items.length) {
        whisperTable.innerHTML = '<tr><td colspan="8" class="empty">Нет whisper-задач.</td></tr>';
        return;
    }
    whisperTable.innerHTML = items.map(item => {
        const meta = [
            item.language ? `lang: ${item.language}` : 'lang: auto',
            item.effectiveDevice ? `device: ${item.effectiveDevice}` : null,
            item.computeType ? `compute: ${item.computeType}` : null,
            item.threads ? `threads: ${item.threads}` : null
        ].filter(Boolean).join(' · ');
        const processMeta = [
            item.processAlive ? 'alive' : 'stopped',
            `pid: ${item.processId || '—'}`,
            `exit: ${item.exitCode ?? '—'}`
        ].join(' · ');
        return `
            <tr>
                <td><strong>${escapeHtml(item.id)}</strong><div class="small-text">${formatDate(item.createdAt)}</div></td>
                <td>${escapeHtml(item.clientIp)}</td>
                <td><span class="${badgeClass(item.status)}">${escapeHtml(item.status)}</span></td>
                <td><div>${escapeHtml(item.sourceFileName || '—')}</div><div class="small-text">${escapeHtml(item.sourcePath || '')}</div></td>
                <td><div>${escapeHtml(item.model || '—')}</div><div class="small-text">${escapeHtml(meta || '—')}</div></td>
                <td><div>${escapeHtml(processMeta)}</div><div class="small-text">${escapeHtml(item.outputFilePath || '')}</div></td>
                <td>
                    <div>${escapeHtml(item.message || '—')}</div>
                    ${renderExpandable('command', item.commandLine)}
                    ${renderExpandable('stdout / stderr tail', item.processOutputTail)}
                </td>
                <td>${canCancel(item.status) ? `<button class="action-btn" data-kind="whisper" data-id="${escapeHtml(item.id)}">Остановить</button>` : ''}</td>
            </tr>
        `;
    }).join('');
}

async function fetchSnapshot() {
    const response = await fetch(snapshotUrl, { cache: 'no-store' });
    if (!response.ok) {
        throw new Error(`HTTP ${response.status}`);
    }
    return response.json();
}

async function sendCancel(kind, id) {
    const url = kind === 'batch' ? batchCancelTemplate(id) : whisperCancelTemplate(id);
    const response = await fetch(url, { method: 'POST' });
    const data = await response.json().catch(() => ({}));
    if (!response.ok || data.success === false) {
        throw new Error(data.message || `HTTP ${response.status}`);
    }
    return data;
}

async function refresh() {
    try {
        const data = await fetchSnapshot();
        lastUpdated.textContent = formatDate(data.timestamp);
        renderKpis(data.aggregated || {});
        renderStatusPanel(batchStatus, data.batchService || {}, []);
        renderStatusPanel(whisperStatus, data.whisperService || {}, [
            ['Device', (data.whisperService || {}).configuredDevice],
            ['Compute type', (data.whisperService || {}).configuredComputeType],
            ['Threads', formatNumber((data.whisperService || {}).configuredThreads)],
            ['Output format', (data.whisperService || {}).configuredOutputFormat],
            ['Executable', (data.whisperService || {}).executablePath]
        ]);
        batchReachability.className = badgeClass((data.batchService || {}).reachable ? 'OK' : 'FAILED');
        batchReachability.textContent = (data.batchService || {}).reachable ? 'reachable' : 'unreachable';
        whisperReachability.className = badgeClass((data.whisperService || {}).reachable ? 'OK' : 'FAILED');
        whisperReachability.textContent = (data.whisperService || {}).reachable ? 'reachable' : 'unreachable';
        renderWarnings(data.warnings || []);
        renderBatchJobs(data.batchJobs || []);
        renderWhisperTasks(data.whisperTasks || []);
    } catch (error) {
        warningsEl.innerHTML = `<div class="warning-item">Не удалось получить snapshot: ${escapeHtml(error.message)}</div>`;
    }
}

document.addEventListener('click', async (event) => {
    const button = event.target.closest('.action-btn');
    if (!button) return;
    button.disabled = true;
    try {
        const result = await sendCancel(button.dataset.kind, button.dataset.id);
        alert(result.message || 'Команда выполнена.');
        await refresh();
    } catch (error) {
        alert(`Ошибка: ${error.message}`);
    } finally {
        button.disabled = false;
    }
});

refresh();
setInterval(refresh, pollMs);
