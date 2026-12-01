package com.agcst.nexus.data.model

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test

class UserProfileTest {

    @Test
    fun `legacy emergency contact parses without throwing`() {
        // This is the exact document shape that crashed Home before the regex fix.
        val profile = UserProfile.fromMap(
            uid = "uid-1",
            map = mapOf(
                "name" to "Asha",
                "email" to "asha@example.com",
                "emergencyContact" to "Ravi — 98765 43210",
            ),
        )

        assertNotNull(profile)
        assertEquals("Ravi", profile.emergencyContactName)
        assertEquals("98765 43210", profile.emergencyContactPhone)
    }

    @Test
    fun `empty profile document is safe`() {
        val profile = UserProfile.fromMap("uid-2", emptyMap())
        assertEquals("uid-2", profile.uid)
        assertEquals(UserRole.CITIZEN, profile.role)
        assertEquals("", profile.emergencyContactPhone)
    }

    @Test
    fun `cleared fields are written so a merge removes them`() {
        val map = UserProfile(uid = "uid-3", name = "Asha", email = "asha@example.com").toMap()

        assertTrue(map.containsKey("emergencyContactName"))
        assertTrue(map.containsKey("emergencyContactPhone"))
        assertTrue(map.containsKey("emergencyContactRelation"))
        assertTrue(map.containsKey("profilePhotoUri"))
        assertEquals("", map["emergencyContactName"])
        assertEquals("", map["profilePhotoUri"])
        assertTrue((map["personalContacts"] as List<*>).isEmpty())
    }
}
