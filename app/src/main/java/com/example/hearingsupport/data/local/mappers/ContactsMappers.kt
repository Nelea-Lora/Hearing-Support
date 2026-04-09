package com.example.hearingsupport.data.local.mappers

import com.example.hearingsupport.data.local.db.ContactEntity
import com.example.hearingsupport.data.remote.ContactDto
import com.example.hearingsupport.feature.contacts.ContactUi

fun ContactEntity.toUi() = ContactUi(
    id = id,
    userId = userId,
    name = name,
    email = email
)

fun ContactDto.toEntity() = ContactEntity(
    id = 0L,
    ownerUserId = ownerUserId,
    userId = userId,
    name = name,
    email = email
)