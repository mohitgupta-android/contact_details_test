package com.test.contactsdirectory.data

data class Contact(
    val id: String,
    val lookupKey: String,
    val name: String,
    val phoneNumber: String,
    val email: String? = null
)
