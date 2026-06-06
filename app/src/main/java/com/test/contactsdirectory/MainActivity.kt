package com.test.contactsdirectory

import android.Manifest
import android.content.pm.PackageManager
import android.os.Build
import android.os.Bundle
import android.text.Editable
import android.text.TextWatcher
import android.util.Log
import android.view.View
import android.widget.Toast
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.viewModels
import androidx.appcompat.app.AppCompatActivity
import androidx.core.app.ActivityCompat
import androidx.core.content.ContextCompat
import androidx.lifecycle.lifecycleScope
import com.test.contactsdirectory.databinding.ActivityMainBinding
import com.test.contactsdirectory.ui.ContactAdapter
import com.test.contactsdirectory.ui.ContactViewModel
import kotlinx.coroutines.launch

class MainActivity : AppCompatActivity() {
    private lateinit var binding: ActivityMainBinding
    private val viewModel: ContactViewModel by viewModels()
    private val adapter = ContactAdapter()

    companion object {
        private const val PERMISSION_REQUEST_CODE = 2001
        private const val DELETE_PERMISSION_CODE = 2002
    }

    private var pendingDeleteUri: android.net.Uri? = null

    private val permissionLauncher = registerForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { isGranted ->
        if (isGranted) {
            Log.i("Contacts", "✓ Permission granted - loading contacts now")
            loadContacts()
        } else {
            Log.w("Contacts", "✗ Permission denied - cannot load contacts")
        }
    }

    private val deletePermissionLauncher = registerForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { isGranted ->
        if (isGranted) {
            Log.i("Contacts", "✓ Delete permission granted")
            if (pendingDeleteUri != null) {
                try {
                    contentResolver.delete(pendingDeleteUri!!, null, null)
                    Log.i("Contacts", "✓ Contact removed successfully")
                    Toast.makeText(this, "Contact deleted ✓", Toast.LENGTH_SHORT).show()
                    loadContacts()
                } catch (e: Exception) {
                    Log.e("Contacts", "✗ Failed to delete: ${e.message}")
                    Toast.makeText(this, "Failed to delete contact", Toast.LENGTH_SHORT).show()
                }
                pendingDeleteUri = null
            }
        } else {
            Log.w("Contacts", "✗ Delete permission denied")
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        binding = ActivityMainBinding.inflate(layoutInflater)
        setContentView(binding.root)
        initData()
        setupRecyclerView()
        setupObservers()
        setupListeners()
    }

    private fun initData() {
        if (hasContactsPermission()) {
            loadContacts()
        } else {
            requestContactsPermission()
        }
    }

    private fun setupRecyclerView() {
        adapter.setOnDeleteListener { contactUri ->
            Log.d("MainACtivity", "inside delete")
            if (hasDeletePermission()) {
                Log.i("MainACtivity", " permission yess")
                deleteContact(contactUri)
            } else {
                Log.i("MainACtivity", "need permission first")
                pendingDeleteUri = contactUri
                deletePermissionLauncher.launch(Manifest.permission.WRITE_CONTACTS)
            }
        }
        binding.contactsRV.adapter = adapter
    }

    private fun hasDeletePermission() =
        ContextCompat.checkSelfPermission(this, Manifest.permission.WRITE_CONTACTS) == PackageManager.PERMISSION_GRANTED

    private fun deleteContact(contactUri: android.net.Uri) {
        try {
            contentResolver.delete(contactUri, null, null)
            Log.i("Contacts", " deleted successfully")
            Toast.makeText(this, "Contact deleted ✓", Toast.LENGTH_SHORT).show()
            loadContacts()
        } catch (e: Exception) {
            Log.e("Contacts", " failure in deletion ${e.message}")
            Toast.makeText(this, "Delete failed", Toast.LENGTH_SHORT).show()
        }
    }

    private fun setupObservers() {
        lifecycleScope.launch {
            viewModel.filteredContacts.collect { contacts ->
                adapter.submitList(contacts)
            }
        }

        viewModel.isLoading.observe(this) { isLoading ->
            binding.loadingPB.visibility = if (isLoading) View.VISIBLE else View.GONE
        }

        viewModel.error.observe(this) { error ->
            binding.errorTV.visibility = if (error != null) View.VISIBLE else View.GONE
            binding.errorTV.text = error
        }
    }

    private fun setupListeners() {
        binding.etSearch.addTextChangedListener(object : TextWatcher {
            override fun beforeTextChanged(s: CharSequence?, start: Int, count: Int, after: Int) {}

            override fun onTextChanged(s: CharSequence?, start: Int, before: Int, count: Int) {
                val query = s?.toString() ?: ""
                Log.d("Contacts", "→ Searching: '$query'")
                viewModel.search(query)
            }

            override fun afterTextChanged(s: Editable?) {}
        })
    }

    private fun loadContacts() {
        viewModel.loadContacts()
    }

    private fun hasContactsPermission(): Boolean {
        return ContextCompat.checkSelfPermission(this, Manifest.permission.READ_CONTACTS) == PackageManager.PERMISSION_GRANTED
    }

    private fun requestContactsPermission() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            permissionLauncher.launch(Manifest.permission.READ_CONTACTS)
        } else {
            ActivityCompat.requestPermissions(
                this,
                arrayOf(Manifest.permission.READ_CONTACTS),
                PERMISSION_REQUEST_CODE
            )
        }
    }

    override fun onRequestPermissionsResult(
        requestCode: Int,
        permissions: Array<String>,
        grantResults: IntArray
    ) {
        super.onRequestPermissionsResult(requestCode, permissions, grantResults)
        if (requestCode == PERMISSION_REQUEST_CODE && grantResults.isNotEmpty() &&
            grantResults[0] == PackageManager.PERMISSION_GRANTED
        ) {
            loadContacts()
        }
    }

}