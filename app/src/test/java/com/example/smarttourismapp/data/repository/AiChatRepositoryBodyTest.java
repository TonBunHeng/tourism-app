package com.example.smarttourismapp.data.repository;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;

import com.example.smarttourismapp.data.remote.response.AiChatResponseData;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;

import org.junit.Test;

import java.util.Arrays;

public class AiChatRepositoryBodyTest {

    private static JsonObject json(String s) {
        return JsonParser.parseString(s).getAsJsonObject();
    }

    @Test
    public void chatBody_sendsOnlyFieldsLaravelValidates() {
        JsonObject body = AiChatRepository.chatBody("Hi", "session_abc", "km");
        assertEquals("Hi", body.get("message").getAsString());
        assertEquals("session_abc", body.get("session_id").getAsString());
        assertEquals("km", body.get("language").getAsString());
        assertFalse(body.has("history"));
        assertEquals(3, body.size());
    }

    @Test
    public void chatAndSuggestionsAlwaysUseAutomaticDetection() {
        assertEquals("auto", AiChatRepository.chatBody("សួស្តី", null, AiChatRepository.REPLY_LANGUAGE)
                .get("language").getAsString());
        assertEquals("auto", AiChatRepository.suggestionsBody("Hello", "", AiChatRepository.REPLY_LANGUAGE, false, null)
                .get("language").getAsString());
    }

    @Test
    public void chatBody_omitsEmptySessionAndLanguage() {
        JsonObject body = AiChatRepository.chatBody("Hi", "", null);
        assertFalse(body.has("session_id"));
        assertFalse(body.has("language"));
    }

    @Test
    public void suggestionsBody_fillsDefaultsAndCurrentList() {
        JsonObject body = AiChatRepository.suggestionsBody(null, "answer", null, true,
                Arrays.asList("a", "b"));
        assertEquals("", body.get("message").getAsString());
        assertEquals("en", body.get("language").getAsString());
        assertTrue(body.get("refresh").getAsBoolean());
        assertEquals(2, body.getAsJsonArray("current_suggestions").size());
    }

    @Test
    public void parse_mergesInnerPayloadWithOuterReplyAndSession() {
        AiChatResponseData d = AiChatRepository.parseChatResponse(json(
                "{\"success\":true,\"data\":{\"response\":\"Visit Angkor\",\"session_id\":\"srv\","
                        + "\"data\":{\"session_id\":\"inner\",\"suggestions\":[\"More?\"]}}}"));
        assertNotNull(d);
        assertEquals("Visit Angkor", d.getBestReplyText());
        assertEquals("srv", d.getSessionId());
        assertEquals(Arrays.asList("More?"), d.getSuggestions());
    }

    @Test
    public void parse_rejectsFailureEmptyReplyAndMissingData() {
        assertNull(AiChatRepository.parseChatResponse(null));
        assertNull(AiChatRepository.parseChatResponse(json("{\"success\":false,\"data\":{\"response\":\"x\"}}")));
        assertNull(AiChatRepository.parseChatResponse(json("{\"success\":true,\"data\":{\"response\":\"  \"}}")));
        assertNull(AiChatRepository.parseChatResponse(json("{\"success\":true}")));
    }
}
