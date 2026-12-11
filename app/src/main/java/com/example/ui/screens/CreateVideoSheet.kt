package com.example.ui.screens

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.CloudUpload
import androidx.compose.material.icons.rounded.Movie
import androidx.compose.material.icons.rounded.VideoFile
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.CuratedCatalog
import com.example.data.VideoCategory
import com.example.ui.components.VideoThumbnailImage
import com.example.ui.theme.PulseCrimson

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CreateVideoSheet(
    onDismiss: () -> Unit,
    onPublish: (
        title: String,
        description: String,
        category: VideoCategory,
        videoUrl: String,
        thumbnailKey: String,
        durationSec: Long,
        shortForm: Boolean,
        visibility: String
    ) -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

    var title by remember { mutableStateOf("") }
    var description by remember { mutableStateOf("") }
    var selectedCategory by remember { mutableStateOf(VideoCategory.CINEMA) }
    var selectedStreamUrl by remember { mutableStateOf(CuratedCatalog.studioSampleStreams.first().second) }
    var selectedStreamLabel by remember { mutableStateOf(CuratedCatalog.studioSampleStreams.first().first) }
    var selectedThumbKey by remember { mutableStateOf("cinema") }
    var shortForm by remember { mutableStateOf(false) }
    var visibility by remember { mutableStateOf("PUBLIC") }
    var isPublishing by remember { mutableStateOf(false) }

    // Zero-permission Android Photo Picker for device video selection (Play Policy compliant)
    val pickVideoLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) {
            selectedStreamUrl = uri.toString()
            selectedStreamLabel = "Device video selected"
        }
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = MaterialTheme.colorScheme.surface
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp)
                .padding(bottom = 32.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Icon(
                    imageVector = Icons.Rounded.CloudUpload,
                    contentDescription = null,
                    tint = PulseCrimson,
                    modifier = Modifier.size(26.dp)
                )
                Column {
                    Text(
                        text = "Creator Studio",
                        style = MaterialTheme.typography.headlineMedium,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Text(
                        text = "Publish a Video or vertical Short to StreamPulse",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            // Video Source Picker
            Surface(
                color = MaterialTheme.colorScheme.surfaceContainer,
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Text(
                        text = "Video Source",
                        style = MaterialTheme.typography.titleSmall,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    OutlinedButton(
                        onClick = {
                            pickVideoLauncher.launch(
                                PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.VideoOnly)
                            )
                        },
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("pick_device_video_button")
                    ) {
                        Icon(Icons.Rounded.VideoFile, contentDescription = null, tint = PulseCrimson)
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("Pick Video from Device (Photo Picker)")
                    }

                    Text(
                        text = "Or use an HD studio stream:",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        items(CuratedCatalog.studioSampleStreams) { (label, url) ->
                            val selected = selectedStreamUrl == url
                            FilterChip(
                                selected = selected,
                                onClick = {
                                    selectedStreamUrl = url
                                    selectedStreamLabel = label
                                },
                                label = { Text(label.substringBefore(" (")) },
                                leadingIcon = if (selected) {
                                    { Icon(Icons.Rounded.Movie, contentDescription = null, modifier = Modifier.size(16.dp)) }
                                } else null,
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = PulseCrimson,
                                    selectedLabelColor = Color.White,
                                    selectedLeadingIconColor = Color.White
                                )
                            )
                        }
                    }

                    OutlinedTextField(
                        value = selectedStreamUrl,
                        onValueChange = { if (it.length <= 1000) selectedStreamUrl = it },
                        label = { Text("Direct Stream URL or Media URI") },
                        supportingText = { Text(selectedStreamLabel) },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            }

            OutlinedTextField(
                value = title,
                onValueChange = { if (it.length <= 120) title = it },
                label = { Text("Video Title *") },
                placeholder = { Text("e.g., Sunset Timelapse in 4K") },
                singleLine = true,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("create_video_title_input")
            )

            OutlinedTextField(
                value = description,
                onValueChange = { if (it.length <= 1500) description = it },
                label = { Text("Description") },
                placeholder = { Text("Tell viewers about your video...") },
                maxLines = 3,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("create_video_description_input")
            )

            // Format Toggle (Short vs Full Video)
            Surface(
                color = MaterialTheme.colorScheme.surfaceContainer,
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 14.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Publish as Vertical Short",
                            style = MaterialTheme.typography.titleSmall,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Text(
                            text = "Appears in the swipeable Shorts feed",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Switch(
                        checked = shortForm,
                        onCheckedChange = { shortForm = it },
                        colors = SwitchDefaults.colors(checkedTrackColor = PulseCrimson),
                        modifier = Modifier.testTag("create_video_short_switch")
                    )
                }
            }

            // Category chips
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text(
                    text = "Category",
                    style = MaterialTheme.typography.titleSmall,
                    color = MaterialTheme.colorScheme.onSurface
                )
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(VideoCategory.publishable) { cat ->
                        val selected = cat == selectedCategory
                        FilterChip(
                            selected = selected,
                            onClick = { selectedCategory = cat },
                            label = { Text(cat.label) },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = PulseCrimson,
                                selectedLabelColor = Color.White
                            )
                        )
                    }
                }
            }

            // Cover Thumbnail Artwork selector
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = "Cover Thumbnail Style",
                    style = MaterialTheme.typography.titleSmall,
                    color = MaterialTheme.colorScheme.onSurface
                )
                LazyRow(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    items(
                        listOf(
                            "cinema" to "Alpine",
                            "tech" to "Studio",
                            "music" to "Synth",
                            "hero" to "Prism"
                        )
                    ) { (key, label) ->
                        val selected = selectedThumbKey == key
                        Box(
                            modifier = Modifier
                                .width(116.dp)
                                .aspectRatio(16f / 9f)
                                .clip(RoundedCornerShape(10.dp))
                                .then(
                                    if (selected) Modifier.border(2.5.dp, PulseCrimson, RoundedCornerShape(10.dp))
                                    else Modifier
                                )
                                .clickable { selectedThumbKey = key }
                        ) {
                            VideoThumbnailImage(
                                thumbnailKey = key,
                                contentDescription = label,
                                modifier = Modifier.fillMaxSize()
                            )
                            Box(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .background(Color.Black.copy(alpha = 0.25f))
                            )
                            if (selected) {
                                Icon(
                                    imageVector = Icons.Rounded.Check,
                                    contentDescription = "Selected",
                                    tint = Color.White,
                                    modifier = Modifier
                                        .align(Alignment.TopEnd)
                                        .padding(6.dp)
                                        .size(18.dp)
                                )
                            }
                            Text(
                                text = label,
                                style = MaterialTheme.typography.labelSmall,
                                color = Color.White,
                                fontWeight = FontWeight.Bold,
                                modifier = Modifier
                                    .align(Alignment.BottomStart)
                                    .padding(6.dp)
                            )
                        }
                    }
                }
            }

            // Visibility Selector
            Row(
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Visibility:",
                    style = MaterialTheme.typography.titleSmall,
                    color = MaterialTheme.colorScheme.onSurface
                )
                listOf("PUBLIC", "UNLISTED").forEach { vis ->
                    val selected = visibility == vis
                    FilterChip(
                        selected = selected,
                        onClick = { visibility = vis },
                        label = { Text(if (vis == "PUBLIC") "Public" else "Unlisted") },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = PulseCrimson,
                            selectedLabelColor = Color.White
                        )
                    )
                }
            }

            Button(
                onClick = {
                    if (title.trim().length >= 2 && selectedStreamUrl.trim().length >= 5) {
                        isPublishing = true
                        onPublish(
                            title.trim(),
                            description.trim(),
                            selectedCategory,
                            selectedStreamUrl.trim(),
                            selectedThumbKey,
                            if (shortForm) 15L else 185L,
                            shortForm,
                            visibility
                        )
                    }
                },
                enabled = !isPublishing && title.trim().length >= 2 && selectedStreamUrl.trim().length >= 5,
                shape = RoundedCornerShape(14.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = PulseCrimson,
                    contentColor = Color.White
                ),
                contentPadding = PaddingValues(vertical = 15.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("publish_video_submit_button")
            ) {
                Text(
                    text = if (isPublishing) "Publishing..." else "Publish to StreamPulse",
                    style = MaterialTheme.typography.labelLarge
                )
            }
        }
    }
}
