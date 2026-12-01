package com.agcst.nexus.data.model

data class RegistrationForm(
    val name: String,
    val email: String,
    val phone: String,
    val city: String,
    val emergencyContactName: String,
    val emergencyContactPhone: String,
    val emergencyContactRelation: String,
    val password: String,
    val role: UserRole,
) {
    fun toProfile(uid: String, now: Long = System.currentTimeMillis()): UserProfile = UserProfile(
        uid = uid,
        name = name.trim(),
        email = email.trim().lowercase(),
        phone = phone.trim(),
        city = city.trim(),
        emergencyContactName = emergencyContactName.trim(),
        emergencyContactPhone = emergencyContactPhone.trim(),
        emergencyContactRelation = emergencyContactRelation.trim(),
        role = role,
        updatedAt = now,
        createdAt = now,
    )
}
