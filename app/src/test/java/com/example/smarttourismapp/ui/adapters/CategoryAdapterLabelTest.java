package com.example.smarttourismapp.ui.adapters;

import static org.junit.Assert.assertEquals;

import com.example.smarttourismapp.R;

import org.junit.Test;

import java.util.HashMap;
import java.util.Map;

public class CategoryAdapterLabelTest {

    /** Category names served by /api/travel/categories that have places. */
    private static final String[] SERVER_NAMES = {
            "Nature", "Temple", "Historical Site", "Eco-Tourism & Wildlife",
            "Local Markets & Shopping", "Museum", "Adventure & Tour",
            "Cultural & Heritage", "Dining", "Island & Beach", "Palace"
    };

    @Test
    public void serverCategories_getDistinctLabels() {
        Map<Integer, String> seen = new HashMap<>();
        for (String name : SERVER_NAMES) {
            int res = CategoryAdapter.resolveCategoryLabelRes(name);
            if (res == 0) continue; // unmapped names keep their own server name
            String previous = seen.put(res, name);
            assertEquals("'" + name + "' shares a label with '" + previous + "'", null, previous);
        }
    }

    @Test
    public void mapsToExpectedLabels() {
        assertEquals(R.string.category_nature, CategoryAdapter.resolveCategoryLabelRes("Nature"));
        assertEquals(R.string.category_ecotourism, CategoryAdapter.resolveCategoryLabelRes("Eco-Tourism & Wildlife"));
        assertEquals(R.string.category_culture, CategoryAdapter.resolveCategoryLabelRes("Cultural & Heritage"));
        assertEquals(R.string.category_historical, CategoryAdapter.resolveCategoryLabelRes("Historical Site"));
        assertEquals(R.string.category_museum, CategoryAdapter.resolveCategoryLabelRes("Museum"));
        assertEquals(R.string.category_food, CategoryAdapter.resolveCategoryLabelRes("Dining"));
    }
}
