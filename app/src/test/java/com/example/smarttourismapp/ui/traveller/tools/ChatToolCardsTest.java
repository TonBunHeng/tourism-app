package com.example.smarttourismapp.ui.traveller.tools;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import androidx.annotation.NonNull;

import com.example.smarttourismapp.R;
import com.example.smarttourismapp.data.remote.JsonCall;
import com.example.smarttourismapp.model.ChatMessage;
import com.google.gson.JsonArray;
import com.google.gson.JsonParser;

import org.junit.Test;

import java.util.List;

/** Chat cards built from a reply's tools[] (the shape the AngkorVerse chatbot sends). */
public class ChatToolCardsTest {

    /** Returns "#id" or "#id(args)" so tests can see which string was used, without resources. */
    private static ChatToolCards.Labels labels(boolean khmer) {
        return new ChatToolCards.Labels() {
            @NonNull
            @Override
            public String get(int id, Object... args) {
                StringBuilder s = new StringBuilder("#").append(id);
                if (args.length > 0) {
                    s.append('(');
                    for (int i = 0; i < args.length; i++) {
                        s.append(i == 0 ? "" : ",").append(args[i]);
                    }
                    s.append(')');
                }
                return s.toString();
            }

            @Override
            public boolean khmer() {
                return khmer;
            }
        };
    }

    private static JsonArray tools(String json) {
        return JsonParser.parseString(json).getAsJsonArray();
    }

    @Test
    public void liveWeather_becomesALiveCardWithTheReading() {
        List<ChatMessage> cards = ChatToolCards.build(tools("[{\"tool\":\"weather\",\"status\":\"ok\",\"is_live\":true,"
                + "\"data\":{\"province\":\"Siem Reap\",\"province_km\":\"សៀមរាប\",\"is_real_time\":true,\"stale\":false,"
                + "\"current\":{\"temperature_c\":27.4,\"condition\":\"Overcast\",\"condition_km\":\"មេឃស្រទុំ\",\"humidity_percent\":85},"
                + "\"forecast\":[{\"date\":\"2026-12-19\",\"max_temp_c\":32,\"min_temp_c\":24,\"condition\":\"Light drizzle\"}],"
                + "\"source\":\"Open-Meteo\"}}]"), labels(false), "10:00");
        assertEquals(1, cards.size());
        ChatMessage card = cards.get(0);
        assertEquals(ChatMessage.TYPE_AI_TOOL, card.getType());
        assertEquals("Siem Reap · 27°C Overcast", card.getTitle());
        assertEquals("#" + R.string.ix_chat_live, card.getDuration());
        assertTrue(card.getMessage().contains("#" + R.string.ix_tools_humidity + "(85)"));
        assertTrue(card.getMessage().contains("32° / 24°"));
        assertTrue(card.getMessage().contains("#" + R.string.ix_ai_source + "(Open-Meteo)"));

        String km = ChatToolCards.build(tools("[{\"tool\":\"weather\",\"status\":\"ok\",\"data\":{\"province\":\"Siem Reap\","
                + "\"province_km\":\"សៀមរាប\",\"current\":{\"temperature_c\":27,\"condition\":\"Overcast\","
                + "\"condition_km\":\"មេឃស្រទុំ\"}}}]"), labels(true), "").get(0).getTitle();
        assertEquals("សៀមរាប · 27°C មេឃស្រទុំ", km);
    }

    @Test
    public void staleRate_isLabelledLastReading() {
        ChatMessage card = ChatToolCards.build(tools("[{\"tool\":\"currency\",\"status\":\"ok\",\"data\":"
                + "{\"rate\":4073.64,\"stale\":true,\"is_real_time\":false,\"source\":\"ExchangeRate-API\"}}]"),
                labels(false), "").get(0);
        assertEquals("1 USD = 4,074 ៛", card.getTitle());
        assertEquals("#" + R.string.ix_chat_last_reading, card.getDuration());
    }

    @Test
    public void failedTool_showsUnavailableWithTheCodesMessage() {
        ChatMessage card = ChatToolCards.build(tools("[{\"tool\":\"weather\",\"status\":\"unavailable\",\"data\":null,"
                + "\"error\":{\"code\":\"weather_unavailable\",\"message\":\"down\"}}]"), labels(false), "").get(0);
        assertEquals("#" + R.string.ix_tools_weather, card.getBadge());
        assertEquals("#" + R.string.ix_chat_tool_unavailable, card.getTitle());
        assertEquals("#" + R.string.ix_err_weather_unavailable, card.getMessage());
    }

    @Test
    public void namedFestival_isMarkedTypicalTiming_andDatedEventsShowDates() {
        ChatMessage card = ChatToolCards.build(tools("[{\"tool\":\"events\",\"status\":\"ok\",\"is_live\":true,\"data\":{"
                + "\"festival_guide\":[{\"name\":\"Water Festival (Bon Om Touk)\",\"typical_period\":\"November\"}],"
                + "\"events\":[{\"id\":6,\"title\":\"Sea Festival\",\"start_date\":\"2026-12-18\",\"end_date\":\"2026-12-20\","
                + "\"province\":\"Preah Sihanouk\"}]}}]"), labels(false), "").get(0);
        String[] lines = card.getMessage().split("\n");
        assertEquals("• Water Festival (Bon Om Touk) — November (#" + R.string.ix_tools_event_typical + ")", lines[0]);
        assertTrue(lines[1].startsWith("• Sea Festival — "));
        assertFalse(lines[1].contains(String.valueOf(R.string.ix_tools_event_typical)));
        assertEquals("#" + R.string.ix_chat_calendar, card.getDuration());
    }

    @Test
    public void itineraryAndEmptyTools_addNoCard() {
        List<ChatMessage> cards = ChatToolCards.build(tools("[{\"tool\":\"itinerary\",\"status\":\"ok\",\"data\":{}},"
                + "{\"tool\":\"events\",\"status\":\"empty\",\"data\":{\"events\":[]}}]"), labels(false), "");
        assertTrue(cards.isEmpty());
        assertTrue(ChatToolCards.build(null, labels(false), "").isEmpty());
    }

    @Test
    public void errorCodes_mapToMessages_andRetryOnlyWhenItCanHelp() {
        assertEquals(R.string.ix_err_unknown_location, ToolErrors.message("unknown_location", R.string.ix_tools_unavailable));
        assertEquals(R.string.ix_err_ai_unavailable, ToolErrors.message("ai_unavailable", R.string.ix_tools_unavailable));
        assertEquals(R.string.parity_error_network, ToolErrors.message(JsonCall.CODE_NETWORK, R.string.ix_tools_unavailable));
        assertEquals(R.string.ix_tools_unavailable, ToolErrors.message(null, R.string.ix_tools_unavailable));
        assertEquals(R.string.ix_tools_unavailable, ToolErrors.message("something_new", R.string.ix_tools_unavailable));
        assertFalse(ToolErrors.retryable("unknown_location"));
        assertTrue(ToolErrors.retryable("weather_unavailable"));
        assertTrue(ToolErrors.retryable(null));
    }
}
