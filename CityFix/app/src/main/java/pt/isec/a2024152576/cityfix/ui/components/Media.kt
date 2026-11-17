package pt.isec.a2024152576.cityfix.ui.components

import android.Manifest
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.PhotoCamera
import androidx.compose.material.icons.filled.PhotoLibrary
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Videocam
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import coil3.compose.AsyncImage
import pt.isec.a2024152576.cityfix.R
import pt.isec.a2024152576.cityfix.model.MediaType
import pt.isec.a2024152576.cityfix.model.PickedMedia
import pt.isec.a2024152576.cityfix.utils.FileUtils
import java.io.File

private val TileSize = 80.dp
private val TileShape = RoundedCornerShape(12.dp)

@Composable
fun MediaSection(
    media: List<PickedMedia>,
    onMediaPicked: (Uri) -> Unit,
    onMediaRemoved: (PickedMedia) -> Unit,
    modifier: Modifier = Modifier
) {
    Column(modifier, verticalArrangement = Arrangement.spacedBy(8.dp)) {
        SectionLabel(R.string.media_title)
        Row(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            modifier = Modifier.horizontalScroll(rememberScrollState())
        ) {
            AddMediaTile(onMediaPicked)
            media.forEach { item ->
                MediaTile(item, onRemove = { onMediaRemoved(item) })
            }
        }
        Text(
            stringResource(R.string.media_required),
            style = MaterialTheme.typography.bodySmall,
            color = if (media.isEmpty()) MaterialTheme.colorScheme.onSurfaceVariant else MaterialTheme.colorScheme.primary
        )
    }
}

@Composable
fun AddMediaTile(onMediaPicked: (Uri) -> Unit) {
    val context = LocalContext.current
    val focusManager = LocalFocusManager.current
    var menuOpen by rememberSaveable { mutableStateOf(false) }
    var captureUri by rememberSaveable { mutableStateOf<Uri?>(null) }
    var captureVideo by rememberSaveable { mutableStateOf(false) }

    val gallery = rememberLauncherForActivityResult(ActivityResultContracts.PickMultipleVisualMedia(5)) { uris ->
        uris.forEach(onMediaPicked)
    }
    val onCaptured: (Boolean) -> Unit = { success -> if (success) captureUri?.let(onMediaPicked) }
    val photoCamera = rememberLauncherForActivityResult(ActivityResultContracts.TakePicture(), onCaptured)
    val videoCamera = rememberLauncherForActivityResult(ActivityResultContracts.CaptureVideo(), onCaptured)
    val cameraPermission = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
        if (granted) {
            val uri = FileUtils.captureUri(context, if (captureVideo) "mp4" else "jpg")
            captureUri = uri
            if (captureVideo) videoCamera.launch(uri) else photoCamera.launch(uri)
        }
    }

    Box {
        Surface(
            onClick = {
                focusManager.clearFocus()
                menuOpen = true
            },
            shape = TileShape,
            color = MaterialTheme.colorScheme.background,
            contentColor = MaterialTheme.colorScheme.primary,
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
            modifier = Modifier.size(TileSize)
        ) {
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center
            ) {
                Icon(Icons.Default.PhotoCamera, contentDescription = null)
                Text(stringResource(R.string.media_add), style = MaterialTheme.typography.labelMedium)
            }
        }
        DropdownMenu(expanded = menuOpen, onDismissRequest = { menuOpen = false }) {
            MediaMenuItem(Icons.Default.PhotoLibrary, R.string.media_gallery) {
                menuOpen = false
                gallery.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageAndVideo))
            }
            MediaMenuItem(Icons.Default.PhotoCamera, R.string.media_photo) {
                menuOpen = false
                captureVideo = false
                cameraPermission.launch(Manifest.permission.CAMERA)
            }
            MediaMenuItem(Icons.Default.Videocam, R.string.media_video) {
                menuOpen = false
                captureVideo = true
                cameraPermission.launch(Manifest.permission.CAMERA)
            }
        }
    }
}

@Composable
private fun MediaMenuItem(icon: ImageVector, label: Int, onClick: () -> Unit) {
    DropdownMenuItem(
        text = { Text(stringResource(label)) },
        leadingIcon = { Icon(icon, contentDescription = null) },
        onClick = onClick
    )
}

@Composable
private fun MediaTile(item: PickedMedia, onRemove: () -> Unit) {
    val isVideo = item.type == MediaType.VIDEO
    Box(Modifier.size(TileSize)) {
        AsyncImage(
            model = File(item.thumbPath),
            contentDescription = stringResource(
                if (isVideo) R.string.media_video_description else R.string.media_image_description
            ),
            contentScale = ContentScale.Crop,
            modifier = Modifier
                .size(TileSize)
                .clip(TileShape)
                .background(MaterialTheme.colorScheme.surfaceVariant)
        )
        if (isVideo) {
            Icon(
                Icons.Default.PlayArrow,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onPrimary,
                modifier = Modifier
                    .align(Alignment.Center)
                    .size(32.dp)
                    .background(MaterialTheme.colorScheme.primary.copy(alpha = 0.7f), CircleShape)
            )
        }
        IconButton(onClick = onRemove, modifier = Modifier.align(Alignment.TopEnd).size(32.dp)) {
            Icon(
                Icons.Default.Close,
                contentDescription = stringResource(R.string.media_remove),
                tint = MaterialTheme.colorScheme.onPrimary,
                modifier = Modifier
                    .size(20.dp)
                    .background(MaterialTheme.colorScheme.onSurface.copy(alpha = 0.6f), CircleShape)
            )
        }
    }
}
