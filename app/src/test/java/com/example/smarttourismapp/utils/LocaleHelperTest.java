package com.example.smarttourismapp.utils;

import static org.junit.Assert.assertEquals;

import org.junit.Test;

public class LocaleHelperTest {

    @Test
    public void khmerDisplayNameMapsToKm() {
        assertEquals("km", LocaleHelper.getLanguageTag(LocaleHelper.LANG_KHMER));
    }

    @Test
    public void khmerCodesAndTagsMapToKm() {
        assertEquals("km", LocaleHelper.getLanguageTag("km"));
        assertEquals("km", LocaleHelper.getLanguageTag(" KM "));
        assertEquals("km", LocaleHelper.getLanguageTag("km-KH"));
        assertEquals("km", LocaleHelper.getLanguageTag("km_KH"));
    }

    @Test
    public void everythingElseFallsBackToEnglish() {
        assertEquals("en", LocaleHelper.getLanguageTag(LocaleHelper.LANG_ENGLISH));
        assertEquals("en", LocaleHelper.getLanguageTag("en-US"));
        assertEquals("en", LocaleHelper.getLanguageTag(""));
        // Must not match languages that merely start with "k".
        assertEquals("en", LocaleHelper.getLanguageTag("ko"));
        assertEquals("en", LocaleHelper.getLanguageTag("kmr"));
    }
}
