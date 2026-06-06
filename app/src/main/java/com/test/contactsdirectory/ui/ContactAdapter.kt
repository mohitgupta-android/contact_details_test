package com.test.contactsdirectory.ui

import android.app.AlertDialog
import android.content.Intent
import android.net.Uri
import android.provider.ContactsContract
import android.util.Log
import android.view.LayoutInflater
import android.view.ViewGroup
import androidx.recyclerview.widget.DiffUtil
import androidx.recyclerview.widget.ListAdapter
import androidx.recyclerview.widget.RecyclerView
import com.test.contactsdirectory.data.Contact
import com.test.contactsdirectory.databinding.ContactItemBinding

class ContactAdapter : ListAdapter<Contact, ContactAdapter.ContactViewHolder>(ContactDiffCallback()) {
    private var onDeleteListener: ((Uri) -> Unit)? = null

    fun setOnDeleteListener(listener: (Uri) -> Unit) {
        this.onDeleteListener = listener
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): ContactViewHolder {
        val binding = ContactItemBinding.inflate(LayoutInflater.from(parent.context), parent, false)
        return ContactViewHolder(binding)
    }

    override fun onBindViewHolder(holder: ContactViewHolder, position: Int) {
        holder.bind(getItem(position))
    }

    inner class ContactViewHolder(private val binding: ContactItemBinding) : RecyclerView.ViewHolder(binding.root) {
        fun bind(contact: Contact) {
            binding.apply {
                contactName.text = contact.name
                contactPhone.text = contact.phoneNumber.ifEmpty { "No phone number" }
                root.setOnClickListener {
                    val intent = Intent(Intent.ACTION_VIEW).apply {
                        data = ContactsContract.Contacts.getLookupUri(contact.id.toLong(), contact.lookupKey)
                    }
                    itemView.context.startActivity(intent)
                }
                root.setOnLongClickListener {
                    showDeleteConfirmation(contact)
                    true
                }
            }
        }

        private fun showDeleteConfirmation(contact: Contact) {
            Log.d("Contacts", " Long pressing: ${contact.name}")
                    Log.i("Contacts", " Deleting... ${contact.name}")
                    val contactUri = ContactsContract.Contacts.getLookupUri(contact.id.toLong(), contact.lookupKey)
                    onDeleteListener?.invoke(contactUri)

        }
    }
}

class ContactDiffCallback : DiffUtil.ItemCallback<Contact>() {
    override fun areItemsTheSame(oldItem: Contact, newItem: Contact) = oldItem.id == newItem.id
    override fun areContentsTheSame(oldItem: Contact, newItem: Contact) = oldItem == newItem
}
