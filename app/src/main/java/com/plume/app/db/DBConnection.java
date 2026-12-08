package com.plume.app.db;

import android.content.ContentValues;
import android.content.Context;
import android.database.Cursor;
import android.database.sqlite.SQLiteDatabase;
import android.database.sqlite.SQLiteOpenHelper;

import com.plume.app.model.Chat;
import com.plume.app.model.Message;

import java.util.ArrayList;
import java.util.List;

public class DBConnection extends SQLiteOpenHelper {

    private static final String DATABASE_NAME = "plume.db";
    private static final int DATABASE_VERSION = 1;

    private static DBConnection instance;

    public static synchronized DBConnection getInstance(Context context) {
        if (instance == null) {
            instance = new DBConnection(context.getApplicationContext());
        }
        return instance;
    }

    private DBConnection(Context context) {
        super(context, DATABASE_NAME, null, DATABASE_VERSION);
    }

    @Override
    public void onConfigure(SQLiteDatabase db) {
        super.onConfigure(db);
        db.setForeignKeyConstraintsEnabled(true);
    }

    @Override
    public void onCreate(SQLiteDatabase db) {
        String createChatsTable = "CREATE TABLE chats (" +
                "id INTEGER PRIMARY KEY AUTOINCREMENT, " +
                "title TEXT, " +
                "created_at INTEGER);";

        String createMessagesTable = "CREATE TABLE messages (" +
                "id INTEGER PRIMARY KEY AUTOINCREMENT, " +
                "chat_id INTEGER, " +
                "role TEXT, " +
                "content TEXT, " +
                "created_at INTEGER, " +
                "FOREIGN KEY(chat_id) REFERENCES chats(id) ON DELETE CASCADE);";

        db.execSQL(createChatsTable);
        db.execSQL(createMessagesTable);
    }

    @Override
    public void onUpgrade(SQLiteDatabase db, int oldVersion, int newVersion) {
        db.execSQL("DROP TABLE IF EXISTS messages");
        db.execSQL("DROP TABLE IF EXISTS chats");
        onCreate(db);
    }

    public synchronized long createChat(String title) {
        SQLiteDatabase db = getWritableDatabase();
        ContentValues values = new ContentValues();
        values.put("title", title);
        values.put("created_at", System.currentTimeMillis());
        return db.insert("chats", null, values);
    }

    public synchronized void updateChatTitle(long chatId, String title) {
        SQLiteDatabase db = getWritableDatabase();
        ContentValues values = new ContentValues();
        values.put("title", title);
        db.update("chats", values, "id = ?", new String[]{String.valueOf(chatId)});
    }

    public synchronized void deleteChat(long chatId) {
        SQLiteDatabase db = getWritableDatabase();
        db.delete("chats", "id = ?", new String[]{String.valueOf(chatId)});
    }

    public synchronized List<Chat> getAllChats() {
        List<Chat> chatList = new ArrayList<>();
        SQLiteDatabase db = getReadableDatabase();
        Cursor cursor = db.rawQuery("SELECT id, title, created_at FROM chats ORDER BY created_at DESC", null);
        if (cursor != null) {
            try {
                if (cursor.moveToFirst()) {
                    do {
                        long id = cursor.getLong(0);
                        String title = cursor.getString(1);
                        long createdAt = cursor.getLong(2);
                        chatList.add(new Chat(id, title, createdAt));
                    } while (cursor.moveToNext());
                }
            } finally {
                cursor.close();
            }
        }
        return chatList;
    }

    public synchronized Chat getChatById(long chatId) {
        SQLiteDatabase db = getReadableDatabase();
        Cursor cursor = db.rawQuery("SELECT id, title, created_at FROM chats WHERE id = ?", new String[]{String.valueOf(chatId)});
        Chat chat = null;
        if (cursor != null) {
            try {
                if (cursor.moveToFirst()) {
                    long id = cursor.getLong(0);
                    String title = cursor.getString(1);
                    long createdAt = cursor.getLong(2);
                    chat = new Chat(id, title, createdAt);
                }
            } finally {
                cursor.close();
            }
        }
        return chat;
    }

    public synchronized long insertMessage(long chatId, String role, String content, long createdAt) {
        SQLiteDatabase db = getWritableDatabase();
        ContentValues values = new ContentValues();
        values.put("chat_id", chatId);
        values.put("role", role);
        values.put("content", content);
        values.put("created_at", createdAt);
        return db.insert("messages", null, values);
    }

    public synchronized List<Message> getMessagesForChat(long chatId) {
        List<Message> messageList = new ArrayList<>();
        SQLiteDatabase db = getReadableDatabase();
        Cursor cursor = db.rawQuery("SELECT id, chat_id, role, content, created_at FROM messages WHERE chat_id = ? ORDER BY created_at ASC, id ASC", new String[]{String.valueOf(chatId)});
        if (cursor != null) {
            try {
                if (cursor.moveToFirst()) {
                    do {
                        long id = cursor.getLong(0);
                        long cId = cursor.getLong(1);
                        String role = cursor.getString(2);
                        String content = cursor.getString(3);
                        long createdAt = cursor.getLong(4);
                        messageList.add(new Message(id, cId, role, content, createdAt));
                    } while (cursor.moveToNext());
                }
            } finally {
                cursor.close();
            }
        }
        return messageList;
    }
}