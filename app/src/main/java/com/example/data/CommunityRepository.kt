package com.example.data

import android.content.Context
import androidx.room.Room
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

class CommunityRepository(context: Context) {
    private val database: CommunityDatabase = Room.databaseBuilder(
        context.applicationContext,
        CommunityDatabase::class.java,
        "community_database"
    ).build()

    private val dao = database.communityDao()

    val allPosts: Flow<List<PostEntity>> = dao.getAllPostsFlow()

    fun getPostsByNeighborhood(neighborhood: String): Flow<List<PostEntity>> {
        return dao.getPostsByNeighborhoodFlow(neighborhood)
    }

    fun getCommentsByPost(postId: Int): Flow<List<CommentEntity>> {
        return dao.getCommentsByPostFlow(postId)
    }

    suspend fun createPost(
        username: String,
        userAvatar: String,
        neighborhood: String,
        textContent: String,
        mediaType: String,
        mediaUrl: String,
        category: String,
        lat: Float,
        lng: Float
    ): Long = withContext(Dispatchers.IO) {
        val post = PostEntity(
            username = username,
            userAvatar = userAvatar,
            neighborhood = neighborhood,
            textContent = textContent,
            mediaType = mediaType,
            mediaUrl = mediaUrl,
            category = category,
            timestamp = System.currentTimeMillis(),
            lat = lat,
            lng = lng
        )
        dao.insertPost(post)
    }

    suspend fun toggleLike(postId: Int) = withContext(Dispatchers.IO) {
        val post = dao.getPostById(postId) ?: return@withContext
        val newLiked = !post.isLiked
        val newLikesCount = if (newLiked) post.likesCount + 1 else maxOf(0, post.likesCount - 1)
        dao.updateLikes(postId, newLikesCount, newLiked)
    }

    suspend fun toggleVerify(postId: Int) = withContext(Dispatchers.IO) {
        val post = dao.getPostById(postId) ?: return@withContext
        val newVerified = !post.isVerified
        val newVerifiedCount = if (newVerified) post.verifiedCount + 1 else maxOf(0, post.verifiedCount - 1)
        dao.updateVerification(postId, newVerifiedCount, newVerified)
    }

    suspend fun addComment(postId: Int, username: String, userAvatar: String, textContent: String) = withContext(Dispatchers.IO) {
        val comment = CommentEntity(
            postId = postId,
            username = username,
            userAvatar = userAvatar,
            textContent = textContent,
            timestamp = System.currentTimeMillis()
        )
        dao.insertComment(comment)
    }

    suspend fun deletePost(postId: Int) = withContext(Dispatchers.IO) {
        dao.deletePost(postId)
        dao.deleteCommentsForPost(postId)
    }

    // Populate initial community data to make the app interactive on first-turn
    suspend fun prepopulateIfEmpty() = withContext(Dispatchers.IO) {
        val currentPosts = dao.getAllPostsFlow().first()
        if (currentPosts.isEmpty()) {
            val now = System.currentTimeMillis()
            
            // Insert initial default posts
            val post1Id = dao.insertPost(PostEntity(
                username = "Alex_Riverside",
                userAvatar = "avatar_1",
                neighborhood = "Maplewood",
                textContent = "Captured this stunning golden sunset over Miller's Lake! Everyone is playing frisbee and enjoying the warm neighborhood breeze. Truly feels like summer is here! 🌅",
                mediaType = "image",
                mediaUrl = "scene_sunset",
                timestamp = now - 3600000 * 2, // 2 hours ago
                likesCount = 24,
                category = "Vibe",
                isVerified = true,
                verifiedCount = 3,
                lat = 45.521f,
                lng = -122.671f,
                isLiked = false
            ))

            val post2Id = dao.insertPost(PostEntity(
                username = "Chef_Maria",
                userAvatar = "avatar_2",
                neighborhood = "Downtown",
                textContent = "The new bakery 'Rising Crust' on 4th Street is officially open! Tried their fresh almond croissants and they are incredibly buttery. 🥐 Highly recommend supporting this local business!",
                mediaType = "image",
                mediaUrl = "scene_bakery",
                timestamp = now - 3600000 * 5, // 5 hours ago
                likesCount = 42,
                category = "Recommendation",
                isVerified = true,
                verifiedCount = 5,
                lat = 45.524f,
                lng = -122.682f,
                isLiked = false
            ))

            val post3Id = dao.insertPost(PostEntity(
                username = "DogLover33",
                userAvatar = "avatar_3",
                neighborhood = "Heights",
                textContent = "FOUND: Extremely friendly golden retriever pup wandering near Elm Street. No collar, but super well-behaved. Sitting in my yard now with water. Please upvote or share so we can find the owner ASAP!",
                mediaType = "image",
                mediaUrl = "scene_dog",
                timestamp = now - 3600000 * 8, // 8 hours ago
                likesCount = 15,
                category = "Lost & Found",
                isVerified = true,
                verifiedCount = 8,
                lat = 45.518f,
                lng = -122.665f,
                isLiked = false
            ))

            val post4Id = dao.insertPost(PostEntity(
                username = "Sound_Vibes",
                userAvatar = "avatar_4",
                neighborhood = "Downtown",
                textContent = "Wow! This cello duo playing at the Central Square is masterclass level! 🎻 Decided to record a short snippet to share. Make sure to swing by and tip them if you pass through!",
                mediaType = "video",
                mediaUrl = "video_music",
                timestamp = now - 3600000 * 12, // 12 hours ago
                likesCount = 31,
                category = "Event",
                isVerified = false,
                verifiedCount = 1,
                lat = 45.526f,
                lng = -122.678f,
                isLiked = false
            ))

            val post5Id = dao.insertPost(PostEntity(
                username = "Neighbor_Tim",
                userAvatar = "avatar_5",
                neighborhood = "Riverfront",
                textContent = "ALERT: Water main burst on 12th Avenue near the warehouse terminal! The street is heavily flooded and cars are turning around. Avoid the intersection for a couple of hours.",
                mediaType = "image",
                mediaUrl = "scene_flood",
                timestamp = now - 3600000 * 14, // 14 hours ago
                likesCount = 56,
                category = "Alert",
                isVerified = true,
                verifiedCount = 19,
                lat = 45.535f,
                lng = -122.659f,
                isLiked = false
            ))

            // Seed Some Comments
            dao.insertComment(CommentEntity(
                postId = post1Id.toInt(),
                username = "Sarah_K",
                userAvatar = "avatar_3",
                textContent = "It was beautiful. Happy to see the lake clean today!",
                timestamp = (now - 3600000 * 1.5).toLong()
            ))
            dao.insertComment(CommentEntity(
                postId = post1Id.toInt(),
                username = "Clint_O",
                userAvatar = "avatar_5",
                textContent = "Nice photo layout, the light was perfect.",
                timestamp = (now - 3600000 * 1.2).toLong()
            ))

            dao.insertComment(CommentEntity(
                postId = post2Id.toInt(),
                username = "Foodie_Finn",
                userAvatar = "avatar_4",
                textContent = "Going there right now! Thanks for the tip Maria!",
                timestamp = now - 3600000 * 4
            ))

            dao.insertComment(CommentEntity(
                postId = post3Id.toInt(),
                username = "Officer_Pete",
                userAvatar = "avatar_1",
                textContent = "There is a post on Nextdoor about a missing retriever from Glen Ave. I'll message the owner!",
                timestamp = now - 3600000 * 7
            ))

            dao.insertComment(CommentEntity(
                postId = post5Id.toInt(),
                username = "Commuter_Jill",
                userAvatar = "avatar_2",
                textContent = "Omg thank goodness! Saved me from being stuck in traffic there.",
                timestamp = now - 3600000 * 13
            ))
        }
    }
}
