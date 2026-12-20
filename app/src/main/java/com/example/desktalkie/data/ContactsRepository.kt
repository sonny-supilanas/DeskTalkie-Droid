package com.example.desktalkie.data

import android.content.Context
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import org.json.JSONArray
import org.json.JSONObject

class ContactsRepository(context: Context) {

    private val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    private val _contacts = MutableStateFlow(load())
    val contacts: StateFlow<List<Contact>> = _contacts.asStateFlow()

    fun add(contact: Contact) {
        update(_contacts.value + contact)
    }

    fun remove(contact: Contact) {
        update(_contacts.value.filterNot { it.id == contact.id })
    }

    private fun update(list: List<Contact>) {
        _contacts.value = list
        persist(list)
    }

    private fun load(): List<Contact> {
        val raw = prefs.getString(KEY_CONTACTS, null) ?: return emptyList()
        return runCatching {
            val array = JSONArray(raw)
            (0 until array.length()).map { index ->
                val obj = array.getJSONObject(index)
                Contact(
                    id = obj.getString("id"),
                    name = obj.getString("name"),
                    sipUri = obj.getString("sipUri"),
                )
            }
        }.getOrDefault(emptyList())
    }

    private fun persist(list: List<Contact>) {
        val array = JSONArray()
        list.forEach { contact ->
            array.put(
                JSONObject()
                    .put("id", contact.id)
                    .put("name", contact.name)
                    .put("sipUri", contact.sipUri),
            )
        }
        prefs.edit().putString(KEY_CONTACTS, array.toString()).apply()
    }

    private companion object {
        const val PREFS_NAME = "contacts"
        const val KEY_CONTACTS = "contacts_json"
    }
}
