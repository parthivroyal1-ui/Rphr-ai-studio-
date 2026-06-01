package com.example.data.database

import androidx.room.*
import com.example.data.model.UserProfile
import com.example.data.model.VideoGeneration
import kotlinx.coroutines.flow.Flow

@Dao
interface VideoDao {
    // --- User Profile ---
    @Query("SELECT * FROM user_profiles WHERE isLoggedIn = 1 LIMIT 1")
    fun getActiveUserFlow(): Flow<UserProfile?>

    @Query("SELECT * FROM user_profiles WHERE isLoggedIn = 1 LIMIT 1")
    suspend fun getActiveUserSync(): UserProfile?

    @Query("SELECT * FROM user_profiles WHERE email = :email")
    suspend fun getUserByEmail(email: String): UserProfile?

    @Query("SELECT * FROM user_profiles")
    fun getAllUsersFlow(): Flow<List<UserProfile>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertUser(userProfile: UserProfile)

    @Update
    suspend fun updateUser(userProfile: UserProfile)

    @Query("UPDATE user_profiles SET isLoggedIn = 0")
    suspend fun logoutAllUsers()

    // --- Video Generations ---
    @Query("SELECT * FROM video_generations ORDER BY timestamp DESC")
    fun getAllVideosFlow(): Flow<List<VideoGeneration>>

    @Query("SELECT * FROM video_generations WHERE id = :id")
    fun getVideoFlowById(id: Long): Flow<VideoGeneration?>

    @Query("SELECT * FROM video_generations WHERE id = :id")
    suspend fun getVideoSyncById(id: Long): VideoGeneration?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertVideo(video: VideoGeneration): Long

    @Update
    suspend fun updateVideo(video: VideoGeneration)

    @Delete
    suspend fun deleteVideo(video: VideoGeneration)

    @Query("DELETE FROM video_generations WHERE id = :id")
    suspend fun deleteVideoById(id: Long)
}
