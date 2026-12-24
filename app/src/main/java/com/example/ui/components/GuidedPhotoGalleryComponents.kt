package com.example.ui.components

import android.content.Context
import android.net.Uri
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AddAPhoto
import androidx.compose.material.icons.rounded.AddPhotoAlternate
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Collections
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Fullscreen
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.core.content.FileProvider
import com.example.R
import com.example.data.model.CarListing
import com.example.data.model.EditableGallerySlot
import com.example.data.model.GalleryDisplayItem
import com.example.data.model.GuidedPhotoSlotEngine
import com.example.data.model.GuidedPhotoSlotType
import com.example.data.model.ListingPhotoSlot
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File

private fun createTempGalleryCameraUri(context: Context): Pair<Uri, File> {
    val dir = File(context.cacheDir, "camera_captures").apply { mkdirs() }
    val file = File(dir, "slot_${System.currentTimeMillis()}.jpg")
    val uri = FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", file)
    return uri to file
}

@Composable
fun GuidedPhotoSlotPickerRow(
    slots: List<EditableGallerySlot>,
    onSlotsChange: (List<EditableGallerySlot>) -> Unit,
    modifier: Modifier = Modifier,
    titleOverride: String? = null
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var activeSlotTarget by remember { mutableStateOf(GuidedPhotoSlotType.COVER_FRONT) }
    var processingSlot by remember { mutableStateOf<GuidedPhotoSlotType?>(null) }
    var pendingCameraFile by remember { mutableStateOf<File?>(null) }
    var pendingCameraUri by remember { mutableStateOf<Uri?>(null) }

    val normalized = remember(slots) { GuidedPhotoSlotEngine.normalizeSlots(slots) }
    val populatedCount = remember(normalized) { GuidedPhotoSlotEngine.populatedSlots(normalized).size }

    val galleryLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) {
            val target = activeSlotTarget
            processingSlot = target
            scope.launch {
                val encoded = withContext(Dispatchers.IO) {
                    ImageCompressUtils.encodeUriToGallerySlotBase64(context, uri)
                }
                processingSlot = null
                if (encoded != null) {
                    onSlotsChange(
                        GuidedPhotoSlotEngine.updateSlotPhoto(normalized, target, encoded)
                    )
                } else {
                    Toast.makeText(
                        context,
                        context.getString(R.string.photo_processing_error),
                        Toast.LENGTH_SHORT
                    ).show()
                }
            }
        }
    }

    val cameraLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.TakePicture()
    ) { success ->
        val file = pendingCameraFile
        val uri = pendingCameraUri
        val target = activeSlotTarget
        if (success && uri != null) {
            processingSlot = target
            scope.launch {
                val encoded = withContext(Dispatchers.IO) {
                    ImageCompressUtils.encodeUriToGallerySlotBase64(context, uri)
                }
                file?.delete()
                pendingCameraFile = null
                pendingCameraUri = null
                processingSlot = null
                if (encoded != null) {
                    onSlotsChange(
                        GuidedPhotoSlotEngine.updateSlotPhoto(normalized, target, encoded)
                    )
                } else {
                    Toast.makeText(
                        context,
                        context.getString(R.string.photo_processing_error),
                        Toast.LENGTH_SHORT
                    ).show()
                }
            }
        } else {
            file?.delete()
            pendingCameraFile = null
            pendingCameraUri = null
        }
    }

    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = titleOverride ?: stringResource(R.string.guided_photos_title, populatedCount),
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    text = stringResource(R.string.guided_photos_subtitle),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            if (populatedCount > 0) {
                Surface(
                    color = MaterialTheme.colorScheme.primaryContainer,
                    shape = RoundedCornerShape(999.dp)
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.CheckCircle,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onPrimaryContainer,
                            modifier = Modifier.size(14.dp)
                        )
                        Text(
                            text = "$populatedCount / 6",
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onPrimaryContainer
                        )
                    }
                }
            }
        }

        LazyRow(
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            contentPadding = PaddingValues(vertical = 2.dp),
            modifier = Modifier.testTag("guided_photo_slot_row")
        ) {
            items(normalized, key = { it.slotType.slotKey }) { slot ->
                val isCover = slot.slotType == GuidedPhotoSlotType.COVER_FRONT
                val hasPhoto = !slot.photoBase64.isNullOrBlank()
                val bitmap = remember(slot.photoBase64) {
                    slot.photoBase64?.let { ImageCompressUtils.decodeBase64Bitmap(it) }
                }
                val isSlotBusy = processingSlot == slot.slotType

                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = MaterialTheme.colorScheme.surface,
                    border = BorderStroke(
                        width = if (isCover) 1.5.dp else 1.dp,
                        color = if (isCover) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant
                    ),
                    tonalElevation = if (hasPhoto) 2.dp else 0.dp,
                    modifier = Modifier
                        .width(172.dp)
                        .testTag("guided_slot_card_${slot.slotType.slotKey}")
                ) {
                    Column(
                        modifier = Modifier.padding(10.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(104.dp)
                                .clip(RoundedCornerShape(10.dp))
                                .background(MaterialTheme.colorScheme.surfaceVariant),
                            contentAlignment = Alignment.Center
                        ) {
                            if (bitmap != null) {
                                Image(
                                    bitmap = bitmap.asImageBitmap(),
                                    contentDescription = slot.slotType.label,
                                    contentScale = ContentScale.Crop,
                                    modifier = Modifier.fillMaxSize()
                                )
                            } else {
                                Column(
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    verticalArrangement = Arrangement.spacedBy(4.dp),
                                    modifier = Modifier.padding(8.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.AddPhotoAlternate,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                        modifier = Modifier.size(26.dp)
                                    )
                                    Text(
                                        text = slot.slotType.hint,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        maxLines = 2,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }

                            if (isCover) {
                                Surface(
                                    color = MaterialTheme.colorScheme.primary,
                                    shape = RoundedCornerShape(999.dp),
                                    modifier = Modifier
                                        .align(Alignment.TopStart)
                                        .padding(6.dp)
                                ) {
                                    Text(
                                        text = stringResource(R.string.guided_photos_cover_tag),
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onPrimary,
                                        fontWeight = FontWeight.Bold,
                                        modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp)
                                    )
                                }
                            }

                            if (isSlotBusy) {
                                Box(
                                    modifier = Modifier
                                        .fillMaxSize()
                                        .background(MaterialTheme.colorScheme.surface.copy(alpha = 0.72f)),
                                    contentAlignment = Alignment.Center
                                ) {
                                    CircularProgressIndicator(modifier = Modifier.size(24.dp), strokeWidth = 2.dp)
                                }
                            }
                        }

                        Text(
                            text = slot.slotType.label,
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.SemiBold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            IconButton(
                                onClick = {
                                    activeSlotTarget = slot.slotType
                                    val (uri, file) = createTempGalleryCameraUri(context)
                                    pendingCameraUri = uri
                                    pendingCameraFile = file
                                    runCatching { cameraLauncher.launch(uri) }
                                        .onFailure {
                                            file.delete()
                                            pendingCameraUri = null
                                            pendingCameraFile = null
                                            Toast.makeText(
                                                context,
                                                context.getString(R.string.camera_unavailable_error),
                                                Toast.LENGTH_SHORT
                                            ).show()
                                        }
                                },
                                modifier = Modifier.testTag("guided_slot_camera_${slot.slotType.slotKey}")
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.AddAPhoto,
                                    contentDescription = stringResource(R.string.take_photo),
                                    tint = MaterialTheme.colorScheme.primary
                                )
                            }

                            IconButton(
                                onClick = {
                                    activeSlotTarget = slot.slotType
                                    galleryLauncher.launch(
                                        PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                                    )
                                },
                                modifier = Modifier.testTag("guided_slot_gallery_${slot.slotType.slotKey}")
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Collections,
                                    contentDescription = stringResource(R.string.choose_from_gallery),
                                    tint = MaterialTheme.colorScheme.primary
                                )
                            }

                            if (hasPhoto && !isCover) {
                                IconButton(
                                    onClick = {
                                        onSlotsChange(
                                            GuidedPhotoSlotEngine.promoteSlotToCover(normalized, slot.slotType)
                                        )
                                    },
                                    modifier = Modifier.testTag("guided_slot_promote_${slot.slotType.slotKey}")
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.Star,
                                        contentDescription = stringResource(R.string.guided_photos_promote_cd),
                                        tint = MaterialTheme.colorScheme.secondary
                                    )
                                }
                            }

                            if (hasPhoto) {
                                IconButton(
                                    onClick = {
                                        onSlotsChange(
                                            GuidedPhotoSlotEngine.updateSlotPhoto(normalized, slot.slotType, null)
                                        )
                                    },
                                    modifier = Modifier.testTag("guided_slot_remove_${slot.slotType.slotKey}")
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.DeleteOutline,
                                        contentDescription = stringResource(R.string.guided_photos_remove_cd),
                                        tint = MaterialTheme.colorScheme.error
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun SwipeableListingGallery(
    listing: CarListing,
    fetchedSlots: List<ListingPhotoSlot>,
    modifier: Modifier = Modifier,
    heightDp: Int = 240
) {
    val galleryItems = remember(listing.id, listing.photoBase64, fetchedSlots) {
        GuidedPhotoSlotEngine.buildDisplayGallery(listing, fetchedSlots)
    }
    var lightboxStartIndex by remember { mutableStateOf<Int?>(null) }

    if (galleryItems.isEmpty()) {
        CarPhoto(
            imageKey = listing.imageKey,
            photoBase64 = listing.photoBase64,
            contentDescription = listing.title,
            modifier = modifier
                .fillMaxWidth()
                .height(heightDp.dp)
                .testTag("detail_fallback_illustration")
        )
        return
    }

    val pagerState = rememberPagerState(pageCount = { galleryItems.size })

    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(heightDp.dp)
                .clip(RoundedCornerShape(16.dp))
                .background(MaterialTheme.colorScheme.surfaceVariant)
        ) {
            HorizontalPager(
                state = pagerState,
                modifier = Modifier
                    .fillMaxSize()
                    .testTag("detail_photo_pager")
            ) { page ->
                val item = galleryItems[page]
                val bitmap = remember(item.photoBase64) {
                    ImageCompressUtils.decodeBase64Bitmap(item.photoBase64)
                }
                if (bitmap != null) {
                    Image(
                        bitmap = bitmap.asImageBitmap(),
                        contentDescription = "${listing.title} - ${item.label}",
                        contentScale = ContentScale.Crop,
                        modifier = Modifier
                            .fillMaxSize()
                            .clickable { lightboxStartIndex = page }
                            .testTag("detail_gallery_photo_$page")
                    )
                } else {
                    CarPhoto(
                        imageKey = listing.imageKey,
                        photoBase64 = listing.photoBase64,
                        contentDescription = listing.title,
                        modifier = Modifier.fillMaxSize()
                    )
                }
            }

            val currentItem = galleryItems.getOrNull(pagerState.currentPage)
            if (currentItem != null) {
                Surface(
                    color = MaterialTheme.colorScheme.scrim.copy(alpha = 0.72f),
                    shape = RoundedCornerShape(999.dp),
                    modifier = Modifier
                        .align(Alignment.BottomStart)
                        .padding(10.dp)
                ) {
                    Text(
                        text = "${pagerState.currentPage + 1} / ${galleryItems.size} · ${currentItem.label}",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onPrimary,
                        modifier = Modifier
                            .padding(horizontal = 10.dp, vertical = 5.dp)
                            .testTag("detail_gallery_counter_pill")
                    )
                }
            }

            Surface(
                color = MaterialTheme.colorScheme.scrim.copy(alpha = 0.65f),
                shape = CircleShape,
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .padding(10.dp)
            ) {
                IconButton(
                    onClick = { lightboxStartIndex = pagerState.currentPage },
                    modifier = Modifier.testTag("detail_gallery_fullscreen_button")
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Fullscreen,
                        contentDescription = "View full screen gallery",
                        tint = MaterialTheme.colorScheme.onPrimary
                    )
                }
            }
        }

        if (galleryItems.size > 1) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.Center,
                verticalAlignment = Alignment.CenterVertically
            ) {
                galleryItems.forEachIndexed { index, _ ->
                    val selected = index == pagerState.currentPage
                    Box(
                        modifier = Modifier
                            .padding(horizontal = 3.dp)
                            .size(width = if (selected) 18.dp else 7.dp, height = 7.dp)
                            .clip(CircleShape)
                            .background(
                                if (selected) MaterialTheme.colorScheme.primary
                                else MaterialTheme.colorScheme.outlineVariant
                            )
                    )
                }
            }
        }
    }

    val startPage = lightboxStartIndex
    if (startPage != null) {
        GalleryLightboxDialog(
            title = listing.title,
            items = galleryItems,
            initialPage = startPage,
            onDismiss = { lightboxStartIndex = null }
        )
    }
}

@Composable
private fun GalleryLightboxDialog(
    title: String,
    items: List<GalleryDisplayItem>,
    initialPage: Int,
    onDismiss: () -> Unit
) {
    val pagerState = rememberPagerState(
        initialPage = initialPage.coerceIn(0, (items.size - 1).coerceAtLeast(0)),
        pageCount = { items.size }
    )

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Surface(
            color = MaterialTheme.colorScheme.scrim,
            modifier = Modifier.fillMaxSize()
        ) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(16.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = title,
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.onPrimary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        val item = items.getOrNull(pagerState.currentPage)
                        if (item != null) {
                            Text(
                                text = "${pagerState.currentPage + 1} of ${items.size} · ${item.label}",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onPrimary.copy(alpha = 0.8f)
                            )
                        }
                    }
                    IconButton(
                        onClick = onDismiss,
                        modifier = Modifier.testTag("gallery_lightbox_close_button")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Close,
                            contentDescription = "Close gallery",
                            tint = MaterialTheme.colorScheme.onPrimary
                        )
                    }
                }

                HorizontalPager(
                    state = pagerState,
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f)
                ) { page ->
                    val photoItem = items[page]
                    val bitmap = remember(photoItem.photoBase64) {
                        ImageCompressUtils.decodeBase64Bitmap(photoItem.photoBase64)
                    }
                    Box(
                        modifier = Modifier.fillMaxSize(),
                        contentAlignment = Alignment.Center
                    ) {
                        if (bitmap != null) {
                            Image(
                                bitmap = bitmap.asImageBitmap(),
                                contentDescription = photoItem.label,
                                contentScale = ContentScale.Fit,
                                modifier = Modifier.fillMaxSize()
                            )
                        }
                    }
                }
            }
        }
    }
}
