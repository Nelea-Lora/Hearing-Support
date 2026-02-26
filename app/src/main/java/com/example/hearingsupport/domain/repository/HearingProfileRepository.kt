package com.example.hearingsupport.domain.repository


interface HearingProfileRepository {
    suspend fun saveProfile(userId: Long, items: List<HearingEqBand>)
    suspend fun getProfile(userId: Long): List<HearingEqBand>
}