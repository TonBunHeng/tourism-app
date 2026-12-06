package com.example.smarttourismapp.data.repository;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import org.junit.Test;

public class AiChatRepositoryRetryTest {

    @Test
    public void backoff_doublesEachAttemptStartingAtOneSecond() {
        assertEquals(1_000L, AiChatRepository.backoffDelayMs(1));
        assertEquals(2_000L, AiChatRepository.backoffDelayMs(2));
        assertEquals(4_000L, AiChatRepository.backoffDelayMs(3));
        assertEquals(8_000L, AiChatRepository.backoffDelayMs(4));
    }

    @Test
    public void backoff_isCappedAtTenSeconds() {
        assertEquals(10_000L, AiChatRepository.backoffDelayMs(5));
        assertEquals(10_000L, AiChatRepository.backoffDelayMs(30));
    }

    @Test
    public void backoff_treatsZeroOrNegativeAttemptAsFirst() {
        assertEquals(1_000L, AiChatRepository.backoffDelayMs(0));
        assertEquals(1_000L, AiChatRepository.backoffDelayMs(-3));
    }

    @Test
    public void retryAfter_parsesSecondsIntoMillis() {
        assertEquals(5_000L, AiChatRepository.parseRetryAfterMs("5"));
        assertEquals(3_000L, AiChatRepository.parseRetryAfterMs(" 3 "));
    }

    @Test
    public void retryAfter_isCappedAtTenSeconds() {
        assertEquals(10_000L, AiChatRepository.parseRetryAfterMs("120"));
    }

    @Test
    public void retryAfter_returnsMinusOneWhenMissingOrNotANumber() {
        assertEquals(-1L, AiChatRepository.parseRetryAfterMs(null));
        assertEquals(-1L, AiChatRepository.parseRetryAfterMs("soon"));
        assertEquals(-1L, AiChatRepository.parseRetryAfterMs("Wed, 21 Oct 2026 07:28:00 GMT"));
    }

    @Test
    public void retryableStatuses_areTimeoutRateLimitAndServerErrors() {
        assertTrue(AiChatRepository.isRetryableStatus(408));
        assertTrue(AiChatRepository.isRetryableStatus(429));
        assertTrue(AiChatRepository.isRetryableStatus(500));
        assertTrue(AiChatRepository.isRetryableStatus(503));

        assertFalse(AiChatRepository.isRetryableStatus(200));
        assertFalse(AiChatRepository.isRetryableStatus(400));
        assertFalse(AiChatRepository.isRetryableStatus(401));
        assertFalse(AiChatRepository.isRetryableStatus(404));
    }

    @Test
    public void sessionRejectedStatuses_triggerSessionReset() {
        assertTrue(AiChatRepository.isSessionRejected(400));
        assertTrue(AiChatRepository.isSessionRejected(404));
        assertTrue(AiChatRepository.isSessionRejected(409));
        assertTrue(AiChatRepository.isSessionRejected(410));

        assertFalse(AiChatRepository.isSessionRejected(401));
        assertFalse(AiChatRepository.isSessionRejected(429));
        assertFalse(AiChatRepository.isSessionRejected(500));
    }
}
