package com.example.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase
import com.example.data.model.Note
import com.example.data.model.Tag

@Database(entities = [Note::class, Tag::class, ConversationEntity::class, ChatSessionEntity::class, MemoryEntity::class], version = 13, exportSchema = false)
abstract class NoteDatabase : RoomDatabase() {
    abstract val noteDao: NoteDao
    abstract val tagDao: TagDao
    abstract val conversationDao: ConversationDao
    abstract val chatSessionDao: ChatSessionDao
    abstract val memoryDao: MemoryDao

    companion object {
        @Volatile
        private var INSTANCE: NoteDatabase? = null

        private val MIGRATION_4_5 = object : Migration(4, 5) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("""
                    CREATE TABLE IF NOT EXISTS conversations (
                        id INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                        noteId INTEGER NOT NULL,
                        role TEXT NOT NULL,
                        content TEXT NOT NULL,
                        processingTimeMs INTEGER,
                        timestamp INTEGER NOT NULL DEFAULT 0
                    )
                """)
            }
        }

        private val MIGRATION_5_6 = object : Migration(5, 6) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("""
                    CREATE TABLE IF NOT EXISTS chat_sessions (
                        id INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                        title TEXT NOT NULL DEFAULT 'New Chat',
                        noteId INTEGER,
                        noteTitle TEXT,
                        backend TEXT NOT NULL DEFAULT 'ollama',
                        modelName TEXT,
                        createdAt INTEGER NOT NULL,
                        updatedAt INTEGER NOT NULL,
                        messageCount INTEGER NOT NULL DEFAULT 0,
                        isPinned INTEGER NOT NULL DEFAULT 0
                    )
                """)
                db.execSQL("ALTER TABLE conversations ADD COLUMN sessionId INTEGER NOT NULL DEFAULT 0")
                db.execSQL("""
                    INSERT INTO chat_sessions (title, noteId, noteTitle, backend, createdAt, updatedAt, messageCount)
                    SELECT 
                        COALESCE((SELECT title FROM notes WHERE id = c.noteId), 'Chat'),
                        c.noteId,
                        (SELECT title FROM notes WHERE id = c.noteId),
                        'ollama',
                        MIN(c.timestamp),
                        MAX(c.timestamp),
                        COUNT(c.id)
                    FROM conversations c
                    GROUP BY c.noteId
                """)
                db.execSQL("""
                    UPDATE conversations SET sessionId = (
                        SELECT id FROM chat_sessions WHERE chat_sessions.noteId = conversations.noteId
                    ) WHERE sessionId = 0
                """)
            }
        }

        private val MIGRATION_6_7 = object : Migration(6, 7) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE conversations ADD COLUMN modelName TEXT")
            }
        }

        private val MIGRATION_7_8 = object : Migration(7, 8) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE conversations ADD COLUMN attachmentsJson TEXT")
            }
        }

        private val MIGRATION_8_9 = object : Migration(8, 9) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("""
                    CREATE TABLE IF NOT EXISTS memories (
                        id INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                        sessionId INTEGER NOT NULL,
                        type TEXT NOT NULL,
                        content TEXT NOT NULL,
                        summary TEXT,
                        createdAt INTEGER NOT NULL DEFAULT 0
                    )
                """)
            }
        }

        private val MIGRATION_9_10 = object : Migration(9, 10) {
            override fun migrate(db: SupportSQLiteDatabase) {
                // Spec 036: métricas por turno. Cuatro ALTER aditivos — el histórico no se toca (RNF-155).
                db.execSQL("ALTER TABLE conversations ADD COLUMN promptEvalCount INTEGER")
                db.execSQL("ALTER TABLE conversations ADD COLUMN promptEvalDurationMs INTEGER")
                db.execSQL("ALTER TABLE conversations ADD COLUMN evalCount INTEGER")
                db.execSQL("ALTER TABLE conversations ADD COLUMN evalDurationMs INTEGER")
            }
        }

        private val MIGRATION_10_11 = object : Migration(10, 11) {
            override fun migrate(db: SupportSQLiteDatabase) {
                // Spec 041: tokens residentes en la KV-cache al entrar el turno. ALTER aditivo — el histórico no se toca.
                db.execSQL("ALTER TABLE conversations ADD COLUMN promptCachedTokens INTEGER")
            }
        }

        private val MIGRATION_11_12 = object : Migration(11, 12) {
            override fun migrate(db: SupportSQLiteDatabase) {
                // Spec 051: traza del agente en el turno del asistente. ALTER aditivo; el histórico
                // queda con null y la burbuja no pinta pasos donde no los hay.
                db.execSQL("ALTER TABLE conversations ADD COLUMN agentStepsJson TEXT")
            }
        }

        private val MIGRATION_12_13 = object : Migration(12, 13) {
            override fun migrate(db: SupportSQLiteDatabase) {
                // Spec 100: jerarquía L2 aditiva; las notas históricas quedan como raíces.
                db.execSQL("ALTER TABLE notes ADD COLUMN parentId INTEGER DEFAULT NULL")
                db.execSQL("ALTER TABLE notes ADD COLUMN sortOrder INTEGER NOT NULL DEFAULT 0")
                db.execSQL("CREATE INDEX IF NOT EXISTS index_notes_parentId ON notes(parentId)")
            }
        }

        fun getDatabase(context: Context): NoteDatabase {
            return INSTANCE ?: synchronized(this) {
                val instance = Room.databaseBuilder(
                    context.applicationContext,
                    NoteDatabase::class.java,
                    "secure_notes_database"
                )
                    .addMigrations(MIGRATION_4_5, MIGRATION_5_6, MIGRATION_6_7, MIGRATION_7_8, MIGRATION_8_9, MIGRATION_9_10, MIGRATION_10_11, MIGRATION_11_12, MIGRATION_12_13)
                    .fallbackToDestructiveMigration(true)
                    .build()
                INSTANCE = instance
                instance
            }
        }
    }
}