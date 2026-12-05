package com.example.expensemanager.data.repository;

import com.example.expensemanager.R;
import com.example.expensemanager.ExpenseApp;
import android.content.Context;

import androidx.annotation.Nullable;
import androidx.lifecycle.LiveData;

import com.example.expensemanager.data.local.AppDatabase;
import com.example.expensemanager.data.local.ExchangeRateDao;
import com.example.expensemanager.data.model.ExchangeRateEntity;
import com.example.expensemanager.util.AppExecutors;
import com.example.expensemanager.util.MoneyUtils;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStreamReader;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.net.HttpURLConnection;
import java.net.URL;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Fetches daily exchange rates (USD base for VND precision) and caches them in Room so offline
 * conversions keep working. Never invents a fallback rate of 1 when a rate is missing.
 */
public class ExchangeRateRepository extends BaseRepository {
    public static final long STALE_AFTER_MS = 24L * 60 * 60 * 1000;
    private static final String API_URL = "https://open.er-api.com/v6/latest/USD";
    private static final int TIMEOUT_MS = 8_000;
    private static final Pattern SUCCESS_PATTERN = Pattern.compile("\"result\"\\s*:\\s*\"success\"");
    private static final Pattern RATE_ENTRY_PATTERN =
            Pattern.compile("\"([A-Z]{3})\"\\s*:\\s*([0-9]+(?:\\.[0-9]+)?(?:[eE][+-]?[0-9]+)?)");

    // Dedicated network thread so HTTP timeouts never block database writes or UI actions.
    private static final ExecutorService NETWORK_EXECUTOR = Executors.newSingleThreadExecutor();
    private static volatile ExchangeRateRepository instance;

    private final ExchangeRateDao dao;
    private final AppExecutors appExecutors;

    public ExchangeRateRepository(AppDatabase db, AppExecutors executors) {
        super(db, executors);
        this.dao = db.exchangeRateDao();
        this.appExecutors = executors;
    }

    public static ExchangeRateRepository getInstance(Context context) {
        if (instance == null) {
            synchronized (ExchangeRateRepository.class) {
                if (instance == null) {
                    instance = new ExchangeRateRepository(
                            AppDatabase.getInstance(context), AppExecutors.getInstance());
                }
            }
        }
        return instance;
    }

    public LiveData<List<ExchangeRateEntity>> observeAll() {
        return dao.observeAll();
    }

    public static Map<String, ExchangeRateEntity> toMap(@Nullable List<ExchangeRateEntity> list) {
        Map<String, ExchangeRateEntity> map = new HashMap<>();
        if (list != null) {
            for (ExchangeRateEntity rate : list) {
                map.put(rate.currency, rate);
            }
        }
        return map;
    }

    public static boolean isStale(@Nullable ExchangeRateEntity rate, long nowMs) {
        return rate == null || (nowMs - rate.updatedAt) > STALE_AFTER_MS;
    }

    /** Refreshes in the background only if cached rates are missing or older than 24 hours. */
    public void refreshIfStale() {
        NETWORK_EXECUTOR.execute(() -> {
            long last = dao.lastUpdatedAt();
            if (last == 0 || (now() - last) > STALE_AFTER_MS) {
                try {
                    fetchAndSave();
                } catch (Exception ignored) {
                    // Offline or transient network error: cached rates (if any) stay untouched.
                }
            }
        });
    }

    /** Fetches fresh exchange rates now and delivers the update timestamp or error on the main thread. */
    public void refreshNow(@Nullable RepositoryCallback<Long> callback) {
        NETWORK_EXECUTOR.execute(() -> {
            try {
                long updatedAt = fetchAndSave();
                if (callback != null) {
                    appExecutors.main().execute(() -> callback.onSuccess(updatedAt));
                }
            } catch (Exception error) {
                if (callback != null) {
                    appExecutors.main().execute(() -> callback.onError(error));
                }
            }
        });
    }

    private long fetchAndSave() throws IOException {
        String body = downloadJson(API_URL);
        long timestamp = now();
        List<ExchangeRateEntity> rates = parseRatesJson(body, timestamp);
        db.runInTransaction(() -> dao.upsertAll(rates));
        return timestamp;
    }

    private static String downloadJson(String endpoint) throws IOException {
        HttpURLConnection conn = (HttpURLConnection) new URL(endpoint).openConnection();
        conn.setConnectTimeout(TIMEOUT_MS);
        conn.setReadTimeout(TIMEOUT_MS);
        conn.setRequestMethod("GET");
        try {
            int status = conn.getResponseCode();
            if (status < 200 || status >= 300) {
                throw new IOException(ExpenseApp.text(R.string.err_rates_http, status));
            }
            try (BufferedReader reader = new BufferedReader(
                    new InputStreamReader(conn.getInputStream(), StandardCharsets.UTF_8))) {
                StringBuilder out = new StringBuilder();
                String line;
                while ((line = reader.readLine()) != null) {
                    out.append(line);
                }
                return out.toString();
            }
        } finally {
            conn.disconnect();
        }
    }

    /**
     * Parses an open.er-api.com USD-base response into VND rates for {@link MoneyUtils#SUPPORTED_CURRENCIES}.
     * Pure Java so it can be unit-tested on the JVM without Android's org.json stub.
     */
    public static List<ExchangeRateEntity> parseRatesJson(String json, long updatedAt) {
        if (json == null || !SUCCESS_PATTERN.matcher(json).find()) {
            throw new IllegalArgumentException(ExpenseApp.text(R.string.err_rates_data));
        }
        String ratesBlock = extractRatesObject(json);
        if (ratesBlock == null) {
            throw new IllegalArgumentException(ExpenseApp.text(R.string.err_rates_table));
        }
        Map<String, BigDecimal> usdBaseRates = new HashMap<>();
        Matcher matcher = RATE_ENTRY_PATTERN.matcher(ratesBlock);
        while (matcher.find()) {
            usdBaseRates.put(matcher.group(1), new BigDecimal(matcher.group(2)));
        }
        BigDecimal vndPerUsd = usdBaseRates.get(MoneyUtils.VND);
        if (vndPerUsd == null || vndPerUsd.signum() <= 0) {
            throw new IllegalArgumentException(ExpenseApp.text(R.string.err_rates_no_vnd));
        }

        List<ExchangeRateEntity> entities = new ArrayList<>();
        for (String code : MoneyUtils.SUPPORTED_CURRENCIES) {
            ExchangeRateEntity entity = new ExchangeRateEntity();
            entity.currency = code;
            entity.updatedAt = updatedAt;
            if (MoneyUtils.VND.equals(code)) {
                entity.rateToVnd = "1";
                entities.add(entity);
            } else {
                BigDecimal ratePerUsd = usdBaseRates.get(code);
                if (ratePerUsd != null && ratePerUsd.signum() > 0) {
                    BigDecimal rateToVnd = "USD".equals(code)
                            ? vndPerUsd
                            : vndPerUsd.divide(ratePerUsd, 4, RoundingMode.HALF_UP);
                    entity.rateToVnd = rateToVnd.stripTrailingZeros().toPlainString();
                    entities.add(entity);
                }
            }
        }
        return entities;
    }

    @Nullable
    private static String extractRatesObject(String json) {
        int keyIndex = json.indexOf("\"rates\"");
        if (keyIndex < 0) {
            return null;
        }
        int start = json.indexOf('{', keyIndex);
        if (start < 0) {
            return null;
        }
        int end = json.indexOf('}', start);
        if (end < 0) {
            return null;
        }
        return json.substring(start, end + 1);
    }
}
