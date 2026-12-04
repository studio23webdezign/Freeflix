package com.studio23webdezign.mpfinder

import android.content.ContentValues
import android.content.Context
import android.database.sqlite.SQLiteDatabase
import android.database.sqlite.SQLiteOpenHelper

/** Private on-device SQLite store for recent searches and saved audio links. */
class NativeStore(context: Context) : SQLiteOpenHelper(context, "mp3_finder.db", null, 1) {
    override fun onCreate(db: SQLiteDatabase) {
        db.execSQL("CREATE TABLE search_history (id INTEGER PRIMARY KEY AUTOINCREMENT, query TEXT NOT NULL, result_count INTEGER NOT NULL, searched_at INTEGER NOT NULL)")
        db.execSQL("CREATE TABLE saved_audio (id INTEGER PRIMARY KEY AUTOINCREMENT, title TEXT NOT NULL, url TEXT NOT NULL UNIQUE, source TEXT NOT NULL, format TEXT NOT NULL, saved_at INTEGER NOT NULL)")
    }

    override fun onUpgrade(db: SQLiteDatabase, oldVersion: Int, newVersion: Int) {
        // Versioned migrations will be added when the local schema changes.
    }

    fun recordSearch(query: String, resultCount: Int) {
        writableDatabase.insert("search_history", null, ContentValues().apply {
            put("query", query)
            put("result_count", resultCount)
            put("searched_at", System.currentTimeMillis())
        })
    }

    fun saveAudio(result: AudioResult) {
        writableDatabase.insertWithOnConflict("saved_audio", null, ContentValues().apply {
            put("title", result.title)
            put("url", result.url)
            put("source", result.source)
            put("format", result.format)
            put("saved_at", System.currentTimeMillis())
        }, SQLiteDatabase.CONFLICT_REPLACE)
    }
}