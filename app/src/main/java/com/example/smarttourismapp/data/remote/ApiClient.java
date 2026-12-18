package com.example.smarttourismapp.data.remote;

import com.example.smarttourismapp.BuildConfig;

import android.content.Context;
import android.net.ConnectivityManager;
import android.net.Network;
import android.net.NetworkCapabilities;
import android.net.Uri;
import android.os.Build;

import androidx.annotation.Nullable;

import com.example.smarttourismapp.data.local.preferences.SessionManager;
import com.example.smarttourismapp.data.repository.SavedRepository;
import com.google.gson.Gson;
import com.google.gson.GsonBuilder;

import java.io.File;
import java.io.IOException;
import java.util.Map;
import java.util.concurrent.TimeUnit;

import okhttp3.Cache;
import okhttp3.CacheControl;
import okhttp3.MultipartBody;
import okhttp3.OkHttpClient;
import okhttp3.Request;
import okhttp3.ResponseBody;
import okhttp3.logging.HttpLoggingInterceptor;
import retrofit2.Response;
import retrofit2.Retrofit;
import retrofit2.converter.gson.GsonConverterFactory;

public final class ApiClient {

    /**
     * Physical device over Wi-Fi: the API on your computer's LAN IP. The build fills it in
     * (BuildConfig.API_BASE_URL, see app/build.gradle): {@code api.baseUrl} from local.properties
     * if set, otherwise the computer's current Wi-Fi IP, so after switching networks just rebuild.
     * Empty means http://127.0.0.1:8000/api/ with a USB cable and {@code adb reverse tcp:8000 tcp:8000}.
     * The emulator ignores this and always uses 10.0.2.2, its fixed alias for the host computer.
     * AI requests go through the same Laravel API ({@code travel/ai/*}), see {@link AiApiService}.
     */
    private static final String CUSTOM_BASE_URL = BuildConfig.API_BASE_URL;
    private static final String EMULATOR_BASE_URL = "http://10.0.2.2:8000/api/";
    private static final String LOCAL_LOOPBACK_URL = "http://127.0.0.1:8000/api/";

    public static final String REVERB_APP_KEY = "xkzgm2uqbfwzfzmwucs0";
    public static final int REVERB_PORT = 8080;
    private static final long HTTP_CACHE_SIZE_BYTES = 10L * 1024L * 1024L; // 10 MB

    private static volatile Retrofit retrofit;
    private static volatile OkHttpClient httpClientInstance;
    private static volatile ApiService apiService;
    private static volatile TravelApi travelApi;
    private static volatile Retrofit aiRetrofit;
    private static volatile AiApiService aiApiService;
    private static Context appContext;
    private static final Gson gson = new GsonBuilder().create();

    private ApiClient() {
    }

    public static void init(Context context) {
        if (context != null) {
            appContext = context.getApplicationContext();
        }
    }

    public static boolean isNetworkAvailable(@Nullable Context context) {
        Context ctx = context != null ? context.getApplicationContext() : appContext;
        if (ctx == null) {
            return true;
        }
        ConnectivityManager cm = (ConnectivityManager) ctx.getSystemService(Context.CONNECTIVITY_SERVICE);
        if (cm == null) {
            return true;
        }
        Network activeNetwork = cm.getActiveNetwork();
        if (activeNetwork == null) {
            return false;
        }
        NetworkCapabilities capabilities = cm.getNetworkCapabilities(activeNetwork);
        return capabilities != null && (
                capabilities.hasTransport(NetworkCapabilities.TRANSPORT_WIFI)
                        || capabilities.hasTransport(NetworkCapabilities.TRANSPORT_CELLULAR)
                        || capabilities.hasTransport(NetworkCapabilities.TRANSPORT_ETHERNET)
                        || capabilities.hasCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET)
        );
    }

    public static String getBaseUrl() {
        if (isEmulator()) {
            return EMULATOR_BASE_URL;
        }
        if (CUSTOM_BASE_URL != null && !CUSTOM_BASE_URL.isEmpty()) {
            return CUSTOM_BASE_URL;
        }
        return LOCAL_LOOPBACK_URL;
    }

    /** {@code GET travel/galleries/{id}/media}: serves the stored file or redirects to its remote URL. */
    public static String galleryMediaUrl(long galleryId) {
        return getBaseUrl() + "travel/galleries/" + galleryId + "/media";
    }

    public static String getRealtimeHost() {
        String baseUrl = getBaseUrl();
        try {
            Uri uri = Uri.parse(baseUrl);
            String host = uri.getHost();
            if (host != null && !host.isEmpty()) {
                return host;
            }
        } catch (Exception ignored) {
        }
        return isEmulator() ? "10.0.2.2" : "127.0.0.1";
    }

    /**
     * Laravel builds file URLs from its APP_URL, which in development is usually
     * {@code http://localhost:8000}. On a phone "localhost" is the phone itself, so such URLs
     * never load. Point them at the server the app is actually talking to instead.
     */
    static String rehostLoopback(String url) {
        Uri uri;
        Uri base;
        try {
            uri = Uri.parse(url);
            base = Uri.parse(getBaseUrl());
        } catch (Exception e) {
            return url;
        }
        String host = uri.getHost();
        String baseHost = base.getHost();
        if (host == null || baseHost == null || host.equalsIgnoreCase(baseHost)) {
            return url;
        }
        boolean loopback = host.equalsIgnoreCase("localhost") || host.equals("127.0.0.1")
                || host.equals("0.0.0.0") || host.equals("10.0.2.2") || host.equals("[::1]");
        if (!loopback) {
            return url;
        }
        String authority = base.getPort() > 0 ? baseHost + ":" + base.getPort() : baseHost;
        return uri.buildUpon().scheme(base.getScheme()).encodedAuthority(authority).build().toString();
    }

    public static String resolveMediaUrl(String pathOrUrl) {
        if (pathOrUrl == null) {
            return null;
        }
        String trimmed = pathOrUrl.trim();
        if (trimmed.isEmpty()) {
            return null;
        }
        if (trimmed.startsWith("https://imges.unsplash.com/")) {
            trimmed = "https://images.unsplash.com/" + trimmed.substring("https://imges.unsplash.com/".length());
        } else if (trimmed.startsWith("http://imges.unsplash.com/")) {
            trimmed = "https://images.unsplash.com/" + trimmed.substring("http://imges.unsplash.com/".length());
        }
        if (trimmed.startsWith("http://") || trimmed.startsWith("https://")) {
            return rehostLoopback(trimmed);
        }
        String baseUrl = getBaseUrl();
        String origin = baseUrl.endsWith("/api/")
                ? baseUrl.substring(0, baseUrl.length() - 4)
                : baseUrl;
        if (trimmed.startsWith("/")) {
            return origin + trimmed.substring(1);
        }
        return origin + trimmed;
    }

    private static boolean isEmulator() {
        return (Build.BRAND.startsWith("generic") && Build.DEVICE.startsWith("generic"))
                || Build.FINGERPRINT.startsWith("generic")
                || Build.FINGERPRINT.startsWith("unknown")
                || Build.HARDWARE.contains("goldfish")
                || Build.HARDWARE.contains("ranchu")
                || Build.MODEL.contains("google_sdk")
                || Build.MODEL.contains("Emulator")
                || Build.MODEL.contains("Android SDK built for x86")
                || Build.MANUFACTURER.contains("Genymotion")
                || Build.PRODUCT.contains("sdk_google")
                || Build.PRODUCT.contains("google_sdk")
                || Build.PRODUCT.contains("sdk")
                || Build.PRODUCT.contains("sdk_x86")
                || Build.PRODUCT.contains("vbox86p")
                || Build.PRODUCT.contains("emulator")
                || Build.PRODUCT.contains("simulator");
    }

    public static Retrofit getRetrofit() {
        if (retrofit == null) {
            synchronized (ApiClient.class) {
                if (retrofit == null) {
                    HttpLoggingInterceptor logging = new HttpLoggingInterceptor();
                    logging.setLevel(HttpLoggingInterceptor.Level.BASIC);

                    OkHttpClient.Builder httpClient = new OkHttpClient.Builder()
                            .connectTimeout(15, TimeUnit.SECONDS)
                            .readTimeout(25, TimeUnit.SECONDS)
                            .writeTimeout(25, TimeUnit.SECONDS);

                    if (appContext != null) {
                        File cacheDir = new File(appContext.getCacheDir(), "http_cache");
                        httpClient.cache(new Cache(cacheDir, HTTP_CACHE_SIZE_BYTES));
                    }

                    httpClient.addInterceptor(chain -> {
                        Request original = chain.request();
                        Request.Builder builder = original.newBuilder()
                                .header("Accept", "application/json");

                        if ("GET".equalsIgnoreCase(original.method())
                                && appContext != null
                                && !isNetworkAvailable(appContext)) {
                            builder.cacheControl(new CacheControl.Builder()
                                    .onlyIfCached()
                                    .maxStale(7, TimeUnit.DAYS)
                                    .build());
                        }

                        if (!(original.body() instanceof MultipartBody)
                                && original.header("Content-Type") == null) {
                            builder.header("Content-Type", "application/json");
                        }

                        String sentToken = null;
                        // A request may carry its own token (e.g. revoking a token that was never saved).
                        if (appContext != null && original.header("Authorization") == null) {
                            String token = SessionManager.getInstance(appContext).getToken();
                            if (token != null && !token.isEmpty()) {
                                sentToken = token;
                                builder.header("Authorization", "Bearer " + token);
                            }
                        }

                        okhttp3.Response response = chain.proceed(builder.build());
                        if (response.code() == 401 && sentToken != null && appContext != null) {
                            String path = original.url().encodedPath();
                            if (!path.endsWith("/travel/auth/login")
                                    && !path.endsWith("/travel/auth/register")) {
                                SessionManager session = SessionManager.getInstance(appContext);
                                if (sentToken.equals(session.getToken())) {
                                    session.clearSession();
                                    SavedRepository.getInstance().clearSessionFavorites();
                                    RealtimeProfileManager.getInstance(appContext).onSessionInvalidated();
                                }
                            }
                        }
                        return response;
                    }).addInterceptor(logging);

                    httpClientInstance = httpClient.build();
                    retrofit = new Retrofit.Builder()
                            .baseUrl(getBaseUrl())
                            .client(httpClientInstance)
                            .addConverterFactory(GsonConverterFactory.create(gson))
                            .build();
                }
            }
        }
        return retrofit;
    }

    public static ApiService getApiService() {
        if (apiService == null) {
            synchronized (ApiClient.class) {
                if (apiService == null) {
                    apiService = getRetrofit().create(ApiService.class);
                }
            }
        }
        return apiService;
    }

    public static TravelApi getTravelApi() {
        if (travelApi == null) {
            synchronized (ApiClient.class) {
                if (travelApi == null) {
                    travelApi = getRetrofit().create(TravelApi.class);
                }
            }
        }
        return travelApi;
    }

    /**
     * Retrofit for the Laravel AI endpoints: shares the main client's interceptors (Bearer token,
     * Accept header, 401 handling) but waits longer, since AI answers take 15-25 s and the
     * backend retries its AI service before falling back.
     */
    public static Retrofit getAiRetrofit() {
        if (aiRetrofit == null) {
            synchronized (ApiClient.class) {
                if (aiRetrofit == null) {
                    Retrofit base = getRetrofit();
                    OkHttpClient client = httpClientInstance.newBuilder()
                            .connectTimeout(15, TimeUnit.SECONDS)
                            .readTimeout(60, TimeUnit.SECONDS)
                            .writeTimeout(30, TimeUnit.SECONDS)
                            .build();
                    aiRetrofit = base.newBuilder().client(client).build();
                }
            }
        }
        return aiRetrofit;
    }

    public static AiApiService getAiApiService() {
        if (aiApiService == null) {
            synchronized (ApiClient.class) {
                if (aiApiService == null) {
                    aiApiService = getAiRetrofit().create(AiApiService.class);
                }
            }
        }
        return aiApiService;
    }

    public static String parseErrorMessage(Response<?> response, String fallback) {
        if (response == null) {
            return fallback;
        }
        ResponseBody errorBody = response.errorBody();
        if (errorBody == null) {
            return fallback;
        }
        try {
            return parseErrorMessage(errorBody.string(), fallback);
        } catch (IOException | RuntimeException ignored) {
            return fallback;
        }
    }

    /** {@link #parseErrorMessage(Response, String)} for an error body already read as text. */
    public static String parseErrorMessage(@androidx.annotation.Nullable String raw, String fallback) {
        try {
            if (raw == null || raw.isEmpty()) {
                return fallback;
            }
            // Parsed loosely: "errors" is usually {field: [messages]}, but some endpoints
            // (e.g. business/bookings/verify-qr) put an object of details there instead.
            com.google.gson.JsonElement root = com.google.gson.JsonParser.parseString(raw);
            if (root != null && root.isJsonObject()) {
                com.google.gson.JsonObject obj = root.getAsJsonObject();
                com.google.gson.JsonElement errors = obj.get("errors");
                if (errors != null && errors.isJsonObject()) {
                    for (Map.Entry<String, com.google.gson.JsonElement> entry : errors.getAsJsonObject().entrySet()) {
                        com.google.gson.JsonElement value = entry.getValue();
                        if (value != null && value.isJsonArray() && value.getAsJsonArray().size() > 0
                                && value.getAsJsonArray().get(0).isJsonPrimitive()) {
                            return value.getAsJsonArray().get(0).getAsString();
                        }
                    }
                }
                com.google.gson.JsonElement message = obj.get("message");
                if (message != null && message.isJsonPrimitive() && !message.getAsString().isEmpty()) {
                    return message.getAsString();
                }
            }
        } catch (RuntimeException ignored) {
        }
        return fallback;
    }

    /**
     * The machine-readable {@code error.code} of an API error body (ai_unavailable,
     * weather_unavailable, exchange_rate_unavailable, unknown_location, ai_rate_limited, ...),
     * or null when the body has none. See docs/ai-travel-services.md.
     */
    @androidx.annotation.Nullable
    public static String parseErrorCode(@androidx.annotation.Nullable String raw) {
        if (raw == null || raw.isEmpty()) {
            return null;
        }
        try {
            com.google.gson.JsonElement root = com.google.gson.JsonParser.parseString(raw);
            if (root != null && root.isJsonObject()) {
                com.google.gson.JsonElement error = root.getAsJsonObject().get("error");
                if (error != null && error.isJsonObject()) {
                    com.google.gson.JsonElement code = error.getAsJsonObject().get("code");
                    if (code != null && code.isJsonPrimitive()) {
                        return code.getAsString();
                    }
                }
            }
        } catch (RuntimeException ignored) {
        }
        return null;
    }
}
