package com.example.data.repository

import com.example.data.database.VideoDao
import com.example.data.model.UserProfile
import com.example.data.model.VideoGeneration
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.firstOrNull

class VideoRepository(private val videoDao: VideoDao) {

    val activeUserFlow: Flow<UserProfile?> = videoDao.getActiveUserFlow()
    val allUsersFlow: Flow<List<UserProfile>> = videoDao.getAllUsersFlow()
    val allVideosFlow: Flow<List<VideoGeneration>> = videoDao.getAllVideosFlow()

    fun getVideoFlowById(id: Long): Flow<VideoGeneration?> {
        return videoDao.getVideoFlowById(id)
    }

    suspend fun getActiveUserSync() = videoDao.getActiveUserSync()

    suspend fun preseedUsers() {
        // Automatically preseed with default profiles if database is empty
        val existingAdmin = videoDao.getUserByEmail("parthivroyal1@gmail.com")
        if (existingAdmin == null) {
            videoDao.insertUser(
                UserProfile(
                    email = "parthivroyal1@gmail.com",
                    displayName = "Parthiv Royal",
                    credits = 150,
                    role = "admin",
                    isLoggedIn = true // Set this as logged in initially
                )
            )
        }
        val existingUser = videoDao.getUserByEmail("creator@flowai.com")
        if (existingUser == null) {
            videoDao.insertUser(
                UserProfile(
                    email = "creator@flowai.com",
                    displayName = "Telugu Creative",
                    credits = 100,
                    role = "user",
                    isLoggedIn = false
                )
            )
        }
    }

    suspend fun login(email: String, name: String, role: String = "user"): UserProfile {
        videoDao.logoutAllUsers()
        val existing = videoDao.getUserByEmail(email)
        val user = if (existing != null) {
            existing.copy(displayName = name, isLoggedIn = true)
        } else {
            UserProfile(email = email, displayName = name, credits = 100, role = role, isLoggedIn = true)
        }
        videoDao.insertUser(user)
        return user
    }

    suspend fun logout() {
        videoDao.logoutAllUsers()
    }

    suspend fun selectUser(email: String) {
        val user = videoDao.getUserByEmail(email) ?: return
        videoDao.logoutAllUsers()
        videoDao.insertUser(user.copy(isLoggedIn = true))
    }

    suspend fun insertVideo(video: VideoGeneration): Long {
        return videoDao.insertVideo(video)
    }

    suspend fun updateVideo(video: VideoGeneration) {
        videoDao.updateVideo(video)
    }

    suspend fun deleteVideo(video: VideoGeneration) {
        videoDao.deleteVideo(video)
    }

    suspend fun deleteVideoById(id: Long) {
        videoDao.deleteVideoById(id)
    }

    suspend fun deductCredits(email: String, amount: Int): Boolean {
        val user = videoDao.getUserByEmail(email) ?: return false
        if (user.credits < amount) return false
        val updatedUser = user.copy(credits = user.credits - amount)
        videoDao.insertUser(updatedUser)
        return true
    }

    suspend fun addCredits(email: String, amount: Int): Boolean {
        val user = videoDao.getUserByEmail(email) ?: return false
        val updatedUser = user.copy(credits = user.credits + amount)
        videoDao.insertUser(updatedUser)
        return true
    }

    suspend fun setCredits(email: String, amount: Int): Boolean {
        val user = videoDao.getUserByEmail(email) ?: return false
        val updatedUser = user.copy(credits = amount)
        videoDao.insertUser(updatedUser)
        return true
    }

    suspend fun setUserRole(email: String, role: String) {
        val user = videoDao.getUserByEmail(email) ?: return
        videoDao.insertUser(user.copy(role = role))
    }
}
