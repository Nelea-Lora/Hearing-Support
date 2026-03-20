package com.example.hearingsupport.data.repository

import com.example.hearingsupport.data.local.db.ContactEntity
import com.example.hearingsupport.data.local.db.ContactsDao
import com.example.hearingsupport.data.local.mappers.toUi
import com.example.hearingsupport.feature.contacts.ContactUi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class LocalContactsRepository @Inject constructor(
    private val contactsDao: ContactsDao
) {
    fun observeContacts(): Flow<List<ContactUi>> {
        return contactsDao.observeAll().map { list -> list.map { it.toUi() } }
    }

    suspend fun addContact(name: String, email: String) {
        contactsDao.insert(
            ContactEntity(
                name = name,
                email = email
            )
        )
    }

    suspend fun deleteContact(id: Long) {
        contactsDao.deleteById(id)
    }

    suspend fun startCall(contactId: Long) {
    }
}