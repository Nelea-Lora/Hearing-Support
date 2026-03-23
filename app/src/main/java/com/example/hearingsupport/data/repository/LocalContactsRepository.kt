package com.example.hearingsupport.data.repository

import com.example.hearingsupport.data.local.db.ContactEntity
import com.example.hearingsupport.data.local.db.ContactsDao
import com.example.hearingsupport.domain.repository.ContactModel
import com.example.hearingsupport.domain.repository.ContactsRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class LocalContactsRepository @Inject constructor(
    private val contactsDao: ContactsDao
) : ContactsRepository {

    override fun observeContacts(): Flow<List<ContactModel>> {
        return contactsDao.observeAll().map { list ->
            list.map {
                ContactModel(
                    id = it.id,
                    name = it.name,
                    email = it.email
                )
            }
        }
    }

    override suspend fun addContact(name: String, email: String) {
        contactsDao.insert(
            ContactEntity(
                name = name.trim(),
                email = email.trim()
            )
        )
    }

    override suspend fun deleteContact(id: Long) {
        contactsDao.deleteById(id)
    }

    override suspend fun getById(id: Long): ContactModel? {
        return contactsDao.getById(id)?.let {
            ContactModel(
                id = it.id,
                name = it.name,
                email = it.email
            )
        }
    }
}