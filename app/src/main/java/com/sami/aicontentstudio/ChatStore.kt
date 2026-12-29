package com.sami.aicontentstudio.data

import android.content.ContentValues
import android.content.Context
import android.database.sqlite.SQLiteDatabase
import android.database.sqlite.SQLiteOpenHelper

data class ChatMessage(val role: String, val text: String, val time: Long = System.currentTimeMillis())

/** Tiny on-device SQLite history store; no cloud chat history is used. */
class ChatStore(context: Context) : SQLiteOpenHelper(context, "sami_chat.db", null, 1) {
    override fun onCreate(db: SQLiteDatabase) {
        db.execSQL(
            "CREATE TABLE messages (id INTEGER PRIMARY KEY AUTOINCREMENT, role TEXT NOT NULL, text TEXT NOT NULL, created_at INTEGER NOT NULL)"
        )
    }

    override fun onUpgrade(db: SQLiteDatabase, oldVersion: Int, newVersion: Int) = Unit

    fun add(message: ChatMessage) {
        val values = ContentValues().apply {
            put("role", message.role)
            put("text", message.text)
            put("created_at", message.time)
        }
        writableDatabase.insert("messages", null, values)
    }

    fun getAll(): List<ChatMessage> {
        val result = mutableListOf<ChatMessage>()
        readableDatabase.rawQuery(
            "SELECT role, text, created_at FROM messages ORDER BY id ASC", null
        ).use { cursor ->
            while (cursor.moveToNext()) {
                result += ChatMessage(cursor.getString(0), cursor.getString(1), cursor.getLong(2))
            }
        }
        return result
    }

    fun clear() {
        writableDatabase.delete("messages", null, null)
    }
}
