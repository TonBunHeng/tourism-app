package com.example.smarttourismapp.ui.traveller.account;

import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import org.junit.Test;

public class PrivacySecurityFragmentTest {

    @Test
    public void isWebUrl_acceptsOnlyHttpLinks() {
        assertTrue(PrivacySecurityFragment.isWebUrl("https://example.com/privacy"));
        assertTrue(PrivacySecurityFragment.isWebUrl(" HTTP://example.com/terms "));
        assertFalse(PrivacySecurityFragment.isWebUrl(null));
        assertFalse(PrivacySecurityFragment.isWebUrl(""));
        assertFalse(PrivacySecurityFragment.isWebUrl("javascript:alert(1)"));
        assertFalse(PrivacySecurityFragment.isWebUrl("file:///sdcard/x.html"));
    }
}
