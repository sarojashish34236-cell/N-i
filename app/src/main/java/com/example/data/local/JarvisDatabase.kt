package com.example.data.local

import android.content.Context
import androidx.room.Dao
import androidx.room.Database
import androidx.room.Entity
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.PrimaryKey
import androidx.room.Query
import androidx.room.Room
import androidx.room.RoomDatabase
import com.example.data.model.BriefingCategory
import com.example.data.model.BriefingRecord
import com.example.data.model.ChatMessage
import com.example.data.model.MessageRole
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

@Entity(tableName = "messages")
data class MessageEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val role: String,
    val content: String,
    val timestamp: Long,
    val imageUri: String?,
    val isSampleResponse: Boolean,
    val protocolTag: String?
)

@Entity(tableName = "briefings")
data class BriefingEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val title: String,
    val category: String,
    val summary: String,
    val keyPointsJoined: String,
    val recommendation: String,
    val timestamp: Long,
    val isSampleResponse: Boolean
)

@Dao
interface MessageDao {
    @Query("SELECT * FROM messages ORDER BY timestamp ASC")
    fun observeAll(): Flow<List<MessageEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(entity: MessageEntity): Long

    @Query("DELETE FROM messages WHERE id = :id")
    suspend fun deleteById(id: Long)

    @Query("DELETE FROM messages")
    suspend fun clearAll()
}

@Dao
interface BriefingDao {
    @Query("SELECT * FROM briefings ORDER BY timestamp DESC")
    fun observeAll(): Flow<List<BriefingEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(entity: BriefingEntity): Long

    @Query("DELETE FROM briefings WHERE id = :id")
    suspend fun deleteById(id: Long)

    @Query("DELETE FROM briefings")
    suspend fun clearAll()
}

@Database(
    entities = [MessageEntity::class, BriefingEntity::class],
    version = 1,
    exportSchema = false
)
abstract class JarvisDatabase : RoomDatabase() {
    abstract fun messageDao(): MessageDao
    abstract fun briefingDao(): BriefingDao

    companion object {
        @Volatile
        private var INSTANCE: JarvisDatabase? = null

        fun getInstance(context: Context): JarvisDatabase {
            return INSTANCE ?: synchronized(this) {
                INSTANCE ?: Room.databaseBuilder(
                    context.applicationContext,
                    JarvisDatabase::class.java,
                    "jarvis_local.db"
                ).build().also { INSTANCE = it }
            }
        }
    }
}

class LocalAssistantRepository(
    private val messageDao: MessageDao,
    private val briefingDao: BriefingDao
) {
    val messages: Flow<List<ChatMessage>> = messageDao.observeAll().map { list ->
        list.map { it.toDomain() }
    }

    val briefings: Flow<List<BriefingRecord>> = briefingDao.observeAll().map { list ->
        list.map { it.toDomain() }
    }

    suspend fun saveMessage(message: ChatMessage): Long = messageDao.insert(message.toEntity())

    suspend fun deleteMessage(id: Long) = messageDao.deleteById(id)

    suspend fun clearMessages() = messageDao.clearAll()

    suspend fun saveBriefing(briefing: BriefingRecord): Long = briefingDao.insert(briefing.toEntity())

    suspend fun deleteBriefing(id: Long) = briefingDao.deleteById(id)

    suspend fun clearBriefings() = briefingDao.clearAll()
}

private const val POINT_SEPARATOR = "\u001F"

private fun MessageEntity.toDomain() = ChatMessage(
    id = id,
    role = runCatching { MessageRole.valueOf(role) }.getOrDefault(MessageRole.ASSISTANT),
    content = content,
    timestamp = timestamp,
    imageUri = imageUri,
    isSampleResponse = isSampleResponse,
    protocolTag = protocolTag
)

private fun ChatMessage.toEntity() = MessageEntity(
    id = id,
    role = role.name,
    content = content,
    timestamp = timestamp,
    imageUri = imageUri,
    isSampleResponse = isSampleResponse,
    protocolTag = protocolTag
)

private fun BriefingEntity.toDomain() = BriefingRecord(
    id = id,
    title = title,
    category = runCatching { BriefingCategory.valueOf(category) }
        .getOrDefault(BriefingCategory.MORNING),
    summary = summary,
    keyPoints = keyPointsJoined.split(POINT_SEPARATOR).filter { it.isNotBlank() },
    recommendation = recommendation,
    timestamp = timestamp,
    isSampleResponse = isSampleResponse
)

private fun BriefingRecord.toEntity() = BriefingEntity(
    id = id,
    title = title,
    category = category.name,
    summary = summary,
    keyPointsJoined = keyPoints.joinToString(POINT_SEPARATOR),
    recommendation = recommendation,
    timestamp = timestamp,
    isSampleResponse = isSampleResponse
)
