package com.example.smarttourismapp.model;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;

import org.junit.Test;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

public class ChatMessageTest {

    @Test
    public void factoriesSetTheRightType() {
        assertEquals(ChatMessage.TYPE_DATE_DIVIDER, ChatMessage.dateDivider("Today").getType());
        assertEquals(ChatMessage.TYPE_AI_TEXT, ChatMessage.aiText("hi", "10:00").getType());
        assertEquals(ChatMessage.TYPE_USER_TEXT, ChatMessage.userText("hi", "10:00").getType());
        assertEquals(ChatMessage.TYPE_SUGGESTED_QUERIES, ChatMessage.suggestedQueries(null).getType());
        assertEquals(ChatMessage.TYPE_AI_PLACES, ChatMessage.aiPlaces(null).getType());
        assertEquals(ChatMessage.TYPE_AI_ITINERARY,
                ChatMessage.aiItinerary("b", "t", "d", "body", "10:00").getType());
    }

    @Test
    public void itineraryKeepsAllFields() {
        ChatMessage msg = ChatMessage.aiItinerary("Heritage", "1-Day Angkor", "8 hrs", "Plan", "09:30");
        assertEquals("Heritage", msg.getBadge());
        assertEquals("1-Day Angkor", msg.getTitle());
        assertEquals("8 hrs", msg.getDuration());
        assertEquals("Plan", msg.getMessage());
        assertEquals("09:30", msg.getTimestamp());
    }

    @Test
    public void nullListsBecomeEmpty() {
        assertTrue(ChatMessage.suggestedQueries(null).getSuggestedQueries().isEmpty());
        assertTrue(ChatMessage.aiPlaces(null).getPlaceSuggestions().isEmpty());
        assertTrue(ChatMessage.aiText("x", "y").getSuggestedQueries().isEmpty());
    }

    @Test
    public void suggestedQueriesKeepOrder() {
        List<String> queries = new ArrayList<>(Arrays.asList("Angkor", "Koh Rong"));
        assertEquals(Arrays.asList("Angkor", "Koh Rong"),
                ChatMessage.suggestedQueries(queries).getSuggestedQueries());
    }

    @Test(expected = UnsupportedOperationException.class)
    public void suggestedQueriesCannotBeModifiedByAdapters() {
        ChatMessage msg = ChatMessage.suggestedQueries(new ArrayList<>(Arrays.asList("Angkor")));
        msg.getSuggestedQueries().add("Hacked");
    }
}
