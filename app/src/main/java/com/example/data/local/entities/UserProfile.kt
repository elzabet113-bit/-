package com.example.data.local.entities

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "user_profile")
data class UserProfile(
    @PrimaryKey
    val id: Int = DEFAULT_PROFILE_ID,
    val name: String = "",
    val age: Int? = null,
    val height: Double? = null,
    val weight: Double? = null,
    val preferredLanguage: String = "ar",
    val preferredTheme: String = "SYSTEM"
) {
    companion object {
        const val DEFAULT_PROFILE_ID = 1
    }
}
