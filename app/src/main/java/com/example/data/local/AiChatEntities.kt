package com.example.data.local

import androidx.room.Dao
import androidx.room.Entity
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.PrimaryKey
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

@Entity(tableName = "ai_chat_messages")
data class AiChatMessageEntity(
  @PrimaryKey val id: String,
  val role: String, // "user" | "assistant"
  val content: String,
  val isError: Boolean = false,
  val retryQuestion: String? = null,
  val createdAtMillis: Long = System.currentTimeMillis()
)

@Dao
interface AiChatDao {
  @Query("SELECT * FROM ai_chat_messages ORDER BY createdAtMillis ASC, rowid ASC")
  fun observeMessages(): Flow<List<AiChatMessageEntity>>

  @Query("SELECT * FROM ai_chat_messages ORDER BY createdAtMillis ASC, rowid ASC")
  suspend fun getAllMessages(): List<AiChatMessageEntity>

  @Insert(onConflict = OnConflictStrategy.REPLACE)
  suspend fun upsertMessage(item: AiChatMessageEntity)

  @Query("DELETE FROM ai_chat_messages WHERE id = :id")
  suspend fun deleteMessageById(id: String)

  @Query("DELETE FROM ai_chat_messages")
  suspend fun clearMessages()
}
