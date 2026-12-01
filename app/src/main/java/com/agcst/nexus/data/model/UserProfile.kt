package com.agcst.nexus.data.model

/** Mirrors the `users/{uid}` document written by v1 so existing accounts keep working. */
data class UserProfile(
    val uid: String,
    val name: String = "",
    val email: String = "",
    val phone: String = "",
    val city: String = "",
    val emergencyContactName: String = "",
    val emergencyContactPhone: String = "",
    val emergencyContactRelation: String = "",
    val role: UserRole = UserRole.CITIZEN,
    val profilePhotoUri: String = "",
    val updatedAt: Long = 0L,
    val createdAt: Long = 0L,
    val personalContacts: List<PersonalContact> = emptyList(),
) {

    /** A personal emergency contact saved by the user. Stored in the profile document. */
    data class PersonalContact(
        val name: String,
        val phone: String,
        val relation: String = "",
    )

    val displayName: String
        get() = name.ifBlank { email.substringBefore("@") }

    val hasEmergencyContact: Boolean
        get() = emergencyContactPhone.isNotBlank() || emergencyContactName.isNotBlank()

    val emergencyContactLine: String
        get() = when {
            emergencyContactName.isNotBlank() && emergencyContactPhone.isNotBlank() ->
                "$emergencyContactName · $emergencyContactPhone"
            emergencyContactPhone.isNotBlank() -> emergencyContactPhone
            emergencyContactName.isNotBlank() -> emergencyContactName
            else -> ""
        }

    /** 0..100 completeness score used by the readiness gauge. */
    fun completeness(): Int {
        var score = 0
        if (name.isNotBlank()) score += 18
        if (phone.isNotBlank()) score += 18
        if (city.isNotBlank()) score += 14
        if (emergencyContactPhone.isNotBlank()) score += 22
        if (emergencyContactName.isNotBlank()) score += 8
        if (profilePhotoUri.isNotBlank()) score += 5
        if (personalContacts.isNotEmpty()) score += 8
        score += 15 // Account and role exist as soon as the profile is created.
        return score.coerceIn(0, 100)
    }

    private fun legacyContact(): String = when {
        emergencyContactName.isNotBlank() && emergencyContactPhone.isNotBlank() ->
            "$emergencyContactName — $emergencyContactPhone"
        emergencyContactPhone.isNotBlank() -> emergencyContactPhone
        else -> emergencyContactName
    }

    fun toMap(): Map<String, Any> = buildMap {
        put("uid", uid)
        put("name", name)
        put("email", email)
        put("phone", phone)
        put("city", city)
        put("role", role.name)
        put("emergencyContact", legacyContact())
        // Write empty values instead of omitting the keys. saveProfile() uses a merge write,
        // so an omitted key would leave the old contact/photo/list in Firestore and clearing
        // any of them would silently come back on the next snapshot.
        put("emergencyContactName", emergencyContactName)
        put("emergencyContactPhone", emergencyContactPhone)
        put("emergencyContactRelation", emergencyContactRelation)
        put("profilePhotoUri", profilePhotoUri)
        put("personalContacts", personalContacts.map { mapOf(
            "name" to it.name,
            "phone" to it.phone,
            "relation" to it.relation,
        )})
        put("updatedAt", updatedAt)
        if (createdAt > 0L) put("createdAt", createdAt)
    }

    companion object {
        /**
         * Matches the phone part of the legacy `emergencyContact` string. This class uses no
         * escapes on purpose: the previous pattern was over-escaped, which made Kotlin build
         * an invalid character range and threw PatternSyntaxException while Home was loading.
         */
        private val LEGACY_PHONE = Regex("[+]?[0-9][0-9 ()-]{5,18}")

        fun fromMap(uid: String, map: Map<String, Any?>): UserProfile {
            val legacy = (map["emergencyContact"] as? String).orEmpty()
            val legacyPhone = runCatching {
                LEGACY_PHONE.find(legacy)?.value?.trim().orEmpty()
            }.getOrDefault("")
            val legacyName = legacy
                .replace(legacyPhone, "")
                .trim(' ', '—', '-', '|', ':', ',')
                .trim()

            return UserProfile(
                uid = (map["uid"] as? String)?.takeIf { it.isNotBlank() } ?: uid,
                name = (map["name"] as? String)
                    ?: (map["displayName"] as? String).orEmpty(),
                email = (map["email"] as? String).orEmpty(),
                phone = (map["phone"] as? String).orEmpty(),
                city = (map["city"] as? String).orEmpty(),
                emergencyContactName = (map["emergencyContactName"] as? String)
                    ?: legacyName,
                emergencyContactPhone = (map["emergencyContactPhone"] as? String)
                    ?: legacyPhone,
                emergencyContactRelation = (map["emergencyContactRelation"] as? String).orEmpty(),
                role = UserRole.fromKey(map["role"] as? String),
                profilePhotoUri = (map["profilePhotoUri"] as? String)
                    ?: (map["photoUrl"] as? String).orEmpty(),
                personalContacts = ((map["personalContacts"] as? List<*>)?.mapNotNull { item ->
                    (item as? Map<*, *>)?.let { m ->
                        PersonalContact(
                            name = (m["name"] as? String).orEmpty(),
                            phone = (m["phone"] as? String).orEmpty(),
                            relation = (m["relation"] as? String).orEmpty(),
                        )
                    }
                } ?: emptyList()).filter { it.phone.isNotBlank() },
                updatedAt = (map["updatedAt"] as? Number)?.toLong() ?: 0L,
                createdAt = (map["createdAt"] as? Number)?.toLong() ?: 0L,
            )
        }
    }
}
