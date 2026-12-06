package com.example.smarttourismapp.model;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import com.google.gson.Gson;

import org.junit.Test;

public class UserTest {

    private static User withRole(String role) {
        User user = new User();
        user.setRole(role);
        return user;
    }

    @Test
    public void businessOwnerRolesAreRecognised() {
        assertTrue(withRole("business_owner").isBusinessOwner());
        assertTrue(withRole("owner").isBusinessOwner());
        assertTrue(withRole("Business_Owner").isBusinessOwner());
        assertTrue(withRole("OWNER").isBusinessOwner());
    }

    @Test
    public void otherRolesAreNotBusinessOwners() {
        assertFalse(withRole("traveller").isBusinessOwner());
        assertFalse(withRole("admin").isBusinessOwner());
        assertFalse(withRole("").isBusinessOwner());
        assertFalse(withRole(null).isBusinessOwner());
    }

    @Test
    public void parsesSnakeCaseApiFields() {
        User user = new Gson().fromJson("{"
                + "\"id\":7,\"name\":\"Dara\",\"role\":\"business_owner\",\"verified\":true,"
                + "\"is_online\":true,\"online_status\":\"online\",\"activity_level\":\"high\","
                + "\"created_at\":\"2026-01-01\"}", User.class);

        assertEquals(7L, user.getId());
        assertEquals("Dara", user.getName());
        assertTrue(user.isBusinessOwner());
        assertTrue(user.isVerified());
        assertTrue(user.isOnline());
        assertEquals("online", user.getOnlineStatus());
        assertEquals("high", user.getActivityLevel());
        assertEquals("2026-01-01", user.getCreatedAt());
    }
}
