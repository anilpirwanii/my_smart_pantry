package com.example.mysmartpantry.domain
import kotlinx.coroutines.flow.Flow

interface UserRepository {
    fun profile(): Flow<UserProfile>
    suspend fun updateProfile(p: UserProfile)
}