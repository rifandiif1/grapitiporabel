package com.rifandi.antigravitypocket.data

import android.content.ContentValues
import android.content.Context
import android.database.sqlite.SQLiteDatabase
import android.database.sqlite.SQLiteOpenHelper

class ChatDatabase(context: Context) :
    SQLiteOpenHelper(context, "antigravity_chat.db", null, 1) {

    override fun onCreate(db: SQLiteDatabase) {
        db.execSQL(
            """
            CREATE TABLE sessions (
                id INTEGER PRIMARY KEY AUTOINCREMENT,
                title TEXT NOT NULL,
                repo_full_name TEXT,
                updated_at INTEGER NOT NULL
            )
            """.trimIndent()
        )
        db.execSQL(
            """
            CREATE TABLE messages (
                id INTEGER PRIMARY KEY AUTOINCREMENT,
                session_id INTEGER NOT NULL,
                role TEXT NOT NULL,
                content TEXT NOT NULL,
                timestamp INTEGER NOT NULL,
                FOREIGN KEY(session_id) REFERENCES sessions(id) ON DELETE CASCADE
            )
            """.trimIndent()
        )
    }

    override fun onConfigure(db: SQLiteDatabase) {
        super.onConfigure(db)
        db.setForeignKeyConstraintsEnabled(true)
    }

    override fun onUpgrade(db: SQLiteDatabase, oldVersion: Int, newVersion: Int) {
        db.execSQL("DROP TABLE IF EXISTS messages")
        db.execSQL("DROP TABLE IF EXISTS sessions")
        onCreate(db)
    }

    fun createSession(title: String, repoFullName: String?): ChatSession {
        val now = System.currentTimeMillis()
        val values = ContentValues().apply {
            put("title", title)
            put("repo_full_name", repoFullName)
            put("updated_at", now)
        }
        val id = writableDatabase.insert("sessions", null, values)
        return ChatSession(id = id, title = title, repoFullName = repoFullName, updatedAt = now)
    }

    fun getSessions(): List<ChatSession> {
        val list = mutableListOf<ChatSession>()
        readableDatabase.rawQuery(
            "SELECT id, title, repo_full_name, updated_at FROM sessions ORDER BY updated_at DESC",
            null
        ).use { cursor ->
            while (cursor.moveToNext()) {
                list.add(
                    ChatSession(
                        id = cursor.getLong(0),
                        title = cursor.getString(1),
                        repoFullName = cursor.getString(2),
                        updatedAt = cursor.getLong(3)
                    )
                )
            }
        }
        return list
    }

    fun updateSessionTitle(sessionId: Long, title: String) {
        val values = ContentValues().apply {
            put("title", title)
            put("updated_at", System.currentTimeMillis())
        }
        writableDatabase.update("sessions", values, "id = ?", arrayOf(sessionId.toString()))
    }

    fun deleteSession(sessionId: Long) {
        writableDatabase.delete("sessions", "id = ?", arrayOf(sessionId.toString()))
    }

    fun addMessage(sessionId: Long, role: String, content: String): ChatMessage {
        val now = System.currentTimeMillis()
        val values = ContentValues().apply {
            put("session_id", sessionId)
            put("role", role)
            put("content", content)
            put("timestamp", now)
        }
        val id = writableDatabase.insert("messages", null, values)
        val sessionUpdate = ContentValues().apply { put("updated_at", now) }
        writableDatabase.update("sessions", sessionUpdate, "id = ?", arrayOf(sessionId.toString()))
        return ChatMessage(id = id, sessionId = sessionId, role = role, content = content, timestamp = now)
    }

    fun getMessages(sessionId: Long): List<ChatMessage> {
        val list = mutableListOf<ChatMessage>()
        readableDatabase.rawQuery(
            "SELECT id, session_id, role, content, timestamp FROM messages WHERE session_id = ? ORDER BY id ASC",
            arrayOf(sessionId.toString())
        ).use { cursor ->
            while (cursor.moveToNext()) {
                list.add(
                    ChatMessage(
                        id = cursor.getLong(0),
                        sessionId = cursor.getLong(1),
                        role = cursor.getString(2),
                        content = cursor.getString(3),
                        timestamp = cursor.getLong(4)
                    )
                )
            }
        }
        return list
    }
}
