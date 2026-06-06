package com.test.contactsdirectory.ui

import android.app.Application
import android.util.Log
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.LiveData
import androidx.lifecycle.MutableLiveData
import androidx.lifecycle.viewModelScope
import com.test.contactsdirectory.data.Contact
import com.test.contactsdirectory.data.ContactRepository
import kotlinx.coroutines.FlowPreview
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.debounce
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.launch

@OptIn(FlowPreview::class)
class ContactViewModel(application: Application) : AndroidViewModel(application) {
    private val repository = ContactRepository(application)

    private val _searchQuery = MutableStateFlow("")
    val filteredContacts: Flow<List<Contact>> = _searchQuery
        .debounce(300)
        .flatMapLatest { query ->
            Log.d("Contacts", "→ Searching for: '$query'")
            repository.allContacts.map { contacts ->
                if (query.isEmpty()) {
                    contacts
                } else {
                    contacts.filter { it.name.contains(query, ignoreCase = true) }
                }
            }
        }

    val allContacts: Flow<List<Contact>> = repository.allContacts

    private val _isLoading = MutableLiveData<Boolean>()
    val isLoading: LiveData<Boolean> = _isLoading

    private val _error = MutableLiveData<String?>()
    val error: LiveData<String?> = _error

    fun loadContacts() {
        viewModelScope.launch {
            try {
                _isLoading.value = true
                _error.value = null
                repository.loadContactsFromDevice()
            } catch (e: Exception) {
                _error.value = e.message ?: "An error occurred"
            } finally {
                _isLoading.value = false
            }
        }
    }

    fun search(query: String) {
        viewModelScope.launch {
            _searchQuery.emit(query)
        }
    }
}
