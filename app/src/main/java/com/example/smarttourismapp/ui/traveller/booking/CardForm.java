package com.example.smarttourismapp.ui.traveller.booking;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;

import java.io.UnsupportedEncodingException;
import java.net.URLEncoder;
import java.util.Map;

/** The signed form that opens ABA's hosted card page, and the addresses ABA returns to. */
final class CardForm {

    private CardForm() {
    }

    /**
     * Form-encodes the gateway's {@code params}. Values are sent exactly as received: they are
     * covered by ABA's signature, so trimming or dropping one would make ABA refuse the payment.
     */
    @NonNull
    static String encode(@NonNull JsonObject params) {
        StringBuilder out = new StringBuilder();
        for (Map.Entry<String, JsonElement> e : params.entrySet()) {
            JsonElement value = e.getValue();
            if (out.length() > 0) {
                out.append('&');
            }
            out.append(urlEncode(e.getKey())).append('=')
                    .append(value.isJsonPrimitive() ? urlEncode(value.getAsString()) : "");
        }
        return out.toString();
    }

    /** Whether {@code url} is the {@code target} page, whatever query ABA added to it. */
    static boolean samePage(@Nullable String url, @Nullable String target) {
        String wanted = page(target);
        return !wanted.isEmpty() && wanted.equalsIgnoreCase(page(url));
    }

    @NonNull
    private static String page(@Nullable String url) {
        return url == null ? "" : url.trim().replaceFirst("[?#].*$", "").replaceFirst("/+$", "");
    }

    @NonNull
    private static String urlEncode(@NonNull String value) {
        try {
            return URLEncoder.encode(value, "UTF-8");
        } catch (UnsupportedEncodingException e) {
            throw new IllegalStateException(e); // UTF-8 is always available
        }
    }
}
