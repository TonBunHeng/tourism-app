package com.example.smarttourismapp.utils;

import static org.junit.Assert.assertArrayEquals;
import static org.junit.Assert.assertEquals;

import org.junit.Test;

public class MultipartImageHelperTest {

    private static final int MAX = 1280;

    @Test
    public void sampleSize_isOneWhenImageAlreadyFits() {
        assertEquals(1, MultipartImageHelper.calculateInSampleSize(800, 600, MAX));
        assertEquals(1, MultipartImageHelper.calculateInSampleSize(MAX, MAX, MAX));
    }

    @Test
    public void sampleSize_isSmallestPowerOfTwoThatFits() {
        // 12MP camera photo: 4000/2 = 2000 still too big, 4000/4 = 1000 fits.
        assertEquals(4, MultipartImageHelper.calculateInSampleSize(4000, 3000, MAX));
        // Portrait orientation gives the same answer.
        assertEquals(4, MultipartImageHelper.calculateInSampleSize(3000, 4000, MAX));
        // Just over the limit needs one halving.
        assertEquals(2, MultipartImageHelper.calculateInSampleSize(MAX + 1, 100, MAX));
    }

    @Test
    public void scaledSize_keepsOriginalWhenItFits() {
        assertArrayEquals(new int[]{1000, 700}, MultipartImageHelper.calculateScaledSize(1000, 700, MAX));
    }

    @Test
    public void scaledSize_keepsAspectRatioForLandscape() {
        assertArrayEquals(new int[]{1280, 640}, MultipartImageHelper.calculateScaledSize(2000, 1000, MAX));
    }

    @Test
    public void scaledSize_keepsAspectRatioForPortrait() {
        assertArrayEquals(new int[]{320, 1280}, MultipartImageHelper.calculateScaledSize(1000, 4000, MAX));
    }

    @Test
    public void scaledSize_neverReturnsZeroForVeryThinImages() {
        assertArrayEquals(new int[]{1280, 1}, MultipartImageHelper.calculateScaledSize(10000, 1, MAX));
    }
}
