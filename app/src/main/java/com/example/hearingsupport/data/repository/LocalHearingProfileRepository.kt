package com.example.hearingsupport.data.repository

import com.example.hearingsupport.data.local.db.HearingProfileDao
import com.example.hearingsupport.data.local.db.UserHearingProfileEntity
import com.example.hearingsupport.domain.repository.HearingEqBand
import com.example.hearingsupport.domain.repository.HearingProfileRepository
import javax.inject.Inject

class LocalHearingProfileRepository @Inject constructor(
    private val dao: HearingProfileDao) : HearingProfileRepository {

    override suspend fun saveProfile(userId: Long, items: List<HearingEqBand>) {
        dao.clearForUser(userId)
        dao.insertAll(
            items.map {
                UserHearingProfileEntity(
                    userId = userId,
                    frequencyHz = it.frequencyHz,
                    boostDb = it.boostDb,
                    createdAt = System.currentTimeMillis()
                )
            }
        )
    }

    override suspend fun getProfile(userId: Long): List<HearingEqBand> =
        dao.getProfile(userId).map {
            HearingEqBand(
                frequencyHz = it.frequencyHz,
                boostDb = it.boostDb
            )
        }
}