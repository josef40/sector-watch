const descriptionsContainer = document.getElementById("descriptionsList");
const chartsContainer = document.getElementById("charts");
const updateButton = document.getElementById("updateButton");
const lastDateEl = document.getElementById("lastDate");
const syncStatusEl = document.getElementById("syncStatus");
const candleCountSelect = document.getElementById("candleCount");
const CANDLE_COUNT_STORAGE_KEY = "sectorWatch.candleCount";
let cooldownTimer = null;

const SECTORS = [
    {
        symbol: "XLK",
        name: "Information Technology",
        description: "Software, hardware, semiconductors, and IT services."
    },
    {
        symbol: "XLC",
        name: "Communication Services",
        description: "Telecom carriers, media, entertainment, and interactive media."
    },
    {
        symbol: "XLV",
        name: "Health Care",
        description: "Pharmaceuticals, biotechnology, medical devices, and healthcare providers."
    },
    {
        symbol: "XLY",
        name: "Consumer Discretionary",
        description: "Non-essential goods and services like autos, retail, travel, and leisure."
    },
    {
        symbol: "XLP",
        name: "Consumer Staples",
        description: "Everyday essentials like food, beverages, and household items."
    },
    {
        symbol: "XLF",
        name: "Financials",
        description: "Banks, insurance, asset managers, and financial services."
    },
    {
        symbol: "XLRE",
        name: "Real Estate",
        description: "Property development, management, and REITs."
    },
    {
        symbol: "XLE",
        name: "Energy",
        description: "Oil, gas, fuels, and energy equipment/services."
    },
    {
        symbol: "XLB",
        name: "Materials",
        description: "Chemicals, metals, mining, construction materials, and packaging."
    },
    {
        symbol: "XLU",
        name: "Utilities",
        description: "Electric, gas, and water providers."
    },
    {
        symbol: "XLI",
        name: "Industrials",
        description: "Aerospace, defense, machinery, construction, and transportation."
    }
];

const chartInstances = {};
let lastData = {};

function loadSavedCandleCount() {
    try {
        const saved = localStorage.getItem(CANDLE_COUNT_STORAGE_KEY);
        if (saved && Array.from(candleCountSelect.options).some((opt) => opt.value === saved)) {
            candleCountSelect.value = saved;
        }
    } catch {
        // Ignore storage errors
    }
}

function saveCandleCount() {
    try {
        localStorage.setItem(CANDLE_COUNT_STORAGE_KEY, candleCountSelect.value);
    } catch {
        // Ignore storage errors
    }
}

function renderDescriptions() {
    descriptionsContainer.replaceChildren(
        ...SECTORS.map((sector) => {
            const p = document.createElement("p");
            p.className = "description-item";

            const label = document.createElement("strong");
            label.textContent = `${sector.symbol} (${sector.name}): `;

            p.append(label, document.createTextNode(sector.description));
            return p;
        })
    );
}

function ensureCard(sector) {
    let box = document.getElementById(`chart-${sector.symbol}`);
    if (box) {
        return box;
    }

    const card = document.createElement("div");
    card.className = "chart-card";

    const title = document.createElement("h2");
    title.textContent = `${sector.symbol} — ${sector.name}`;

    box = document.createElement("div");
    box.className = "chart-box";
    box.id = `chart-${sector.symbol}`;

    card.append(title, box);
    chartsContainer.appendChild(card);
    return box;
}

function getOrCreateChart(sector) {
    if (chartInstances[sector.symbol]) {
        return chartInstances[sector.symbol];
    }

    const container = ensureCard(sector);
    const chart = LightweightCharts.createChart(container, {
        autoSize: true,
        handleScroll: false,
        handleScale: false,
        layout: {
            background: { color: "#1e293b" },
            textColor: "#94a3b8",
            fontFamily: "Inter, sans-serif"
        },
        grid: {
            vertLines: { visible: false },
            horzLines: { visible: false }
        },
        rightPriceScale: {
            visible: false,
            scaleMargins: {
                top: 0.2,
                bottom: 0.2
            }
        },
        timeScale: {
            visible: false,
            rightOffset: 12
        },
        crosshair: {
            mode: LightweightCharts.CrosshairMode.Normal
        }
    });

    const series = chart.addCandlestickSeries({
        upColor: "#22c55e",
        downColor: "#ef4444",
        borderVisible: false,
        wickUpColor: "#22c55e",
        wickDownColor: "#ef4444",
        priceLineVisible: false
    });

    chartInstances[sector.symbol] = { chart, series };
    return chartInstances[sector.symbol];
}

function render(data) {
    lastData = data;
    const limit = Number(candleCountSelect.value) || 100;
    let latestDate = null;

    SECTORS.forEach((sector) => {
        const { chart, series } = getOrCreateChart(sector);
        const allCandles = data[sector.symbol] ?? [];
        const candles = allCandles.slice(-limit).map((c) => ({
            time: c.time,
            open: Number(c.open),
            high: Number(c.high),
            low: Number(c.low),
            close: Number(c.close)
        }));
        if (candles.length > 0) {
            const symbolLatest = candles[candles.length - 1].time;
            if (!latestDate || symbolLatest > latestDate) {
                latestDate = symbolLatest;
            }
        }
        series.setData(candles);
        if (candles.length > 0) {
            const leftPad = Math.max(1, Math.round(candles.length * 0.03));
            const rightPad = Math.max(2, Math.round(candles.length * 0.06));
            chart.timeScale().setVisibleLogicalRange({
                from: -leftPad,
                to: candles.length + rightPad
            });
        }
    });

    lastDateEl.textContent = latestDate
        ? `Last updated: ${latestDate}`
        : "No data loaded yet";
}

function clearCooldownTimer() {
    if (cooldownTimer) {
        clearInterval(cooldownTimer);
        cooldownTimer = null;
    }
}

function showPendingReady(pendingCount) {
    const noun = pendingCount === 1 ? "sector" : "sectors";
    updateButton.disabled = false;
    updateButton.textContent = `Update (${pendingCount} left)`;
    syncStatusEl.textContent = `${pendingCount} ${noun} ready to pull — click Update.`;
}

function applySyncState(pendingCount = 0, retryAfterSeconds = 0) {
    clearCooldownTimer();

    if (pendingCount <= 0) {
        updateButton.disabled = false;
        updateButton.textContent = "Update";
        syncStatusEl.textContent = "";
        return;
    }

    if (retryAfterSeconds <= 0) {
        showPendingReady(pendingCount);
        return;
    }

    let remaining = retryAfterSeconds;
    const loadedCount = SECTORS.length - pendingCount;
    const updateCooldownUi = () => {
        if (remaining <= 0) {
            clearCooldownTimer();
            showPendingReady(pendingCount);
            return;
        }
        updateButton.disabled = true;
        updateButton.textContent = `Update (${remaining}s)`;
        syncStatusEl.textContent =
            `${loadedCount}/${SECTORS.length} sectors loaded — ${pendingCount} remaining. Ready in ${remaining}s.`;
        remaining -= 1;
    };

    updateCooldownUi();
    cooldownTimer = setInterval(updateCooldownUi, 1000);
}

async function request(url, method = "GET") {
    clearCooldownTimer();
    updateButton.disabled = true;
    updateButton.textContent = method === "POST" ? "Updating..." : "Loading...";

    try {
        const res = await fetch(url, { method });
        if (!res.ok) {
            throw new Error(`Request failed: ${res.status}`);
        }
        const payload = await res.json();
        render(payload.candles ?? {});
        applySyncState(payload.pendingCount ?? 0, payload.retryAfterSeconds ?? 0);
    } catch (err) {
        updateButton.disabled = false;
        updateButton.textContent = "Update";
        syncStatusEl.textContent = err.message;
        alert(err.message);
    }
}

candleCountSelect.addEventListener("change", () => {
    saveCandleCount();
    render(lastData);
});

updateButton.addEventListener("click", () => request("/prices/update", "POST"));

// Render descriptions and empty cards immediately, then load candle data
loadSavedCandleCount();
renderDescriptions();
SECTORS.forEach(ensureCard);
request("/prices");
