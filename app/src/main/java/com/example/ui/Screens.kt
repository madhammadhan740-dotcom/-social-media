package com.example.ui

import androidx.compose.animation.*
import androidx.compose.animation.core.*
import androidx.compose.foundation.*
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.*
import androidx.compose.material.icons.outlined.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.result.PickVisualMediaRequest
import android.Manifest
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.content.ContextCompat
import coil.compose.AsyncImage
import coil.request.ImageRequest
import com.example.data.CommentEntity
import com.example.data.PostEntity
import com.example.ui.theme.*
import kotlinx.coroutines.delay
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlin.math.sin

// Navigation Hub
@Composable
fun AppNavigation(
    viewModel: FeedViewModel,
    modifier: Modifier = Modifier
) {
    var screenStateStack by remember { mutableStateOf(listOf("feed")) }
    val currentScreen = screenStateStack.last()

    fun navigateTo(screen: String) {
        screenStateStack = screenStateStack + screen
    }

    fun navigateBack() {
        if (screenStateStack.size > 1) {
            screenStateStack = screenStateStack.dropLast(1)
        }
    }

    val selectedPostId by viewModel.selectedPostId.collectAsStateWithLifecycle()
    val selectedPost by viewModel.selectedPost.collectAsStateWithLifecycle()
    val comments by viewModel.currentComments.collectAsStateWithLifecycle()
    val currentUser by viewModel.currentUser.collectAsStateWithLifecycle()

    Scaffold(
        modifier = modifier.fillMaxSize(),
        bottomBar = {
            if (currentScreen != "details") {
                BottomNavBar(
                    currentScreen = currentScreen,
                    onNavigate = { dest ->
                        if (dest == "feed") {
                            screenStateStack = listOf("feed")
                        } else {
                            screenStateStack = listOf("feed", dest)
                        }
                    }
                )
            }
        }
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
        ) {
            when (currentScreen) {
                "feed" -> {
                    FeedScreen(
                        viewModel = viewModel,
                        currentUser = currentUser,
                        onPostClick = { postId ->
                            viewModel.selectPost(postId)
                            navigateTo("details")
                        },
                        onNavigateToCreate = {
                            navigateTo("create")
                        }
                    )
                }
                "create" -> {
                    CreatePostScreen(
                        viewModel = viewModel,
                        currentUser = currentUser,
                        onBack = { navigateBack() }
                    )
                }
                "gallery" -> {
                    LocalGalleryScreen(
                        viewModel = viewModel,
                        onBackToFeed = {
                            screenStateStack = listOf("feed")
                        },
                        onPostMedia = { mediaItem ->
                            viewModel.setPreselectedGalleryMedia(mediaItem)
                            navigateTo("create")
                        }
                    )
                }
                "map" -> {
                    LocalMapScreen(
                        viewModel = viewModel,
                        onPostSelected = { postId ->
                            viewModel.selectPost(postId)
                            navigateTo("details")
                        }
                    )
                }
                "profile" -> {
                    ProfileScreen(
                        viewModel = viewModel,
                        currentUser = currentUser
                    )
                }
                "details" -> {
                    selectedPost?.let { post ->
                        PostDetailScreen(
                            post = post,
                            comments = comments,
                            currentUser = currentUser,
                            onLike = { viewModel.toggleLike(post.id) },
                            onVerify = { viewModel.toggleVerify(post.id) },
                            onAddComment = { text -> viewModel.addComment(post.id, text) },
                            onPostDelete = {
                                viewModel.deletePost(post.id)
                                navigateBack()
                            },
                            onBack = {
                                viewModel.selectPost(null)
                                navigateBack()
                            }
                        )
                    } ?: run {
                        // Safe fallback if selectedPost is deleted
                        LaunchedEffect(Unit) { navigateBack() }
                    }
                }
            }
        }
    }
}

@Composable
fun BottomNavBar(
    currentScreen: String,
    onNavigate: (String) -> Unit
) {
    NavigationBar(
        tonalElevation = 8.dp,
        containerColor = MaterialTheme.colorScheme.surface,
        modifier = Modifier.windowInsetsPadding(WindowInsets.navigationBars)
    ) {
        NavigationBarItem(
            selected = currentScreen == "feed",
            onClick = { onNavigate("feed") },
            icon = { Icon(Icons.Default.Home, contentDescription = "Feed") },
            label = { Text("Feed") },
            colors = NavigationBarItemDefaults.colors(
                selectedIconColor = MaterialTheme.colorScheme.primary,
                indicatorColor = MaterialTheme.colorScheme.primaryContainer
            ),
            modifier = Modifier.testTag("nav_feed")
        )
        NavigationBarItem(
            selected = currentScreen == "gallery",
            onClick = { onNavigate("gallery") },
            icon = { Icon(Icons.Default.PhotoLibrary, contentDescription = "Gallery") },
            label = { Text("Gallery") },
            colors = NavigationBarItemDefaults.colors(
                selectedIconColor = MaterialTheme.colorScheme.primary,
                indicatorColor = MaterialTheme.colorScheme.primaryContainer
            ),
            modifier = Modifier.testTag("nav_gallery")
        )
        NavigationBarItem(
            selected = currentScreen == "map",
            onClick = { onNavigate("map") },
            icon = { Icon(Icons.Default.Place, contentDescription = "Map") },
            label = { Text("Local Map") },
            colors = NavigationBarItemDefaults.colors(
                selectedIconColor = MaterialTheme.colorScheme.primary,
                indicatorColor = MaterialTheme.colorScheme.primaryContainer
            ),
            modifier = Modifier.testTag("nav_map")
        )
        NavigationBarItem(
            selected = currentScreen == "profile",
            onClick = { onNavigate("profile") },
            icon = { Icon(Icons.Default.Person, contentDescription = "Profile") },
            label = { Text("Profile") },
            colors = NavigationBarItemDefaults.colors(
                selectedIconColor = MaterialTheme.colorScheme.primary,
                indicatorColor = MaterialTheme.colorScheme.primaryContainer
            ),
            modifier = Modifier.testTag("nav_profile")
        )
    }
}

// ---------------- FEED SCREEN ----------------
@Composable
fun FeedScreen(
    viewModel: FeedViewModel,
    currentUser: CurrentUser,
    onPostClick: (Int) -> Unit,
    onNavigateToCreate: () -> Unit
) {
    val uiState by viewModel.feedUiState.collectAsStateWithLifecycle()
    val activeNeighborhoodFilter by viewModel.selectedNeighborhoodFilter.collectAsStateWithLifecycle()
    val activeCategoryFilter by viewModel.selectedCategoryFilter.collectAsStateWithLifecycle()

    val neighborhoods = listOf("All", "Maplewood", "Downtown", "Heights", "Riverfront", "Oceanview")
    val categories = listOf("All", "Alert", "Recommendation", "Vibe", "Event", "Lost & Found")

    Box(modifier = Modifier.fillMaxSize()) {
        Column(modifier = Modifier.fillMaxSize()) {
            // Elegant Header
            HeaderBlock(currentUser = currentUser)

            // Neighborhood Row
            Text(
                text = "NEIGHBORHOOD CHANNELS",
                fontWeight = FontWeight.Bold,
                fontSize = 11.sp,
                letterSpacing = 1.sp,
                color = MaterialTheme.colorScheme.secondary,
                modifier = Modifier.padding(start = 16.dp, top = 12.dp, bottom = 6.dp)
            )
            LazyRow(
                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 4.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                items(neighborhoods) { n ->
                    val isSelected = activeNeighborhoodFilter.lowercase() == n.lowercase()
                    FilterChip(
                        selected = isSelected,
                        onClick = { viewModel.setNeighborhoodFilter(n) },
                        label = { Text(n, fontWeight = FontWeight.Medium) },
                        modifier = Modifier.testTag("neighborhood_chip_$n")
                    )
                }
            }

            // Category Row
            Text(
                text = "COMMUNITY TOPICS",
                fontWeight = FontWeight.Bold,
                fontSize = 11.sp,
                letterSpacing = 1.sp,
                color = MaterialTheme.colorScheme.secondary,
                modifier = Modifier.padding(start = 16.dp, top = 8.dp, bottom = 6.dp)
            )
            LazyRow(
                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 4.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                items(categories) { cat ->
                    val isSelected = activeCategoryFilter.lowercase() == cat.lowercase()
                    FilterChip(
                        selected = isSelected,
                        onClick = { viewModel.setCategoryFilter(cat) },
                        label = { Text(cat, fontWeight = FontWeight.Medium) },
                        trailingIcon = {
                            if (isSelected) {
                                Icon(Icons.Default.Check, contentDescription = null, modifier = Modifier.size(14.dp))
                            }
                        },
                        modifier = Modifier.testTag("category_chip_$cat")
                    )
                }
            }

            Spacer(modifier = Modifier.height(8.dp))

            // Main Posts Feed
            when (val state = uiState) {
                is FeedUiState.Loading -> {
                    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                        CircularProgressIndicator(color = MaterialTheme.colorScheme.primary)
                    }
                }
                is FeedUiState.Success -> {
                    if (state.posts.isEmpty()) {
                        EmptyStateBlock()
                    } else {
                        LazyColumn(
                            contentPadding = PaddingValues(bottom = 80.dp),
                            modifier = Modifier
                                .fillMaxSize()
                                .testTag("posts_feed_list")
                        ) {
                            itemsIndexed(state.posts, key = { _, post -> post.id }) { index, post ->
                                PostCardItem(
                                    post = post,
                                    isFeatured = index == 0,
                                    onPostClick = { onPostClick(post.id) },
                                    onLike = { viewModel.toggleLike(post.id) },
                                    onVerify = { viewModel.toggleVerify(post.id) }
                                )
                            }
                        }
                    }
                }
            }
        }

        // Floating Action Button to post local updates
        LargeFloatingActionButton(
            onClick = onNavigateToCreate,
            containerColor = MaterialTheme.colorScheme.tertiary,
            contentColor = MaterialTheme.colorScheme.onTertiary,
            shape = RoundedCornerShape(16.dp),
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .padding(20.dp)
                .shadow(12.dp, RoundedCornerShape(16.dp))
                .testTag("fab_create_post")
        ) {
            Row(
                modifier = Modifier.padding(horizontal = 16.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(Icons.Default.Add, contentDescription = "Share post")
                Spacer(modifier = Modifier.width(6.dp))
                Text("Post", fontWeight = FontWeight.SemiBold, fontSize = 16.sp)
            }
        }
    }
}

@Composable
fun HeaderBlock(currentUser: CurrentUser) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 24.dp, vertical = 20.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column {
            Text(
                text = "DISCOVER IN ${currentUser.neighborhood.uppercase()}",
                fontWeight = FontWeight.Bold,
                fontSize = 11.sp,
                letterSpacing = 2.sp,
                color = MaterialTheme.colorScheme.primary
            )
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    text = "Town",
                    fontFamily = FontFamily.Serif,
                    fontWeight = FontWeight.Black,
                    fontStyle = androidx.compose.ui.text.font.FontStyle.Italic,
                    fontSize = 32.sp,
                    color = MaterialTheme.colorScheme.onBackground
                )
                Text(
                    text = "Vibe",
                    fontFamily = FontFamily.Serif,
                    fontWeight = FontWeight.Black,
                    fontStyle = androidx.compose.ui.text.font.FontStyle.Italic,
                    fontSize = 32.sp,
                    color = MaterialTheme.colorScheme.primary
                )
            }
        }
        
        Row(
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(40.dp)
                    .clip(CircleShape)
                    .background(MaterialTheme.colorScheme.primaryContainer)
                    .clickable { /* Search bar trigger */ },
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Default.Search,
                    contentDescription = "Search",
                    tint = MaterialTheme.colorScheme.onPrimaryContainer,
                    modifier = Modifier.size(20.dp)
                )
            }
            Box(
                modifier = Modifier
                    .size(40.dp)
                    .clip(CircleShape)
                    .background(MaterialTheme.colorScheme.primary)
                    .border(2.dp, MaterialTheme.colorScheme.primary, CircleShape),
                contentAlignment = Alignment.Center
            ) {
                AvatarIcon(avatar = currentUser.avatar, tintColor = Color.White)
            }
        }
    }
}

@Composable
fun EmptyStateBlock() {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(32.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Icon(
            imageVector = Icons.Default.Info,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.secondary.copy(alpha = 0.5f),
            modifier = Modifier.size(72.dp)
        )
        Spacer(modifier = Modifier.height(16.dp))
        Text(
            text = "No postings found",
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.SemiBold,
            color = MaterialTheme.colorScheme.primary
        )
        Spacer(modifier = Modifier.height(4.dp))
        Text(
            text = "Try switching your neighborhood filter channel or share the first post yourself!",
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.secondary,
            textAlign = androidx.compose.ui.text.style.TextAlign.Center
        )
    }
}

// ---------------- CARDS & AVATARS ----------------
@Composable
fun AvatarIcon(avatar: String, tintColor: Color) {
    val icon = when (avatar) {
        "avatar_1" -> Icons.Default.Face
        "avatar_2" -> Icons.Default.Restaurant
        "avatar_3" -> Icons.Default.Pets
        "avatar_4" -> Icons.Default.MusicNote
        "avatar_5" -> Icons.Default.Home
        else -> Icons.Default.Person
    }
    Icon(icon, contentDescription = "Profile Avatar", tint = tintColor, modifier = Modifier.size(24.dp))
}

@Composable
fun PostCardItem(
    post: PostEntity,
    isFeatured: Boolean = false,
    onPostClick: () -> Unit,
    onLike: () -> Unit,
    onVerify: () -> Unit
) {
    val cardBg = if (isFeatured) {
        Brush.verticalGradient(
            colors = listOf(Color(0xFF21005D), Color(0xFF14003B))
        )
    } else {
        null
    }

    Card(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 10.dp)
            .shadow(if (isFeatured) 12.dp else 2.dp, RoundedCornerShape(28.dp))
            .clickable { onPostClick() }
            .testTag("post_card_${post.id}"),
        colors = CardDefaults.cardColors(
            containerColor = if (isFeatured) Color.Transparent else MaterialTheme.colorScheme.surface
        ),
        shape = RoundedCornerShape(28.dp),
        border = if (isFeatured) null else BorderStroke(1.dp, MaterialTheme.colorScheme.surfaceVariant)
    ) {
        val contentModifier = if (isFeatured) {
            Modifier.background(cardBg!!)
        } else {
            Modifier
        }

        Column(modifier = contentModifier.padding(20.dp)) {
            // Author Row
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.fillMaxWidth()
            ) {
                Box(
                    modifier = Modifier
                        .size(38.dp)
                        .clip(CircleShape)
                        .background(if (isFeatured) Color(0xFFD0BCFF) else MaterialTheme.colorScheme.secondaryContainer),
                    contentAlignment = Alignment.Center
                ) {
                    val avatarTint = if (isFeatured) Color(0xFF21005D) else MaterialTheme.colorScheme.onSecondaryContainer
                    AvatarIcon(avatar = post.userAvatar, tintColor = avatarTint)
                }

                Spacer(modifier = Modifier.width(10.dp))

                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = post.username,
                        fontWeight = FontWeight.Bold,
                        style = MaterialTheme.typography.bodyMedium,
                        color = if (isFeatured) Color.White else MaterialTheme.colorScheme.onSurface
                    )
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Text(
                            text = post.neighborhood,
                            fontWeight = FontWeight.SemiBold,
                            fontSize = 11.sp,
                            color = if (isFeatured) Color(0xFFD0BCFF) else MaterialTheme.colorScheme.primary
                        )
                        Text(
                            text = "•",
                            fontSize = 11.sp,
                            color = if (isFeatured) Color.White.copy(alpha = 0.5f) else MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.5f)
                        )
                        Text(
                            text = formatTimestamp(post.timestamp),
                            fontSize = 11.sp,
                            color = if (isFeatured) Color.White.copy(alpha = 0.7f) else MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.7f)
                        )
                    }
                }

                CategoryChip(category = post.category, isFeatured = isFeatured)
            }

            Spacer(modifier = Modifier.height(14.dp))

            // Text content
            Text(
                text = post.textContent,
                style = if (isFeatured) MaterialTheme.typography.titleLarge.copy(
                    fontFamily = FontFamily.Serif,
                    fontWeight = FontWeight.Bold,
                    fontStyle = androidx.compose.ui.text.font.FontStyle.Italic,
                    lineHeight = 28.sp
                ) else MaterialTheme.typography.bodyLarge,
                color = if (isFeatured) Color.White else MaterialTheme.colorScheme.onSurface,
                maxLines = if (isFeatured) 5 else 4,
                overflow = TextOverflow.Ellipsis
            )

            Spacer(modifier = Modifier.height(14.dp))

            // Media attachment box
            if (post.mediaType != "none") {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(210.dp)
                        .clip(RoundedCornerShape(24.dp))
                        .background(Color.Black)
                ) {
                    if (post.mediaUrl.startsWith("http://") || post.mediaUrl.startsWith("https://")) {
                        AsyncImage(
                            model = ImageRequest.Builder(LocalContext.current)
                                .data(post.mediaUrl)
                                .crossfade(true)
                                .build(),
                            contentDescription = "Post Media",
                            modifier = Modifier.fillMaxSize(),
                            contentScale = ContentScale.Crop
                        )
                    } else {
                        CanvasMediaDrawing(
                            presetType = post.mediaUrl,
                            mediaType = post.mediaType,
                            modifier = Modifier.fillMaxSize()
                        )
                    }

                    if (post.mediaType == "video") {
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .background(Color.Black.copy(alpha = 0.2f)),
                            contentAlignment = Alignment.Center
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(54.dp)
                                    .clip(CircleShape)
                                    .background(Color.White.copy(alpha = 0.85f)),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = Icons.Default.PlayArrow,
                                    contentDescription = "Play Video",
                                    tint = EditorialPrimaryLight,
                                    modifier = Modifier.size(28.dp)
                                )
                            }
                        }
                    }
                }
                Spacer(modifier = Modifier.height(16.dp))
            }

            HorizontalDivider(
                color = if (isFeatured) Color.White.copy(alpha = 0.15f) else MaterialTheme.colorScheme.surfaceVariant,
                thickness = 1.dp
            )

            Spacer(modifier = Modifier.height(10.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                // Likes
                IconButton(
                    onClick = onLike,
                    modifier = Modifier.minimumInteractiveComponentSize()
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Icon(
                            imageVector = if (post.isLiked) Icons.Default.Favorite else Icons.Default.FavoriteBorder,
                            tint = if (post.isLiked) AlertRed else (if (isFeatured) Color.White.copy(alpha = 0.7f) else MaterialTheme.colorScheme.onSurfaceVariant),
                            contentDescription = "Like"
                        )
                        Text(
                            text = post.likesCount.toString(),
                            fontWeight = FontWeight.Medium,
                            fontSize = 13.sp,
                            color = if (isFeatured) Color.White.copy(alpha = 0.9f) else MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }

                // Comments
                IconButton(
                    onClick = onPostClick,
                    modifier = Modifier.minimumInteractiveComponentSize()
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.Comment,
                            tint = if (isFeatured) Color.White.copy(alpha = 0.7f) else MaterialTheme.colorScheme.onSurfaceVariant,
                            contentDescription = "Comments"
                        )
                        Text(
                            text = "Reply",
                            fontWeight = FontWeight.Medium,
                            fontSize = 13.sp,
                            color = if (isFeatured) Color.White.copy(alpha = 0.9f) else MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }

                // Verification Button
                Button(
                    onClick = onVerify,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = if (post.isVerified) {
                            if (isFeatured) Color.White.copy(alpha = 0.2f) else VerifiedBlue.copy(alpha = 0.12f)
                        } else Color.Transparent,
                        contentColor = if (post.isVerified) {
                            if (isFeatured) Color.White else VerifiedBlue
                        } else (if (isFeatured) Color.White.copy(alpha = 0.7f) else MaterialTheme.colorScheme.onSurfaceVariant)
                    ),
                    border = BorderStroke(
                        width = 1.dp,
                        color = if (post.isVerified) {
                            if (isFeatured) Color.White else VerifiedBlue
                        } else (if (isFeatured) Color.White.copy(alpha = 0.3f) else MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.2f))
                    ),
                    shape = RoundedCornerShape(14.dp),
                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                    modifier = Modifier.height(36.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Icon(
                            imageVector = if (post.isVerified) Icons.Default.Verified else Icons.Default.VerifiedUser,
                            contentDescription = "Verify Alert",
                            modifier = Modifier.size(16.dp)
                        )
                        Text(
                            text = if (post.isVerified) "Verified (${post.verifiedCount})" else "Verify",
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun CategoryChip(category: String, isFeatured: Boolean = false) {
    if (isFeatured) {
        Box(
            modifier = Modifier
                .clip(RoundedCornerShape(12.dp))
                .background(Color.White.copy(alpha = 0.2f))
                .padding(horizontal = 10.dp, vertical = 5.dp)
        ) {
            Text(
                text = category.uppercase(),
                fontSize = 10.sp,
                fontWeight = FontWeight.Bold,
                color = Color.White,
                letterSpacing = 1.sp
            )
        }
    } else {
        val containerColor = when (category.lowercase()) {
            "alert" -> AlertRed.copy(alpha = 0.12f)
            "event" -> VerifiedBlue.copy(alpha = 0.12f)
            "recommendation" -> IconGreen.copy(alpha = 0.12f)
            "lost & found" -> Color(0xFFFFF3E0)
            else -> MaterialTheme.colorScheme.secondaryContainer
        }
        val contentColor = when (category.lowercase()) {
            "alert" -> AlertRed
            "event" -> VerifiedBlue
            "recommendation" -> IconGreen
            "lost & found" -> Color(0xFFE65100)
            else -> MaterialTheme.colorScheme.primary
        }
        Box(
            modifier = Modifier
                .clip(RoundedCornerShape(12.dp))
                .background(containerColor)
                .padding(horizontal = 10.dp, vertical = 5.dp)
        ) {
            Text(
                text = category.uppercase(),
                fontSize = 10.sp,
                fontWeight = FontWeight.Bold,
                color = contentColor,
                letterSpacing = 1.sp
            )
        }
    }
}

// ---------------- CUSTOM MEDIA CANVAS GRAPHICS ----------------
@Composable
fun CanvasMediaDrawing(
    presetType: String,
    mediaType: String,
    modifier: Modifier = Modifier
) {
    val transition = rememberInfiniteTransition(label = "music_pulse")
    val animFactor by transition.animateFloat(
        initialValue = 0f,
        targetValue = 2f * Math.PI.toFloat(),
        animationSpec = infiniteRepeatable(
            animation = tween(2000, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "factor"
    )

    Canvas(modifier = modifier) {
        val width = size.width
        val height = size.height

        when (presetType) {
            "scene_sunset" -> {
                // Sunset sky gradient
                val skyBrush = Brush.linearGradient(
                    colors = listOf(Color(0xFF311B92), Color(0xFF880E4F), Color(0xFFFF5722)),
                    start = Offset(0f, 0f),
                    end = Offset(0f, height * 0.7f)
                )
                drawRect(brush = skyBrush)

                // Sun
                drawCircle(
                    color = Color(0xFFFFEB3B),
                    radius = 45.dp.toPx(),
                    center = Offset(width / 2f, height * 0.55f)
                )

                // Water lake
                val waterBrush = Brush.verticalGradient(
                    colors = listOf(Color(0xFF0D47A1), Color(0xFF1565C0), Color(0xFF1E88E5))
                )
                drawRect(
                    brush = waterBrush,
                    topLeft = Offset(0f, height * 0.65f),
                    size = Size(width, height * 0.35f)
                )

                // Reflections on water
                drawHorizontalWaves(width, height, Color(0xFFFFB74D))
            }
            "scene_bakery" -> {
                // Backdrop background
                drawRect(color = Color(0xFFF9EBE0))

                // Awning stripes
                val awningHeight = height * 0.25f
                drawRect(
                    color = Color(0xFFE76F51),
                    topLeft = Offset(0f, 0f),
                    size = Size(width, awningHeight)
                )

                val stripeWidth = width / 10f
                for (i in 0..10 step 2) {
                    drawRect(
                        color = Color(0xFFF4A261),
                        topLeft = Offset(i * stripeWidth, 0f),
                        size = Size(stripeWidth, awningHeight)
                    )
                }

                // Bakery Sign
                drawRect(
                    color = Color(0xFF264653),
                    topLeft = Offset(width * 0.15f, awningHeight + 10.dp.toPx()),
                    size = Size(width * 0.7f, 35.dp.toPx())
                )

                // Shelves and pastries drawings
                drawCircle(
                    color = Color(0xFFE76F51),
                    radius = 18.dp.toPx(),
                    center = Offset(width * 0.3f, height * 0.7f)
                )
                drawCircle(
                    color = Color(0xFFF4A261),
                    radius = 20.dp.toPx(),
                    center = Offset(width * 0.5f, height * 0.72f)
                )
                drawCircle(
                    color = Color(0xFF8B5A2B),
                    radius = 15.dp.toPx(),
                    center = Offset(width * 0.7f, height * 0.7f)
                )
            }
            "scene_dog" -> {
                // Warm background
                drawRect(color = Color(0xFFE9D8A6))

                // Dog floppy ears
                drawCircle(
                    color = Color(0xFF946E43),
                    radius = 35.dp.toPx(),
                    center = Offset(width * 0.28f, height * 0.45f)
                )
                drawCircle(
                    color = Color(0xFF946E43),
                    radius = 35.dp.toPx(),
                    center = Offset(width * 0.72f, height * 0.45f)
                )

                // Dog Head/Face base
                drawCircle(
                    color = Color(0xFFCA9D6D),
                    radius = 50.dp.toPx(),
                    center = Offset(width / 2f, height / 2f)
                )

                // Dog Muzzle
                drawCircle(
                    color = Color(0xFFF4F1DE),
                    radius = 24.dp.toPx(),
                    center = Offset(width / 2f, height * 0.58f)
                )

                // Nose
                drawCircle(
                    color = Color(0xFF2B2D42),
                    radius = 8.dp.toPx(),
                    center = Offset(width / 2f, height * 0.52f)
                )

                // Eyes
                drawCircle(
                    color = Color(0xFF2B2D42),
                    radius = 7.dp.toPx(),
                    center = Offset(width * 0.42f, height * 0.45f)
                )
                drawCircle(
                    color = Color(0xFF2B2D42),
                    radius = 7.dp.toPx(),
                    center = Offset(width * 0.58f, height * 0.45f)
                )
            }
            "scene_flood" -> {
                // Caution background
                drawRect(color = Color(0xFF222222))

                // Orange alert banner
                drawRect(
                    color = Color(0xFFEF6C00),
                    topLeft = Offset(0f, height * 0.25f),
                    size = Size(width, height * 0.5f)
                )

                // Chevron stripes draw
                val stripeSize = 40.dp.toPx()
                for (x in 0..(width.toInt()) step (stripeSize * 2.5f).toInt()) {
                    val points = listOf(
                        Offset(x.toFloat(), height * 0.25f),
                        Offset(x.toFloat() + stripeSize, height * 0.25f),
                        Offset(x.toFloat() + stripeSize * 2f, height * 0.75f),
                        Offset(x.toFloat() + stripeSize, height * 0.75f)
                    )
                    drawPath(
                        path = androidx.compose.ui.graphics.Path().apply {
                            moveTo(points[0].x, points[0].y)
                            lineTo(points[1].x, points[1].y)
                            lineTo(points[2].x, points[2].y)
                            lineTo(points[3].x, points[3].y)
                            close()
                        },
                        color = Color(0xFFFDD835)
                    )
                }

                // Wave lines at bottom
                drawHorizontalWaves(width, height, Color(0xFF00ACC1))
            }
            "video_music" -> {
                // Deep retro ambient visual
                val musicBg = Brush.radialGradient(
                    colors = listOf(Color(0xFF38006B), Color(0xFF000000)),
                    center = Offset(width / 2f, height / 2f),
                    radius = width / 1.5f
                )
                drawRect(brush = musicBg)

                // Interactive pulsating sound waves utilizing animFactor
                val waveCount = 20
                val spacing = width / (waveCount + 1)
                for (i in 1..waveCount) {
                    val x = spacing * i
                    val phase = i * 0.4f + animFactor
                    val waveHeight = 40.dp.toPx() * (1f + sin(phase))
                    drawLine(
                        color = Color(0xFF00E5FF),
                        start = Offset(x, (height / 2f) - waveHeight / 2f),
                        end = Offset(x, (height / 2f) + waveHeight / 2f),
                        strokeWidth = 4.dp.toPx(),
                        cap = StrokeCap.Round
                    )
                }

                // Musical Symbols
                drawCircle(
                    color = Color(0xFFFF4081),
                    radius = 4.dp.toPx(),
                    center = Offset(width * 0.25f, height * 0.25f)
                )
                drawCircle(
                    color = Color(0xFFFF4081),
                    radius = 4.dp.toPx(),
                    center = Offset(width * 0.75f, height * 0.28f)
                )
            }
            else -> {
                // Clean custom fallback drawing (Scenic Town Camera layout)
                drawRect(
                    brush = Brush.linearGradient(
                        colors = listOf(Color(0xFFD5DADD), Color(0xFFAFBBC0))
                    )
                )
                drawCircle(
                    color = Color.White.copy(alpha = 0.5f),
                    radius = height * 0.3f,
                    center = Offset(width / 2f, height / 2f)
                )
            }
        }
    }
}

private fun DrawScope.drawHorizontalWaves(width: Float, height: Float, color: Color) {
    val wavePath = androidx.compose.ui.graphics.Path().apply {
        moveTo(0f, height * 0.78f)
        for (x in 0..width.toInt() step 20) {
            val y = height * 0.78f + sin(x * 0.05f).toFloat() * 10f
            lineTo(x.toFloat(), y)
        }
        lineTo(width, height)
        lineTo(0f, height)
        close()
    }
    drawPath(path = wavePath, color = color.copy(alpha = 0.7f))
}

// ---------------- POST DETAIL SCREEN ----------------
@Composable
fun PostDetailScreen(
    post: PostEntity,
    comments: List<CommentEntity>,
    currentUser: CurrentUser,
    onLike: () -> Unit,
    onVerify: () -> Unit,
    onAddComment: (String) -> Unit,
    onPostDelete: () -> Unit,
    onBack: () -> Unit
) {
    var commentText by remember { mutableStateOf("") }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
    ) {
        // Top Back Header
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 8.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(
                onClick = onBack,
                modifier = Modifier
                    .minimumInteractiveComponentSize()
                    .testTag("back_button")
            ) {
                Icon(
                    Icons.AutoMirrored.Filled.ArrowBack,
                    contentDescription = "Go back",
                    tint = MaterialTheme.colorScheme.primary
                )
            }
            Text(
                text = "COMMUNITY BOARD",
                fontWeight = FontWeight.Bold,
                fontSize = 14.sp,
                letterSpacing = 1.sp,
                color = MaterialTheme.colorScheme.primary,
                modifier = Modifier.padding(start = 8.dp)
            )

            Spacer(modifier = Modifier.weight(1f))

            // Delete option if matches user
            if (post.username == currentUser.username) {
                IconButton(onClick = onPostDelete) {
                    Icon(Icons.Default.Delete, contentDescription = "Delete update", tint = AlertRed)
                }
            }
        }

        LazyColumn(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
                .padding(horizontal = 16.dp)
        ) {
            item {
                // Expanded Author Profile Card
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 12.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(44.dp)
                            .clip(CircleShape)
                            .background(MaterialTheme.colorScheme.secondaryContainer),
                        contentAlignment = Alignment.Center
                    ) {
                        AvatarIcon(avatar = post.userAvatar, tintColor = MaterialTheme.colorScheme.onSecondaryContainer)
                    }
                    Spacer(modifier = Modifier.width(12.dp))
                    Column {
                        Text(
                            text = post.username,
                            fontWeight = FontWeight.Bold,
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            Text(
                                text = "Broadcasting in ${post.neighborhood}",
                                fontSize = 12.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = MaterialTheme.colorScheme.primary
                            )
                            Text(text = "•", fontSize = 12.sp, color = MaterialTheme.colorScheme.secondary)
                            Text(
                                text = formatTimestamp(post.timestamp),
                                fontSize = 12.sp,
                                color = MaterialTheme.colorScheme.secondary
                            )
                        }
                    }
                }

                // Interactive Content Title & Body
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    CategoryChip(category = post.category)
                }

                Spacer(modifier = Modifier.height(12.dp))

                Text(
                    text = post.textContent,
                    style = MaterialTheme.typography.bodyLarge,
                    lineHeight = 24.sp,
                    color = MaterialTheme.colorScheme.onSurface
                )

                Spacer(modifier = Modifier.height(16.dp))

                // Large Media Container with interactive play loop
                if (post.mediaType != "none") {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(260.dp)
                            .clip(RoundedCornerShape(16.dp))
                            .background(Color.Black)
                    ) {
                        if (post.mediaUrl.startsWith("http://") || post.mediaUrl.startsWith("https://")) {
                            AsyncImage(
                                model = ImageRequest.Builder(LocalContext.current)
                                    .data(post.mediaUrl)
                                    .crossfade(true)
                                    .build(),
                                contentDescription = "Detail Media",
                                modifier = Modifier.fillMaxSize(),
                                contentScale = ContentScale.Crop
                            )
                        } else {
                            CanvasMediaDrawing(
                                presetType = post.mediaUrl,
                                mediaType = post.mediaType,
                                modifier = Modifier.fillMaxSize()
                            )
                        }

                        // Detailed interactive Simulated Video controls Player
                        if (post.mediaType == "video") {
                            VideoSimulatedController()
                        }
                    }
                    Spacer(modifier = Modifier.height(16.dp))
                }

                // Support interaction bar
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(bottom = 12.dp),
                    horizontalArrangement = Arrangement.spacedBy(16.dp)
                ) {
                    // Likes
                    OutlinedButton(
                        onClick = onLike,
                        shape = RoundedCornerShape(14.dp),
                        colors = ButtonDefaults.outlinedButtonColors(
                            contentColor = if (post.isLiked) AlertRed else MaterialTheme.colorScheme.onSurfaceVariant
                        ),
                        border = BorderStroke(1.dp, if (post.isLiked) AlertRed else MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.2f))
                    ) {
                        Icon(
                            imageVector = if (post.isLiked) Icons.Default.Favorite else Icons.Default.FavoriteBorder,
                            contentDescription = "Like"
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("${post.likesCount} Helpful Likes")
                    }

                    // Verification
                    OutlinedButton(
                        onClick = onVerify,
                        shape = RoundedCornerShape(14.dp),
                        colors = ButtonDefaults.outlinedButtonColors(
                            contentColor = if (post.isVerified) VerifiedBlue else MaterialTheme.colorScheme.onSurfaceVariant
                        ),
                        border = BorderStroke(1.dp, if (post.isVerified) VerifiedBlue else MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.2f))
                    ) {
                        Icon(
                            imageVector = if (post.isVerified) Icons.Default.Verified else Icons.Default.VerifiedUser,
                            contentDescription = "Verify"
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(if (post.isVerified) "Verified (${post.verifiedCount})" else "Verify Post")
                    }
                }

                HorizontalDivider(color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.12f))

                // Chronological neighborhood comment threads header
                Text(
                    text = "NEIGHBOR RESPONSES (${comments.size})",
                    fontWeight = FontWeight.Bold,
                    fontSize = 12.sp,
                    letterSpacing = 0.8.sp,
                    color = MaterialTheme.colorScheme.secondary,
                    modifier = Modifier.padding(top = 16.dp, bottom = 8.dp)
                )
            }

            if (comments.isEmpty()) {
                item {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 32.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = "No responses yet. Be the first neighbor to spark conversation!",
                            fontSize = 13.sp,
                            color = MaterialTheme.colorScheme.secondary,
                            textAlign = androidx.compose.ui.text.style.TextAlign.Center
                        )
                    }
                }
            } else {
                items(comments) { comment ->
                    CommentBubbleItem(comment = comment)
                }
            }
        }

        // Input bottom tray
        Surface(
            tonalElevation = 12.dp,
            color = MaterialTheme.colorScheme.surface,
            modifier = Modifier.windowInsetsPadding(WindowInsets.ime)
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(12.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                OutlinedTextField(
                    value = commentText,
                    onValueChange = { commentText = it },
                    placeholder = { Text("Write a supportive reply...") },
                    modifier = Modifier
                        .weight(1f)
                        .testTag("comment_input_box"),
                    shape = RoundedCornerShape(20.dp),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = MaterialTheme.colorScheme.primary,
                        unfocusedBorderColor = MaterialTheme.colorScheme.outline
                    )
                )

                Spacer(modifier = Modifier.width(8.dp))

                IconButton(
                    onClick = {
                        if (commentText.isNotEmpty()) {
                            onAddComment(commentText)
                            commentText = ""
                        }
                    },
                    modifier = Modifier
                        .size(48.dp)
                        .background(MaterialTheme.colorScheme.primary, CircleShape)
                        .testTag("send_comment_button")
                ) {
                    Icon(Icons.Default.Send, contentDescription = "Send", tint = Color.White)
                }
            }
        }
    }
}

@Composable
fun CommentBubbleItem(comment: CommentEntity) {
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 6.dp),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.3f)
        ),
        shape = RoundedCornerShape(topStart = 4.dp, topEnd = 16.dp, bottomStart = 16.dp, bottomEnd = 16.dp)
    ) {
        Column(modifier = Modifier.padding(12.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(
                    modifier = Modifier
                        .size(24.dp)
                        .clip(CircleShape)
                        .background(MaterialTheme.colorScheme.primary.copy(alpha = 0.2f)),
                    contentAlignment = Alignment.Center
                ) {
                    AvatarIcon(avatar = comment.userAvatar, tintColor = MaterialTheme.colorScheme.primary)
                }
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = comment.username,
                    fontWeight = FontWeight.Bold,
                    fontSize = 12.sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Spacer(modifier = Modifier.weight(1f))
                Text(
                    text = formatTimestamp(comment.timestamp),
                    fontSize = 11.sp,
                    color = MaterialTheme.colorScheme.secondary
                )
            }
            Spacer(modifier = Modifier.height(6.dp))
            Text(
                text = comment.textContent,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurface
            )
        }
    }
}

@Composable
fun VideoSimulatedController() {
    var isPlaying by remember { mutableStateOf(false) }
    var currentProgress by remember { mutableStateOf(0.44f) }

    // Pulse effect
    LaunchedEffect(isPlaying) {
        if (isPlaying) {
            while (isPlaying) {
                delay(100)
                currentProgress += 0.015f
                if (currentProgress >= 1f) {
                    currentProgress = 0f
                }
            }
        }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.Black.copy(alpha = 0.3f))
    ) {
        // Toggle play center button
        IconButton(
            onClick = { isPlaying = !isPlaying },
            modifier = Modifier
                .size(64.dp)
                .align(Alignment.Center)
                .background(Color.White.copy(alpha = 0.9f), CircleShape)
        ) {
            Icon(
                imageVector = if (isPlaying) Icons.Default.Pause else Icons.Default.PlayArrow,
                contentDescription = if (isPlaying) "Pause" else "Play",
                tint = TownTeal,
                modifier = Modifier.size(36.dp)
            )
        }

        // Seek layout
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .align(Alignment.BottomCenter)
                .background(
                    Brush.verticalGradient(
                        colors = listOf(Color.Transparent, Color.Black.copy(alpha = 0.85f))
                    )
                )
                .padding(12.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "LOCAL TIMELAPSE VIDEO",
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Bold,
                    color = Color.White
                )
                Text(
                    text = if (isPlaying) "Playing (Live Output)" else "Paused",
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Medium,
                    color = Color.White.copy(alpha = 0.75f)
                )
            }

            Spacer(modifier = Modifier.height(4.dp))

            // Seek slider
            Slider(
                value = currentProgress,
                onValueChange = { currentProgress = it },
                colors = SliderDefaults.colors(
                    activeTrackColor = DuskAmber,
                    inactiveTrackColor = Color.White.copy(alpha = 0.3f),
                    thumbColor = DuskAmber
                ),
                modifier = Modifier.fillMaxWidth()
            )
        }
    }
}

// ---------------- CREATE POST SCREEN ----------------
@Composable
fun CreatePostScreen(
    viewModel: FeedViewModel,
    currentUser: CurrentUser,
    onBack: () -> Unit
) {
    val context = LocalContext.current
    val preselectedMedia by viewModel.preselectedGalleryMedia.collectAsStateWithLifecycle()

    var contentText by remember { mutableStateOf("") }
    var selectedCategory by remember { mutableStateOf("Vibe") }
    var selectedMediaType by remember { mutableStateOf("image") } // "image", "video", "none"
    var selectedPresetUrl by remember { mutableStateOf("scene_sunset") }
    var customMediaUrl by remember { mutableStateOf("") }
    var useCustomUrl by remember { mutableStateOf(false) }

    LaunchedEffect(preselectedMedia) {
        preselectedMedia?.let { media ->
            selectedMediaType = media.mediaType
            customMediaUrl = media.uriString
            useCustomUrl = true
            viewModel.clearPreselectedGalleryMedia()
        }
    }

    // Preloaded preset visuals represent key local topics
    val photoPresets = listOf(
        Pair("Water Alert", "scene_flood"),
        Pair("Local Bakery", "scene_bakery"),
        Pair("Sunny Sunset", "scene_sunset"),
        Pair("Found Dog", "scene_dog")
    )
    val videoPresets = listOf(
        Pair("Street Music", "video_music")
    )

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .verticalScroll(rememberScrollState())
    ) {
        // Core header
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(onClick = onBack, modifier = Modifier.testTag("create_back")) {
                Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back", tint = MaterialTheme.colorScheme.primary)
            }
            Text(
                text = "POST TO ${currentUser.neighborhood.uppercase()}",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.primary,
                modifier = Modifier.padding(start = 8.dp)
            )
        }

        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp)
        ) {
            Card(
                colors = CardDefaults.cardColors(
                    containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.4f)
                ),
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(16.dp)
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Text(
                        text = "WHAT'S THE LOCAL NEWS OR VIBE?",
                        fontWeight = FontWeight.Bold,
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.secondary
                    )
                    Spacer(modifier = Modifier.height(10.dp))

                    OutlinedTextField(
                        value = contentText,
                        onValueChange = { contentText = it },
                        placeholder = { Text("What happened? What are you seeing in town? Share pictures, alerts, or details!") },
                        minLines = 4,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("post_body_input"),
                        shape = RoundedCornerShape(12.dp),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = MaterialTheme.colorScheme.primary
                        )
                    )
                }
            }

            Spacer(modifier = Modifier.height(16.dp))

            // CATEGORY SELECTOR
            Text(
                text = "TOPIC CATEGORY",
                fontWeight = FontWeight.Bold,
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.primary,
                modifier = Modifier.padding(bottom = 6.dp)
            )
            val categories = listOf("Alert", "Event", "Recommendation", "Vibe", "Lost & Found")
            LazyRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.padding(vertical = 4.dp)
            ) {
                items(categories) { cat ->
                    val isSelected = selectedCategory == cat
                    ElevatedAssistChip(
                        onClick = { selectedCategory = cat },
                        label = { Text(cat, fontWeight = FontWeight.Bold) },
                        colors = AssistChipDefaults.elevatedAssistChipColors(
                            containerColor = if (isSelected) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surface,
                            labelColor = if (isSelected) MaterialTheme.colorScheme.onPrimaryContainer else MaterialTheme.colorScheme.onSurface
                        ),
                        modifier = Modifier.testTag("create_category_$cat")
                    )
                }
            }

            Spacer(modifier = Modifier.height(16.dp))

            // MEDIA TYPE SELECTOR
            Text(
                text = "MEDIA UPLOAD TYPE",
                fontWeight = FontWeight.Bold,
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.primary,
                modifier = Modifier.padding(bottom = 6.dp)
            )
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                Button(
                    onClick = {
                        selectedMediaType = "image"
                        selectedPresetUrl = "scene_sunset"
                    },
                    colors = ButtonDefaults.buttonColors(
                        containerColor = if (selectedMediaType == "image") TownTeal else MaterialTheme.colorScheme.surfaceVariant,
                        contentColor = if (selectedMediaType == "image") Color.White else MaterialTheme.colorScheme.onSurface
                    ),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.weight(1f).testTag("select_media_image")
                ) {
                    Icon(Icons.Default.CameraAlt, contentDescription = null)
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Capture Image")
                }

                Button(
                    onClick = {
                        selectedMediaType = "video"
                        selectedPresetUrl = "video_music"
                    },
                    colors = ButtonDefaults.buttonColors(
                        containerColor = if (selectedMediaType == "video") TownTeal else MaterialTheme.colorScheme.surfaceVariant,
                        contentColor = if (selectedMediaType == "video") Color.White else MaterialTheme.colorScheme.onSurface
                    ),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.weight(1f).testTag("select_media_video")
                ) {
                    Icon(Icons.Default.Videocam, contentDescription = null)
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Capture Video")
                }
            }

            Spacer(modifier = Modifier.height(10.dp))

            val singlePhotoPickerLauncher = rememberLauncherForActivityResult(
                contract = ActivityResultContracts.PickVisualMedia()
            ) { uri ->
                if (uri != null) {
                    customMediaUrl = uri.toString()
                    useCustomUrl = true
                    val mime = context.contentResolver.getType(uri)
                    val isVideo = uri.toString().contains("video", ignoreCase = true) || 
                                  mime?.startsWith("video") == true
                    selectedMediaType = if (isVideo) "video" else "image"
                }
            }

            OutlinedButton(
                onClick = {
                    singlePhotoPickerLauncher.launch(
                        PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageAndVideo)
                    )
                },
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary),
                colors = ButtonDefaults.outlinedButtonColors(
                    contentColor = MaterialTheme.colorScheme.primary
                ),
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(46.dp)
                    .testTag("pick_device_file")
            ) {
                Icon(Icons.Default.PhotoLibrary, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(modifier = Modifier.width(8.dp))
                Text("Pick Photo or Video from Phone", fontWeight = FontWeight.Bold, fontSize = 13.sp)
            }

            Spacer(modifier = Modifier.height(16.dp))

            // ATTACHMENT EMULATOR CONTROLS
            if (selectedMediaType != "none") {
                Card(
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(16.dp)) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(
                                text = "MEDIA SELECTION ENGINE",
                                fontWeight = FontWeight.Bold,
                                fontSize = 11.sp,
                                letterSpacing = 0.5.sp,
                                color = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.weight(1f)
                            )
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Text("Custom URL", fontSize = 11.sp, fontWeight = FontWeight.Bold)
                                Checkbox(
                                    checked = useCustomUrl,
                                    onCheckedChange = { useCustomUrl = it },
                                    modifier = Modifier.testTag("use_custom_url_checkbox")
                                )
                            }
                        }

                        if (useCustomUrl) {
                            OutlinedTextField(
                                value = customMediaUrl,
                                onValueChange = { customMediaUrl = it },
                                placeholder = { Text("Paste any photo/video internet web URL...") },
                                label = { Text("External Media URL") },
                                singleLine = true,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(vertical = 8.dp)
                                    .testTag("custom_url_input"),
                                shape = RoundedCornerShape(12.dp)
                            )
                        } else {
                            // Preset visual choice matrix
                            Text(
                                text = "Select local simulator scene to record/capture:",
                                fontSize = 12.sp,
                                modifier = Modifier.padding(vertical = 6.dp)
                            )
                            val activePresets = if (selectedMediaType == "image") photoPresets else videoPresets

                            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                items(activePresets) { item ->
                                    val isSelected = selectedPresetUrl == item.second
                                    FilterChip(
                                        selected = isSelected,
                                        onClick = { selectedPresetUrl = item.second },
                                        label = { Text(item.first) },
                                        modifier = Modifier.testTag("preset_chip_${item.second}")
                                    )
                                }
                            }
                        }

                        Spacer(modifier = Modifier.height(12.dp))

                        // Simulator viewfinder drawing
                        Text(
                            text = "CAMERA VIEWFINDER SIMULATOR",
                            fontWeight = FontWeight.Bold,
                            fontSize = 11.sp,
                            color = MaterialTheme.colorScheme.secondary
                        )
                        Spacer(modifier = Modifier.height(6.dp))

                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(150.dp)
                                .clip(RoundedCornerShape(10.dp))
                                .background(Color.Black)
                        ) {
                            if (useCustomUrl && customMediaUrl.isNotBlank()) {
                                AsyncImage(
                                    model = ImageRequest.Builder(LocalContext.current)
                                        .data(customMediaUrl)
                                        .crossfade(true)
                                        .build(),
                                    contentDescription = "Live Viewfinder",
                                    modifier = Modifier.fillMaxSize(),
                                    contentScale = ContentScale.Crop
                                )
                            } else {
                                CanvasMediaDrawing(
                                    presetType = selectedPresetUrl,
                                    mediaType = selectedMediaType,
                                    modifier = Modifier.fillMaxSize()
                                )
                            }
                            // Simulated grid overlay
                            CameraGridOverlay()
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(24.dp))

            // BROADCAST BUTTON
            Button(
                onClick = {
                    if (contentText.isNotBlank()) {
                        val finalMediaUrl = if (useCustomUrl) customMediaUrl else selectedPresetUrl
                        // Mock latitude/longitude for simulation mapping around Portland area
                        val randomLat = 45.51 + (Math.random() * 0.03 - 0.015)
                        val randomLng = -122.67 + (Math.random() * 0.03 - 0.015)

                        viewModel.createPost(
                            textContent = contentText,
                            mediaType = selectedMediaType,
                            mediaUrl = finalMediaUrl,
                            category = selectedCategory,
                            lat = randomLat.toFloat(),
                            lng = randomLng.toFloat()
                        )
                        onBack()
                    }
                },
                enabled = contentText.isNotBlank(),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(56.dp)
                    .testTag("btn_broadcast_post"),
                shape = RoundedCornerShape(16.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = TownTeal,
                    contentColor = Color.White
                )
            ) {
                Icon(Icons.Default.Send, contentDescription = null, tint = Color.White)
                Spacer(modifier = Modifier.width(10.dp))
                Text(
                    text = "Broadcast to neighbors",
                    fontWeight = FontWeight.Bold,
                    fontSize = 16.sp
                )
            }

            Spacer(modifier = Modifier.height(40.dp))
        }
    }
}

@Composable
fun CameraGridOverlay() {
    Canvas(modifier = Modifier.fillMaxSize()) {
        val width = size.width
        val height = size.height

        // Horizontal lines
        drawLine(
            color = Color.White.copy(alpha = 0.25f),
            start = Offset(0f, height / 3f),
            end = Offset(width, height / 3f),
            strokeWidth = 1.dp.toPx()
        )
        drawLine(
            color = Color.White.copy(alpha = 0.25f),
            start = Offset(0f, height * 2f / 3f),
            end = Offset(width, height * 2f / 3f),
            strokeWidth = 1.dp.toPx()
        )

        // Vertical lines
        drawLine(
            color = Color.White.copy(alpha = 0.25f),
            start = Offset(width / 3f, 0f),
            end = Offset(width / 3f, height),
            strokeWidth = 1.dp.toPx()
        )
        drawLine(
            color = Color.White.copy(alpha = 0.25f),
            start = Offset(width * 2f / 3f, 0f),
            end = Offset(width * 2f / 3f, height),
            strokeWidth = 1.dp.toPx()
        )

        // Target center viewfinder
        drawCircle(
            color = ActionRed.copy(alpha = 0.7f),
            radius = 3.dp.toPx(),
            center = Offset(width / 2f, height / 2f)
        )
    }
}

val ActionRed = Color(0xFFFF5252)

// ---------------- LOCAL NEIGHBORHOOD MAP OVERLAY (CANVAS DESIGNED) ----------------
@Composable
fun LocalMapScreen(
    viewModel: FeedViewModel,
    onPostSelected: (Int) -> Unit
) {
    val uiState by viewModel.feedUiState.collectAsStateWithLifecycle()
    var selectedPostPin by remember { mutableStateOf<PostEntity?>(null) }

    // Map offset coordinates
    var offsetX by remember { mutableStateOf(0f) }
    var offsetY by remember { mutableStateOf(0f) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
    ) {
        // Map Hub header
        Column(modifier = Modifier.padding(16.dp)) {
            Text(
                text = "TOWN VIBE COMMUNITY RADAR",
                fontWeight = FontWeight.Bold,
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.primary
            )
            Text(
                text = "Click community beacons/pins physically plotted on our local coordinates vector map.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.secondary
            )
        }

        Box(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 4.dp)
                .clip(RoundedCornerShape(24.dp))
                .border(2.dp, MaterialTheme.colorScheme.primaryContainer, RoundedCornerShape(24.dp))
        ) {
            when (val state = uiState) {
                is FeedUiState.Loading -> {
                    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                        CircularProgressIndicator()
                    }
                }
                is FeedUiState.Success -> {
                    // Custom Map Vector Screen using drawing Canvas in Jetpack Compose
                    Canvas(
                        modifier = Modifier
                            .fillMaxSize()
                            .background(Color(0xFFE5ECE9)) // Light blueprint layout design
                            .pointerInput(Unit) {
                                // Simple pin click mapping
                            }
                    ) {
                        val width = size.width
                        val height = size.height

                        // Draw Grid lines
                        val gridSize = 40.dp.toPx()
                        for (x in 0..(width.toInt()) step gridSize.toInt()) {
                            drawLine(
                                color = Color.White.copy(alpha = 0.5f),
                                start = Offset(x.toFloat(), 0f),
                                end = Offset(x.toFloat(), height),
                                strokeWidth = 1f
                            )
                        }
                        for (y in 0..(height.toInt()) step gridSize.toInt()) {
                            drawLine(
                                color = Color.White.copy(alpha = 0.5f),
                                start = Offset(0f, y.toFloat()),
                                end = Offset(width, y.toFloat()),
                                strokeWidth = 1f
                            )
                        }

                        // Draw stylized layout sectors represent regions: Maplewood, heights, riverfront, downtown
                        drawSectorLabel(width * 0.25f, height * 0.25f, "Maplewood Sector")
                        drawSectorLabel(width * 0.75f, height * 0.25f, "Heights Sector")
                        drawSectorLabel(width * 0.8f, height * 0.75f, "Oceanview division")
                        drawSectorLabel(width * 0.35f, height * 0.8f, "Downtown Central")

                        // Draw Rivers and Parks layouts vectors
                        drawRiverSectors(width, height)

                        // Plot Post pins. Since coordinate varies, map lat to x and lng to y
                        state.posts.forEach { post ->
                            // Pin calculations
                            val pinX = width * 0.5f + (post.lng + 122.67f) * width * 10f
                            val pinY = height * 0.5f - (post.lat - 45.52f) * height * 10f

                            // Verify post coordinates are safe bound, clamp otherwise
                            val safeX = pinX.coerceIn(40.dp.toPx(), width - 40.dp.toPx())
                            val safeY = pinY.coerceIn(40.dp.toPx(), height - 40.dp.toPx())

                            // Choose pinpoint icon color based on Alert, event, recommendation categories
                            val pinColor = when (post.category.lowercase()) {
                                "alert" -> AlertRed
                                "event" -> VerifiedBlue
                                "recommendation" -> IconGreen
                                else -> TownAmber
                            }

                            // Glowing background circle
                            drawCircle(
                                color = pinColor.copy(alpha = 0.25f),
                                radius = 18.dp.toPx(),
                                center = Offset(safeX, safeY)
                            )

                            // Pin body circle
                            drawCircle(
                                color = pinColor,
                                radius = 7.dp.toPx(),
                                center = Offset(safeX, safeY)
                            )
                            drawCircle(
                                color = Color.White,
                                radius = 3.dp.toPx(),
                                center = Offset(safeX, safeY)
                            )
                        }
                    }

                    // Floating overlays for physical click nodes
                    state.posts.forEach { post ->
                        BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
                            val maxWidth = constraints.maxWidth.toFloat()
                            val maxHeight = constraints.maxHeight.toFloat()

                            val pinX = maxWidth * 0.5f + (post.lng + 122.67f) * maxWidth * 10f
                            val pinY = maxHeight * 0.5f - (post.lat - 45.52f) * maxHeight * 10f

                            val dDensity = LocalContext.current.resources.displayMetrics.density
                            val safeX = (pinX / dDensity).coerceIn(40f, (maxWidth / dDensity) - 40f)
                            val safeY = (pinY / dDensity).coerceIn(40f, (maxHeight / dDensity) - 40f)

                            Box(
                                modifier = Modifier
                                    .size(36.dp)
                                    .offset(x = Dp(safeX) - 18.dp, y = Dp(safeY) - 18.dp)
                                    .clickable {
                                        selectedPostPin = post
                                    }
                                    .testTag("map_pin_overlay_${post.id}")
                            )
                        }
                    }

                    // Dynamic callout bubble pin cards
                    selectedPostPin?.let { post ->
                        Card(
                            modifier = Modifier
                                .align(Alignment.BottomCenter)
                                .padding(16.dp)
                                .fillMaxWidth()
                                .shadow(16.dp, RoundedCornerShape(16.dp))
                                .testTag("map_post_card_${post.id}"),
                            colors = CardDefaults.cardColors(
                                containerColor = MaterialTheme.colorScheme.surface
                            ),
                            shape = RoundedCornerShape(20.dp),
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.primaryContainer)
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(16.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                                    ) {
                                        CategoryChip(category = post.category)
                                        Text(
                                            text = post.neighborhood,
                                            fontSize = 11.sp,
                                            fontWeight = FontWeight.Bold,
                                            color = MaterialTheme.colorScheme.primary
                                        )
                                    }
                                    Spacer(modifier = Modifier.height(4.dp))
                                    Text(
                                        text = post.textContent,
                                        fontSize = 13.sp,
                                        maxLines = 2,
                                        overflow = TextOverflow.Ellipsis,
                                        color = MaterialTheme.colorScheme.onSurface
                                    )
                                    Spacer(modifier = Modifier.height(2.dp))
                                    Text(
                                        text = "posted by ${post.username}",
                                        fontSize = 11.sp,
                                        color = MaterialTheme.colorScheme.secondary
                                    )
                                }

                                Spacer(modifier = Modifier.width(12.dp))

                                Button(
                                    onClick = { onPostSelected(post.id) },
                                    shape = RoundedCornerShape(12.dp),
                                    colors = ButtonDefaults.buttonColors(
                                        containerColor = TownTeal,
                                        contentColor = Color.White
                                    ),
                                    modifier = Modifier.testTag("btn_map_view_card")
                                ) {
                                    Text("View", fontWeight = FontWeight.Bold)
                                }

                                Spacer(modifier = Modifier.width(4.dp))

                                IconButton(
                                    onClick = { selectedPostPin = null },
                                    modifier = Modifier.size(24.dp)
                                ) {
                                    Icon(
                                        Icons.Default.Close,
                                        contentDescription = "Close",
                                        tint = MaterialTheme.colorScheme.secondary
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
        Spacer(modifier = Modifier.height(60.dp))
    }
}

private fun DrawScope.drawSectorLabel(x: Float, y: Float, label: String) {
    drawRect(
        color = Color(0x33264653),
        topLeft = Offset(x - 60.dp.toPx(), y - 10.dp.toPx()),
        size = Size(120.dp.toPx(), 20.dp.toPx())
    )
}

private fun DrawScope.drawRiverSectors(width: Float, height: Float) {
    // Elegant flowing river vector line
    val riverPath = androidx.compose.ui.graphics.Path().apply {
        moveTo(0f, height * 0.45f)
        cubicTo(
            width * 0.35f, height * 0.45f,
            width * 0.65f, height * 0.65f,
            width, height * 0.65f
        )
    }
    drawPath(
        path = riverPath,
        color = Color(0xFF90CAF9),
        style = Stroke(width = 12.dp.toPx(), cap = StrokeCap.Round)
    )
}

// ---------------- PROFILE MANAGEMENT SCREEN ----------------
@Composable
fun ProfileScreen(
    viewModel: FeedViewModel,
    currentUser: CurrentUser
) {
    var editUsername by remember { mutableStateOf(currentUser.username) }
    var editNeighborhood by remember { mutableStateOf(currentUser.neighborhood) }
    var editAvatar by remember { mutableStateOf(currentUser.avatar) }

    val neighborhoods = listOf("Maplewood", "Heights", "Downtown", "Riverfront", "Oceanview")
    val avatarChoices = listOf("avatar_1", "avatar_2", "avatar_3", "avatar_4", "avatar_5")

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .verticalScroll(rememberScrollState())
            .padding(16.dp)
    ) {
        Text(
            text = "NEIGHBOR PROFILE WORKSTATION",
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.primary,
            modifier = Modifier.padding(bottom = 16.dp, top = 8.dp)
        )

        // Custom summary stats layout cards
        Card(
            colors = CardDefaults.cardColors(
                containerColor = MaterialTheme.colorScheme.primaryContainer
            ),
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(20.dp)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(20.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                // Large Avatar display
                Box(
                    modifier = Modifier
                        .size(100.dp)
                        .clip(CircleShape)
                        .background(MaterialTheme.colorScheme.onPrimaryContainer),
                    contentAlignment = Alignment.Center
                ) {
                    AvatarIcon(avatar = editAvatar, tintColor = MaterialTheme.colorScheme.primaryContainer)
                }

                Spacer(modifier = Modifier.height(16.dp))

                Text(
                    text = currentUser.username,
                    style = MaterialTheme.typography.headlineSmall,
                    fontWeight = FontWeight.Black,
                    color = MaterialTheme.colorScheme.onPrimaryContainer
                )

                Text(
                    text = "Broadcast Station: ${currentUser.neighborhood} Sector",
                    fontSize = 13.sp,
                    color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.8f)
                )

                Spacer(modifier = Modifier.height(16.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceEvenly
                ) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text("3", fontWeight = FontWeight.Bold, fontSize = 24.sp, color = MaterialTheme.colorScheme.onPrimaryContainer)
                        Text("POSTS ADDED", fontSize = 10.sp, fontWeight = FontWeight.Bold)
                    }
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text("12", fontWeight = FontWeight.Bold, fontSize = 24.sp, color = MaterialTheme.colorScheme.onPrimaryContainer)
                        Text("USER REVIEWS", fontSize = 10.sp, fontWeight = FontWeight.Bold)
                    }
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text("85", fontWeight = FontWeight.Bold, fontSize = 24.sp, color = MaterialTheme.colorScheme.onPrimaryContainer)
                        Text("HELPFUL LIKES", fontSize = 10.sp, fontWeight = FontWeight.Bold)
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(20.dp))

        // Profile input controls cards
        Card(
            shape = RoundedCornerShape(16.dp),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(modifier = Modifier.padding(16.dp)) {
                Text(
                    text = "EDIT STATION PARAMETERS",
                    fontWeight = FontWeight.Bold,
                    fontSize = 12.sp,
                    color = MaterialTheme.colorScheme.primary
                )
                Spacer(modifier = Modifier.height(12.dp))

                OutlinedTextField(
                    value = editUsername,
                    onValueChange = { editUsername = it },
                    label = { Text("Display Name / Broadcast handle") },
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("profile_username_input"),
                    shape = RoundedCornerShape(12.dp)
                )

                Spacer(modifier = Modifier.height(16.dp))

                Text(
                    text = "NEIGHBORHOOD REGION SECTOR",
                    fontWeight = FontWeight.Bold,
                    fontSize = 11.sp,
                    color = MaterialTheme.colorScheme.secondary,
                    modifier = Modifier.padding(bottom = 6.dp)
                )
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(neighborhoods) { sector ->
                        val isSelected = editNeighborhood == sector
                        FilterChip(
                            selected = isSelected,
                            onClick = { editNeighborhood = sector },
                            label = { Text(sector) },
                            modifier = Modifier.testTag("profile_sector_$sector")
                        )
                    }
                }

                Spacer(modifier = Modifier.height(16.dp))

                Text(
                    text = "CHOOSE AVATAR VISUAL ICON",
                    fontWeight = FontWeight.Bold,
                    fontSize = 11.sp,
                    color = MaterialTheme.colorScheme.secondary,
                    modifier = Modifier.padding(bottom = 6.dp)
                )
                Row(
                    horizontalArrangement = Arrangement.SpaceBetween,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    avatarChoices.forEach { av ->
                        val isSelected = editAvatar == av
                        Box(
                            modifier = Modifier
                                .size(44.dp)
                                .clip(CircleShape)
                                .background(if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surfaceVariant)
                                .border(
                                    width = if (isSelected) 3.dp else 0.dp,
                                    color = MaterialTheme.colorScheme.outlineVariant,
                                    shape = CircleShape
                                )
                                .clickable { editAvatar = av }
                                .testTag("profile_avatar_$av"),
                            contentAlignment = Alignment.Center
                        ) {
                            AvatarIcon(
                                avatar = av,
                                tintColor = if (isSelected) Color.White else MaterialTheme.colorScheme.primary
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.height(24.dp))

                Button(
                    onClick = {
                        viewModel.updateProfile(editUsername, editNeighborhood, editAvatar)
                    },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                        .testTag("profile_save_button"),
                    shape = RoundedCornerShape(12.dp)
                ) {
                    Text("Save Active parameters", fontWeight = FontWeight.Bold)
                }
            }
        }
        Spacer(modifier = Modifier.height(80.dp))
    }
}

// Format timestamp beautifully represent localized post dates
fun formatTimestamp(timestamp: Long): String {
    val diff = System.currentTimeMillis() - timestamp
    return when {
        diff < 60000 -> "now"
        diff < 3600000 -> "${diff / 60000}m ago"
        diff < 86400000 -> "${diff / 3600000}h ago"
        else -> {
            val sdf = SimpleDateFormat("MMM dd", Locale.getDefault())
            sdf.format(Date(timestamp))
        }
    }
}

@Composable
fun GalleryMediaThumbnail(
    mediaUrl: String,
    mediaType: String,
    modifier: Modifier = Modifier
) {
    Box(modifier = modifier) {
        if (mediaUrl.startsWith("scene_") || mediaUrl.startsWith("video_")) {
            CanvasMediaDrawing(
                presetType = mediaUrl,
                mediaType = mediaType,
                modifier = Modifier.fillMaxSize()
            )
        } else {
            AsyncImage(
                model = ImageRequest.Builder(LocalContext.current)
                    .data(mediaUrl)
                    .crossfade(true)
                    .build(),
                contentDescription = null,
                modifier = Modifier.fillMaxSize(),
                contentScale = ContentScale.Crop
            )
        }
        
        if (mediaType == "video") {
            Box(
                modifier = Modifier
                    .align(Alignment.BottomEnd)
                    .padding(6.dp)
                    .clip(RoundedCornerShape(4.dp))
                    .background(Color.Black.copy(alpha = 0.7f))
                    .padding(horizontal = 4.dp, vertical = 2.dp)
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        imageVector = Icons.Default.PlayArrow,
                        contentDescription = "Video",
                        tint = Color.White,
                        modifier = Modifier.size(10.dp)
                    )
                    Spacer(modifier = Modifier.width(2.dp))
                    Text(
                        text = "VIDEO",
                        color = Color.White,
                        fontSize = 8.sp,
                        fontWeight = FontWeight.Bold
                    )
                }
            }
        }
    }
}

@Composable
fun LocalGalleryScreen(
    viewModel: FeedViewModel,
    onBackToFeed: () -> Unit,
    onPostMedia: (GalleryMediaItem) -> Unit
) {
    val context = LocalContext.current
    val items by viewModel.localMediaItems.collectAsStateWithLifecycle()
    val isLoading by viewModel.isLoadingLocalMedia.collectAsStateWithLifecycle()

    var activeTab by remember { mutableStateOf("All") } // "All", "Photos", "Videos"
    var selectedItemForDetail by remember { mutableStateOf<GalleryMediaItem?>(null) }

    var hasPermission by remember {
        mutableStateOf(
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                ContextCompat.checkSelfPermission(context, Manifest.permission.READ_MEDIA_IMAGES) == PackageManager.PERMISSION_GRANTED &&
                ContextCompat.checkSelfPermission(context, Manifest.permission.READ_MEDIA_VIDEO) == PackageManager.PERMISSION_GRANTED
            } else {
                ContextCompat.checkSelfPermission(context, Manifest.permission.READ_EXTERNAL_STORAGE) == PackageManager.PERMISSION_GRANTED
            }
        )
    }

    val permissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestMultiplePermissions()
    ) { permissions ->
        val imagesOk = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            permissions[Manifest.permission.READ_MEDIA_IMAGES] == true
        } else {
            permissions[Manifest.permission.READ_EXTERNAL_STORAGE] == true
        }
        val videosOk = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            permissions[Manifest.permission.READ_MEDIA_VIDEO] == true
        } else {
            true
        }
        hasPermission = imagesOk && videosOk
        if (imagesOk && videosOk) {
            viewModel.loadLocalMedia()
        }
    }

    LaunchedEffect(hasPermission) {
        if (hasPermission) {
            viewModel.loadLocalMedia()
        }
    }

    val photoPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) {
            val isVideo = uri.toString().contains("video", ignoreCase = true) || 
                          context.contentResolver.getType(uri)?.startsWith("video") == true
            viewModel.addMediaToGallery(uri, if (isVideo) "video" else "image")
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .padding(top = 16.dp)
    ) {
        // Aesthetic Editorial Header
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "LOCAL MEDIA REGISTRY",
                    fontSize = 22.sp,
                    fontFamily = FontFamily.Serif,
                    fontWeight = FontWeight.Bold,
                    letterSpacing = 0.5.sp,
                    color = MaterialTheme.colorScheme.primary
                )
                IconButton(
                    onClick = {
                        photoPickerLauncher.launch(
                            PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageAndVideo)
                        )
                    },
                    modifier = Modifier.testTag("gallery_import_btn")
                ) {
                    Icon(
                        imageVector = Icons.Default.AddPhotoAlternate,
                        contentDescription = "Import From Device",
                        tint = TownTeal,
                        modifier = Modifier.size(28.dp)
                    )
                }
            }
            Text(
                text = "NEIGHBORHOOD FIELD ARCHIVE — LOCAL PHOTOS & BROADCAST MATERIALS",
                fontSize = 10.sp,
                fontWeight = FontWeight.Bold,
                letterSpacing = 1.sp,
                color = MaterialTheme.colorScheme.secondary,
                modifier = Modifier.padding(top = 2.dp, bottom = 12.dp)
            )
            Divider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.3f), thickness = 1.dp)
        }

        // Segmented filter tabs (Editorial Style)
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 12.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            val tabs = listOf("All", "Photos", "Videos")
            tabs.forEach { tab ->
                val isSelected = activeTab == tab
                Surface(
                    onClick = { activeTab = tab },
                    shape = RoundedCornerShape(20.dp),
                    color = if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f),
                    contentColor = if (isSelected) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurfaceVariant,
                    border = if (isSelected) null else BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.15f)),
                    modifier = Modifier
                        .weight(1f)
                        .height(36.dp)
                        .testTag("gallery_tab_$tab")
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Text(
                            text = tab.uppercase(),
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold,
                            letterSpacing = 0.5.sp
                        )
                    }
                }
            }
        }

        if (!hasPermission) {
            // Permission Block State (Editorial design with warm backing and direct simulated fallback option)
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(16.dp),
                contentAlignment = Alignment.Center
            ) {
                Card(
                    shape = RoundedCornerShape(20.dp),
                    colors = CardDefaults.cardColors(
                        containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.3f)
                    ),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.2f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(24.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Icon(
                            imageVector = Icons.Default.Security,
                            contentDescription = "Permissions Required",
                            tint = TownAmber,
                            modifier = Modifier.size(48.dp)
                        )
                        Spacer(modifier = Modifier.height(16.dp))
                        Text(
                            text = "OFFLINE STORAGE ACCESSIBILITY",
                            fontWeight = FontWeight.Bold,
                            fontSize = 14.sp,
                            letterSpacing = 1.sp,
                            color = MaterialTheme.colorScheme.primary
                        )
                        Spacer(modifier = Modifier.height(8.dp))
                        Text(
                            text = "To access photos & footage directly from your device's library, Town Vibe requires read access. Your local media never leaves this device.",
                            fontSize = 12.sp,
                            textAlign = androidx.compose.ui.text.style.TextAlign.Center,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            lineHeight = 18.sp
                        )
                        Spacer(modifier = Modifier.height(24.dp))
                        Button(
                            onClick = {
                                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                                    permissionLauncher.launch(
                                        arrayOf(
                                            Manifest.permission.READ_MEDIA_IMAGES,
                                            Manifest.permission.READ_MEDIA_VIDEO
                                        )
                                    )
                                } else {
                                    permissionLauncher.launch(arrayOf(Manifest.permission.READ_EXTERNAL_STORAGE))
                                }
                            },
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.fillMaxWidth().height(48.dp).testTag("btn_grant_storage")
                        ) {
                            Text("Grant Storage Access", fontWeight = FontWeight.Bold)
                        }
                        Spacer(modifier = Modifier.height(12.dp))
                        OutlinedButton(
                            onClick = {
                                viewModel.populateSimulatedGallery()
                                hasPermission = true // Temporarily simulate permission grant
                            },
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.secondary),
                            colors = ButtonDefaults.outlinedButtonColors(contentColor = MaterialTheme.colorScheme.secondary),
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.fillMaxWidth().height(48.dp).testTag("btn_sandbox_gallery")
                        ) {
                            Text("Load Sandbox Media Simulator", fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }
        } else {
            if (isLoading) {
                Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    CircularProgressIndicator(color = TownTeal)
                }
            } else {
                val filteredItems = remember(items, activeTab) {
                    when (activeTab) {
                        "Photos" -> items.filter { it.mediaType == "image" }
                        "Videos" -> items.filter { it.mediaType == "video" }
                        else -> items
                    }
                }

                if (filteredItems.isEmpty()) {
                    // Empty state
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(16.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Icon(
                                imageVector = Icons.Default.PhotoAlbum,
                                contentDescription = "Empty Gallery",
                                tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.4f),
                                modifier = Modifier.size(64.dp)
                            )
                            Spacer(modifier = Modifier.height(12.dp))
                            Text(
                                text = "No Media Files Listed",
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.primary,
                                fontSize = 16.sp
                            )
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(
                                text = "Your emulator has no photos/videos in the gallery yet.",
                                fontSize = 12.sp,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Spacer(modifier = Modifier.height(16.dp))
                            Button(
                                onClick = {
                                    photoPickerLauncher.launch(
                                        PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageAndVideo)
                                    )
                                },
                                shape = RoundedCornerShape(12.dp)
                            ) {
                                Text("Choose Custom File from Disk")
                            }
                        }
                    }
                } else {
                    // Grid of Media (Scrollable)
                    Box(modifier = Modifier.fillMaxSize()) {
                        val scrollState = rememberScrollState()
                        Column(
                            modifier = Modifier
                                .fillMaxSize()
                                .verticalScroll(scrollState)
                                .padding(horizontal = 16.dp)
                        ) {
                            val columns = 3
                            val chunkedItems = filteredItems.chunked(columns)
                            chunkedItems.forEach { rowItems ->
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(vertical = 4.dp),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    rowItems.forEach { item ->
                                        Box(
                                            modifier = Modifier
                                                .weight(1f)
                                                .aspectRatio(1f)
                                                .clip(RoundedCornerShape(8.dp))
                                                .border(
                                                    1.dp,
                                                    MaterialTheme.colorScheme.outline.copy(alpha = 0.1f),
                                                    RoundedCornerShape(8.dp)
                                                )
                                                .clickable { selectedItemForDetail = item }
                                                .testTag("gallery_item_${item.id}")
                                        ) {
                                            GalleryMediaThumbnail(
                                                mediaUrl = item.uriString,
                                                mediaType = item.mediaType,
                                                modifier = Modifier.fillMaxSize()
                                            )
                                        }
                                    }
                                    // Empty spots to maintain sizing ratio
                                    val remainder = columns - rowItems.size
                                    if (remainder > 0) {
                                        for (i in 0 until remainder) {
                                            Spacer(modifier = Modifier.weight(1f))
                                        }
                                    }
                                }
                            }
                            Spacer(modifier = Modifier.height(80.dp))
                        }
                    }
                }
            }
        }
    }

    // Detail spotlight dialog
    selectedItemForDetail?.let { item ->
        AlertDialog(
            onDismissRequest = { selectedItemForDetail = null },
            title = {
                Text(
                    text = "MEDIA REGISTRY SPOTLIGHT",
                    fontFamily = FontFamily.Serif,
                    fontWeight = FontWeight.Bold,
                    fontSize = 16.sp,
                    color = MaterialTheme.colorScheme.primary
                )
            },
            text = {
                Column(modifier = Modifier.fillMaxWidth()) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(180.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .background(Color.Black)
                    ) {
                        GalleryMediaThumbnail(
                            mediaUrl = item.uriString,
                            mediaType = item.mediaType,
                            modifier = Modifier.fillMaxSize()
                        )
                    }
                    Spacer(modifier = Modifier.height(12.dp))
                    Text(
                        text = "METADATA & DETAILS",
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold,
                        letterSpacing = 0.5.sp,
                        color = MaterialTheme.colorScheme.secondary
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = "Type: ${item.mediaType.uppercase()}",
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = "Label: ${item.label}",
                        fontSize = 12.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    val dateFormatted = remember(item.dateAdded) {
                        try {
                            val sdf = SimpleDateFormat("MMM d, yyyy, h:mm a", Locale.getDefault())
                            sdf.format(Date(item.dateAdded * 1000))
                        } catch (e: Exception) {
                            "Unknown Date"
                        }
                    }
                    Text(
                        text = "Captured: $dateFormatted",
                        fontSize = 12.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        onPostMedia(item)
                        selectedItemForDetail = null
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = TownTeal),
                    modifier = Modifier.testTag("gallery_detail_broadcast_btn")
                ) {
                    Text("Broadcast This Media", fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = { selectedItemForDetail = null }) {
                    Text("Cancel")
                }
            },
            shape = RoundedCornerShape(20.dp)
        )
    }
}
