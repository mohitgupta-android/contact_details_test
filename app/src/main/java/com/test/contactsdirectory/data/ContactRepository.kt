package com.test.contactsdirectory.data

import android.content.Context
import android.provider.ContactsContract
import androidx.lifecycle.LiveData
import androidx.lifecycle.MutableLiveData
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

class ContactRepository(context: Context) {
    private val appContext = context.applicationContext
    private val _allContacts = MutableLiveData<List<Contact>>()
    val allContacts: LiveData<List<Contact>> = _allContacts

    suspend fun loadContactsFromDevice() {
        withContext(Dispatchers.IO) {
            val contacts = fetchContactsFromProvider()
            _allContacts.postValue(contacts)
        }
    }

    private fun fetchContactsFromProvider(): List<Contact> {
        val contacts = mutableListOf<Contact>()
        val contentResolver = appContext.contentResolver

        val projection = arrayOf(
            ContactsContract.Contacts._ID,
            ContactsContract.Contacts.LOOKUP_KEY,
            ContactsContract.Contacts.DISPLAY_NAME,
            ContactsContract.Contacts.HAS_PHONE_NUMBER
        )

        contentResolver.query(
            ContactsContract.Contacts.CONTENT_URI,
            projection,
            null,
            null,
            ContactsContract.Contacts.DISPLAY_NAME + " ASC"
        )?.use { cursor ->
            while (cursor.moveToNext()) {
                val id = cursor.getString(cursor.getColumnIndexOrThrow(ContactsContract.Contacts._ID))
                val lookupKey = cursor.getString(cursor.getColumnIndexOrThrow(ContactsContract.Contacts.LOOKUP_KEY))
                val name = cursor.getString(cursor.getColumnIndexOrThrow(ContactsContract.Contacts.DISPLAY_NAME))
                val hasPhone = cursor.getInt(cursor.getColumnIndexOrThrow(ContactsContract.Contacts.HAS_PHONE_NUMBER)) > 0

                var phoneNumber = ""
                if (hasPhone) {
                    phoneNumber = getPhoneNumber(id)
                }

                contacts.add(Contact(
                    id = id,
                    lookupKey = lookupKey,
                    name = name,
                    phoneNumber = phoneNumber
                ))
            }
        }

        return contacts
    }

    private fun getPhoneNumber(contactId: String): String {
        val contentResolver = appContext.contentResolver
        val phoneProjection = arrayOf(ContactsContract.CommonDataKinds.Phone.NUMBER)

        val phoneCursor = contentResolver.query(
            ContactsContract.CommonDataKinds.Phone.CONTENT_URI,
            phoneProjection,
            "${ContactsContract.CommonDataKinds.Phone.CONTACT_ID} = ?",
            arrayOf(contactId),
            null
        )

        return phoneCursor?.use { cursor ->
            if (cursor.moveToFirst()) {
                cursor.getString(cursor.getColumnIndexOrThrow(ContactsContract.CommonDataKinds.Phone.NUMBER))
            } else {
                ""
            }
        } ?: ""
    }
}
