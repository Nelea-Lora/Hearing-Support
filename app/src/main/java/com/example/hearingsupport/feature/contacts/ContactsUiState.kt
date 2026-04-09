package com.example.hearingsupport.feature.contacts

data class ContactsUiState(
    val contacts: List<ContactUi> = emptyList(),
    val isLoading: Boolean = false
)