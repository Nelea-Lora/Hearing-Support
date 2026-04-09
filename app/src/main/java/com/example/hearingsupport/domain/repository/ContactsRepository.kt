package com.example.hearingsupport.domain.repository

import kotlinx.coroutines.flow.Flow

interface ContactsRepository {
    fun observeContacts(ownerUserId: String): Flow<List<ContactModel>>
    suspend fun addContact(ownerUserId: String, userId: String, name: String, email: String)
    suspend fun findByUserIdOrEmail(ownerUserId: String, userId: String, email: String): ContactModel?
    suspend fun getByUserId(ownerUserId: String, userId: String): ContactModel?
    suspend fun deleteContact(ownerUserId: String, id: Long)
    suspend fun getById(ownerUserId: String, id: Long): ContactModel?
}
