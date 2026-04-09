package com.example.hearingsupport.data.local.db

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

@Dao
interface ContactsDao {
    @Query("SELECT * FROM contacts WHERE ownerUserId = :ownerUserId ORDER BY name ASC")
    fun observeAll(ownerUserId: String): Flow<List<ContactEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(contact: ContactEntity)

    @Query("DELETE FROM contacts WHERE id = :id AND ownerUserId = :ownerUserId")
    suspend fun deleteById(id: Long, ownerUserId: String)

    @Query("SELECT * FROM contacts WHERE id = :id AND ownerUserId = :ownerUserId LIMIT 1")
    suspend fun getById(id: Long, ownerUserId: String): ContactEntity?

    @Query("SELECT * FROM contacts WHERE ownerUserId = :ownerUserId AND (userId = :userId OR email = :email) LIMIT 1")
    suspend fun getByOwnerAndUserIdOrEmail(
        ownerUserId: String,
        userId: String,
        email: String
    ): ContactEntity?

    @Query("SELECT * FROM contacts WHERE ownerUserId = :ownerUserId AND userId = :userId LIMIT 1")
    suspend fun getByOwnerAndUserId(
        ownerUserId: String,
        userId: String
    ): ContactEntity?
}
