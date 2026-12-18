package com.example.smarttourismapp.ui.traveller.tools;

import androidx.annotation.Nullable;
import androidx.annotation.StringRes;

import com.example.smarttourismapp.R;
import com.example.smarttourismapp.data.remote.JsonCall;

/**
 * The traveller-facing message for an AI travel tool's {@code error.code}. The codes are the
 * same for the web and Android clients (docs/ai-travel-services.md in the web repo).
 */
public final class ToolErrors {

    private ToolErrors() {
    }

    /** @param fallback the screen's own message for an unknown or missing code */
    @StringRes
    public static int message(@Nullable String code, @StringRes int fallback) {
        if (code == null) {
            return fallback;
        }
        switch (code) {
            case "ai_unavailable":
            case "ai_bad_response":
            case "ai_timeout":
                return R.string.ix_err_ai_unavailable;
            case "ai_rate_limited":
                return R.string.ix_err_rate_limited;
            case "weather_unavailable":
                return R.string.ix_err_weather_unavailable;
            case "exchange_rate_unavailable":
                return R.string.ix_err_rate_unavailable;
            case "unknown_location":
                return R.string.ix_err_unknown_location;
            case "invalid_request":
                return R.string.ix_err_invalid_request;
            case JsonCall.CODE_NETWORK:
                return R.string.parity_error_network;
            case JsonCall.CODE_UNAUTHENTICATED:
                return R.string.parity_error_login_required;
            default:
                return fallback;
        }
    }

    /** Whether trying again can help: not for a misspelt place or invalid input. */
    public static boolean retryable(@Nullable String code) {
        return !"unknown_location".equals(code) && !"invalid_request".equals(code)
                && !JsonCall.CODE_UNAUTHENTICATED.equals(code);
    }
}
