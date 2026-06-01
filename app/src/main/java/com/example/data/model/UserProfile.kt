package com.example.data.model

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "user_profiles")
data class UserProfile(
    @PrimaryKey val email: String,
    val displayName: String,
    val credits: Int = 100,
    val role: String = "user", // "user" or "admin"
    val isLoggedIn: Boolean = false
)
