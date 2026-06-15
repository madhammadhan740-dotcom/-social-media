package com.example.data

import androidx.room.*
import kotlinx.coroutines.flow.Flow

@Entity(tableName = "posts")
data class PostEntity(
    @PrimaryKey(autoGenerate = true) val id: Int = 0,
    val username: String,
    val userAvatar: String,
    val neighborhood: String,
    val textContent: String,
    val mediaType: String, // "image", "video", "none"
    val mediaUrl: String,  // Preset identifier or web URL
    val timestamp: Long,
    val likesCount: Int = 0,
    val category: String,  // "Alert", "Event", "Recommendation", "Vibe", "Local Deals"
    val isVerified: Boolean = false,
    val verifiedCount: Int = 0,
    val lat: Float = 0f,
    val lng: Float = 0f,
    val isLiked: Boolean = false
)

@Entity(tableName = "comments")
data class CommentEntity(
    @PrimaryKey(autoGenerate = true) val id: Int = 0,
    val postId: Int,
    val username: String,
    val userAvatar: String,
    val textContent: String,
    val timestamp: Long
)

@Dao
interface CommunityDao {
    @Query("SELECT * FROM posts ORDER BY timestamp DESC")
    fun getAllPostsFlow(): Flow<List<PostEntity>>

    @Query("SELECT * FROM posts WHERE neighborhood = :neighborhood ORDER BY timestamp DESC")
    fun getPostsByNeighborhoodFlow(neighborhood: String): Flow<List<PostEntity>>

    @Query("SELECT * FROM posts WHERE id = :postId")
    suspend fun getPostById(postId: Int): PostEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertPost(post: PostEntity): Long

    @Query("UPDATE posts SET likesCount = :likesCount, isLiked = :isLiked WHERE id = :postId")
    suspend fun updateLikes(postId: Int, likesCount: Int, isLiked: Boolean)

    @Query("UPDATE posts SET verifiedCount = :verifiedCount, isVerified = :isVerified WHERE id = :postId")
    suspend fun updateVerification(postId: Int, verifiedCount: Int, isVerified: Boolean)

    @Query("SELECT * FROM comments WHERE postId = :postId ORDER BY timestamp ASC")
    fun getCommentsByPostFlow(postId: Int): Flow<List<CommentEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertComment(comment: CommentEntity)

    @Query("DELETE FROM posts WHERE id = :postId")
    suspend fun deletePost(postId: Int)

    @Query("DELETE FROM comments WHERE postId = :postId")
    suspend fun deleteCommentsForPost(postId: Int)
}

@Database(entities = [PostEntity::class, CommentEntity::class], version = 1, exportSchema = false)
abstract class CommunityDatabase : RoomDatabase() {
    abstract fun communityDao(): CommunityDao
}
