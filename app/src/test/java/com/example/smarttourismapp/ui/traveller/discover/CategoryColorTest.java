package com.example.smarttourismapp.ui.traveller.discover;

import static org.junit.Assert.assertEquals;

import org.junit.Test;

/** Category colors are read like the website reads them (CSS hex, navy fallback). */
public class CategoryColorTest {

    @Test
    public void readsSixDigitHex() {
        assertEquals(0xFF6366F1, DiscoverListFragment.categoryColor("#6366F1"));
        assertEquals(0xFF10B981, DiscoverListFragment.categoryColor("  #10b981 "));
    }

    @Test
    public void expandsShortHex() {
        assertEquals(0xFFFF0000, DiscoverListFragment.categoryColor("#F00"));
        assertEquals(0x88FF0000, DiscoverListFragment.categoryColor("#F008"));
    }

    @Test
    public void movesCssAlphaToTheFront() {
        assertEquals(0x806366F1, DiscoverListFragment.categoryColor("#6366F180"));
    }

    @Test
    public void fallsBackToNavy() {
        int navy = DiscoverListFragment.DEFAULT_CATEGORY_COLOR;
        assertEquals(navy, DiscoverListFragment.categoryColor(null));
        assertEquals(navy, DiscoverListFragment.categoryColor(""));
        assertEquals(navy, DiscoverListFragment.categoryColor("red"));
        assertEquals(navy, DiscoverListFragment.categoryColor("#12345"));
        assertEquals(navy, DiscoverListFragment.categoryColor("#GG0000"));
    }
}
