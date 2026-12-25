package com.shoughi.calendar.data

import android.Manifest
import android.content.Context
import android.content.pm.PackageManager
import androidx.core.content.ContextCompat
import com.shoughi.calendar.domain.Birthdays
import java.time.LocalDate

/**
 * Reads birthdays out of the phone's contacts, and nothing else.
 *
 * The app asks for the contacts permission only when he turns birthdays on, reads the birthday
 * field, and never writes anything back. A phone with no permission, or no birthdays, is an empty
 * list rather than an error.
 */
object BirthdayReader {

    data class Birthday(val name: String, val date: LocalDate)

    fun allowed(context: Context): Boolean =
        ContextCompat.checkSelfPermission(context, Manifest.permission.READ_CONTACTS) ==
            PackageManager.PERMISSION_GRANTED

    fun read(context: Context): List<Birthday> {
        if (!allowed(context)) return emptyList()
        val projection = arrayOf(
            android.provider.ContactsContract.Contacts.DISPLAY_NAME,
            android.provider.ContactsContract.CommonDataKinds.Event.START_DATE
        )
        val selection = android.provider.ContactsContract.Data.MIMETYPE + " = ? AND " +
            android.provider.ContactsContract.CommonDataKinds.Event.TYPE + " = ?"
        val args = arrayOf(
            android.provider.ContactsContract.CommonDataKinds.Event.CONTENT_ITEM_TYPE,
            android.provider.ContactsContract.CommonDataKinds.Event.TYPE_BIRTHDAY.toString()
        )
        val found = mutableListOf<Birthday>()
        // A phone can refuse the query even with the permission, and a broken provider must not take
        // the app down with it: birthdays are a convenience, not a reason to crash.
        runCatching {
            context.contentResolver.query(
                android.provider.ContactsContract.Data.CONTENT_URI,
                projection,
                selection,
                args,
                null
            )?.use { cursor ->
                val nameColumn = cursor.getColumnIndex(projection[0])
                val dateColumn = cursor.getColumnIndex(projection[1])
                while (cursor.moveToNext()) {
                    val name = cursor.getString(nameColumn)?.trim().orEmpty()
                    if (name.isEmpty()) continue
                    val date = Birthdays.parse(cursor.getString(dateColumn)) ?: continue
                    found.add(Birthday(name, date))
                }
            }
        }
        return found.distinctBy { it.name to it.date }
    }
}
