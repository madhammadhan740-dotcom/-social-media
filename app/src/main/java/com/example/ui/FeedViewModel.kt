package com.example.ui

import android.app.Application
import android.content.ContentUris
import android.net.Uri
import android.provider.MediaStore
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.CommentEntity
import com.example.data.CommunityRepository
import com.example.data.PostEntity
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch

sealed interface FeedUiState {
    object Loading : FeedUiState
    data class Success(val posts: List<PostEntity>) : FeedUiState
}

data class CurrentUser(
    val username: String = "LocalNeighbor",
    val neighborhood: String = "Maplewood",
    val avatar: String = "avatar_1"
)

data class GalleryMediaItem(
    val id: Long,
    val uriString: String,
    val mediaType: String, // "image", "video"
    val dateAdded: Long,
    val label: String = ""
)

class FeedViewModel(application: Application) : AndroidViewModel(application) {
    private val repository = CommunityRepository(application)

    // Local Media Storage & Gallery State
    private val _localMediaItems = MutableStateFlow<List<GalleryMediaItem>>(emptyList())
    val localMediaItems = _localMediaItems.asStateFlow()

    private val _isLoadingLocalMedia = MutableStateFlow(false)
    val isLoadingLocalMedia = _isLoadingLocalMedia.asStateFlow()

    private val _preselectedGalleryMedia = MutableStateFlow<GalleryMediaItem?>(null)
    val preselectedGalleryMedia = _preselectedGalleryMedia.asStateFlow()

    // User Session
    private val _currentUser = MutableStateFlow(CurrentUser())
    val currentUser = _currentUser.asStateFlow()

    // Filters
    private val _selectedNeighborhoodFilter = MutableStateFlow("All")
    val selectedNeighborhoodFilter = _selectedNeighborhoodFilter.asStateFlow()

    private val _selectedCategoryFilter = MutableStateFlow("All")
    val selectedCategoryFilter = _selectedCategoryFilter.asStateFlow()

    // Combined Reactive Flow for Posts Feed
    val feedUiState: StateFlow<FeedUiState> = combine(
        repository.allPosts,
        _selectedNeighborhoodFilter,
        _selectedCategoryFilter
    ) { posts, neighborhood, category ->
        var filtered = posts
        if (neighborhood != "All") {
            filtered = filtered.filter { it.neighborhood.lowercase() == neighborhood.lowercase() }
        }
        if (category != "All") {
            filtered = filtered.filter { it.category.lowercase() == category.lowercase() }
        }
        FeedUiState.Success(filtered)
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = FeedUiState.Loading
    )

    // Comments State for selected post Detail
    private val _selectedPostId = MutableStateFlow<Int?>(null)
    val selectedPostId = _selectedPostId.asStateFlow()

    val selectedPost: StateFlow<PostEntity?> = _selectedPostId.flatMapLatest { id ->
        if (id == null) flowOf(null)
        else repository.allPosts.map { pList -> pList.find { it.id == id } }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), null)

    val currentComments: StateFlow<List<CommentEntity>> = _selectedPostId.flatMapLatest { id ->
        if (id == null) flowOf(emptyList())
        else repository.getCommentsByPost(id)
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    init {
        // Prepopulate if empty
        viewModelScope.launch {
            repository.prepopulateIfEmpty()
        }
    }

    // Set Filters
    fun setNeighborhoodFilter(neighborhood: String) {
        _selectedNeighborhoodFilter.value = neighborhood
    }

    fun setCategoryFilter(category: String) {
        _selectedCategoryFilter.value = category
    }

    // Selected Post for detail view
    fun selectPost(postId: Int?) {
        _selectedPostId.value = postId
    }

    // Interactive Actions
    fun toggleLike(postId: Int) {
        viewModelScope.launch {
            repository.toggleLike(postId)
        }
    }

    fun toggleVerify(postId: Int) {
        viewModelScope.launch {
            repository.toggleVerify(postId)
        }
    }

    fun addComment(postId: Int, text: String) {
        if (text.isBlank()) return
        val user = _currentUser.value
        viewModelScope.launch {
            repository.addComment(
                postId = postId,
                username = user.username,
                userAvatar = user.avatar,
                textContent = text.trim()
            )
        }
    }

    fun createPost(
        textContent: String,
        mediaType: String,
        mediaUrl: String,
        category: String,
        lat: Float = 0f,
        lng: Float = 0f
    ) {
        val user = _currentUser.value
        viewModelScope.launch {
            repository.createPost(
                username = user.username,
                userAvatar = user.avatar,
                neighborhood = user.neighborhood,
                textContent = textContent,
                mediaType = mediaType,
                mediaUrl = mediaUrl,
                category = category,
                lat = lat,
                lng = lng
            )
        }
    }

    fun updateProfile(username: String, neighborhood: String, avatar: String) {
        if (username.isNotBlank()) {
            _currentUser.value = CurrentUser(username.trim(), neighborhood, avatar)
        }
    }

    fun deletePost(postId: Int) {
        viewModelScope.launch {
            repository.deletePost(postId)
            if (_selectedPostId.value == postId) {
                _selectedPostId.value = null
            }
        }
    }

    fun setPreselectedGalleryMedia(item: GalleryMediaItem?) {
        _preselectedGalleryMedia.value = item
    }

    fun clearPreselectedGalleryMedia() {
        _preselectedGalleryMedia.value = null
    }

    fun addMediaToGallery(uri: Uri, mediaType: String) {
        val newItem = GalleryMediaItem(
            id = System.currentTimeMillis(),
            uriString = uri.toString(),
            mediaType = mediaType,
            dateAdded = System.currentTimeMillis() / 1000,
            label = "Uploaded " + mediaType.replaceFirstChar { it.uppercase() }
        )
        _localMediaItems.value = listOf(newItem) + _localMediaItems.value
    }

    fun populateSimulatedGallery() {
        _isLoadingLocalMedia.value = true
        viewModelScope.launch {
            kotlinx.coroutines.delay(400)
            val list = listOf(
                GalleryMediaItem(1001, "scene_sunset", "image", System.currentTimeMillis() / 1000 - 6400, "Sunset Vibe"),
                GalleryMediaItem(1002, "scene_bakery", "image", System.currentTimeMillis() / 1000 - 8600, "Neighborhood Bakery"),
                GalleryMediaItem(1003, "scene_dog", "image", System.currentTimeMillis() / 1000 - 15000, "Charlie Found"),
                GalleryMediaItem(1004, "video_music", "video", System.currentTimeMillis() / 1000 - 24000, "Street Music Session"),
                GalleryMediaItem(1005, "scene_flood", "image", System.currentTimeMillis() / 1000 - 32000, "Water Main Leak"),
                GalleryMediaItem(1006, "https://images.unsplash.com/photo-1517486808906-6ca8b3f04846?auto=format&fit=crop&w=400&q=80", "image", System.currentTimeMillis() / 1000 - 45000, "Local Meetup"),
                GalleryMediaItem(1007, "https://images.unsplash.com/photo-1543002588-bfa74002ed7e?auto=format&fit=crop&w=400&q=80", "image", System.currentTimeMillis() / 1000 - 52000, "Community Bookshelf")
            )
            _localMediaItems.value = list
            _isLoadingLocalMedia.value = false
        }
    }

    fun loadLocalMedia() {
        _isLoadingLocalMedia.value = true
        viewModelScope.launch {
            val list = mutableListOf<GalleryMediaItem>()
            val context = getApplication<Application>().applicationContext
            
            // 1. Query Images partition
            val imageProjection = arrayOf(
                MediaStore.Images.Media._ID,
                MediaStore.Images.Media.DATE_ADDED,
                MediaStore.Images.Media.SIZE
            )
            val imageUri = MediaStore.Images.Media.EXTERNAL_CONTENT_URI
            try {
                context.contentResolver.query(
                    imageUri,
                    imageProjection,
                    null,
                    null,
                    "${MediaStore.Images.Media.DATE_ADDED} DESC"
                )?.use { cursor ->
                    val idCol = cursor.getColumnIndexOrThrow(MediaStore.Images.Media._ID)
                    val dateCol = cursor.getColumnIndexOrThrow(MediaStore.Images.Media.DATE_ADDED)
                    var count = 0
                    while (cursor.moveToNext() && count < 60) {
                        val id = cursor.getLong(idCol)
                        val date = cursor.getLong(dateCol)
                        val contentUri = ContentUris.withAppendedId(imageUri, id)
                        list.add(
                            GalleryMediaItem(
                                id = id,
                                uriString = contentUri.toString(),
                                mediaType = "image",
                                dateAdded = date,
                                label = "Gallery Photo $id"
                            )
                        )
                        count++
                    }
                }
            } catch (e: Exception) {
                // Handled gracefully if permission denied in active run
            }

            // 2. Query Videos partition
            val videoProjection = arrayOf(
                MediaStore.Video.Media._ID,
                MediaStore.Video.Media.DATE_ADDED,
                MediaStore.Video.Media.SIZE
            )
            val videoUri = MediaStore.Video.Media.EXTERNAL_CONTENT_URI
            try {
                context.contentResolver.query(
                    videoUri,
                    videoProjection,
                    null,
                    null,
                    "${MediaStore.Video.Media.DATE_ADDED} DESC"
                )?.use { cursor ->
                    val idCol = cursor.getColumnIndexOrThrow(MediaStore.Video.Media._ID)
                    val dateCol = cursor.getColumnIndexOrThrow(MediaStore.Video.Media.DATE_ADDED)
                    var count = 0
                    while (cursor.moveToNext() && count < 30) {
                        val id = cursor.getLong(idCol)
                        val date = cursor.getLong(dateCol)
                        val contentUri = ContentUris.withAppendedId(videoUri, id)
                        list.add(
                            GalleryMediaItem(
                                id = id,
                                uriString = contentUri.toString(),
                                mediaType = "video",
                                dateAdded = date,
                                label = "Gallery Video $id"
                            )
                        )
                        count++
                    }
                }
            } catch (e: Exception) {
                // Handled gracefully
            }

            list.sortByDescending { it.dateAdded }
            
            // If physical device storage has no photos/videos, hydrate active simulation list
            if (list.isEmpty()) {
                val simulated = listOf(
                    GalleryMediaItem(1001, "scene_sunset", "image", System.currentTimeMillis() / 1000 - 6400, "Sunset Vibe"),
                    GalleryMediaItem(1002, "scene_bakery", "image", System.currentTimeMillis() / 1000 - 8600, "Neighborhood Bakery"),
                    GalleryMediaItem(1003, "scene_dog", "image", System.currentTimeMillis() / 1000 - 15000, "Charlie Found"),
                    GalleryMediaItem(1004, "video_music", "video", System.currentTimeMillis() / 1000 - 24000, "Street Music Session"),
                    GalleryMediaItem(1005, "scene_flood", "image", System.currentTimeMillis() / 1000 - 32000, "Water Main Leak"),
                    GalleryMediaItem(1006, "https://images.unsplash.com/photo-1517486808906-6ca8b3f04846?auto=format&fit=crop&w=400&q=80", "image", System.currentTimeMillis() / 1000 - 45000, "Local Meetup"),
                    GalleryMediaItem(1007, "https://images.unsplash.com/photo-1543002588-bfa74002ed7e?auto=format&fit=crop&w=400&q=80", "image", System.currentTimeMillis() / 1000 - 52000, "Community Bookshelf")
                )
                _localMediaItems.value = simulated
            } else {
                _localMediaItems.value = list
            }
            _isLoadingLocalMedia.value = false
        }
    }
}
