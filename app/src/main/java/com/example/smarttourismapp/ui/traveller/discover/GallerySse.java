package com.example.smarttourismapp.ui.traveller.discover;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

import com.google.gson.JsonElement;
import com.google.gson.JsonParser;

/** Parses the text/event-stream body of {@code GET travel/galleries/{id}/stream}. */
final class GallerySse {

    private GallerySse() {
    }

    /**
     * Returns the JSON of the first {@code gallery_update} event, or null when the stream only
     * holds an {@code error} event or nothing readable.
     */
    @Nullable
    static com.google.gson.JsonObject parseUpdate(@NonNull String raw) {
        String event = null;
        for (String line : raw.split("\\r?\\n")) {
            if (line.startsWith("event:")) {
                event = line.substring(6).trim();
            } else if (line.startsWith("data:") && "gallery_update".equals(event)) {
                try {
                    JsonElement el = JsonParser.parseString(line.substring(5).trim());
                    return el.isJsonObject() ? el.getAsJsonObject() : null;
                } catch (RuntimeException e) {
                    return null;
                }
            } else if (line.isEmpty()) {
                event = null;
            }
        }
        return null;
    }
}
