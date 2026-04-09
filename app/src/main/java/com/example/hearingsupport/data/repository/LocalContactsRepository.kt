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

    override fun observeContacts(ownerUserId: String): Flow<List<ContactModel>> {
        return contactsDao.observeAll(ownerUserId).map { list ->
            list.map {
                ContactModel(
                    id = it.id,
                    userId = it.userId,
                    name = it.name,
                    email = it.email
                )
            }
        }
    }

    override suspend fun addContact(ownerUserId: String, userId: String, name: String, email: String) {
        contactsDao.insert(
            ContactEntity(
                ownerUserId = ownerUserId,
                userId = userId,
                name = name.trim(),
                email = email.trim().lowercase()
            )
        )
    }

    override suspend fun findByUserIdOrEmail(ownerUserId: String, userId: String, email: String): ContactModel? {
        return contactsDao.getByOwnerAndUserIdOrEmail(
            ownerUserId = ownerUserId,
            userId = userId,
            email = email.trim().lowercase()
        )?.let {
            ContactModel(
                id = it.id,
                userId = it.userId,
                name = it.name,
                email = it.email
            )
        }
    }

    override suspend fun getByUserId(ownerUserId: String, userId: String): ContactModel? {
        return contactsDao.getByOwnerAndUserId(
            ownerUserId = ownerUserId,
            userId = userId
        )?.let {
            ContactModel(
                id = it.id,
                userId = it.userId,
                name = it.name,
                email = it.email
            )
        }
    }

    override suspend fun deleteContact(ownerUserId: String, id: Long) {
        contactsDao.deleteById(id, ownerUserId)
    }

    override suspend fun getById(ownerUserId: String, id: Long): ContactModel? {
        return contactsDao.getById(id, ownerUserId)?.let {
            ContactModel(
                id = it.id,
                userId = it.userId,
                name = it.name,
                email = it.email
            )
        }
    }
}
