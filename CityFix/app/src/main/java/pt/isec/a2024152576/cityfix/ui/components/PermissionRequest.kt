package pt.isec.a2024152576.cityfix.ui.components

import android.Manifest
import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.provider.Settings
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.MyLocation
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.core.app.ActivityCompat
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.LifecycleResumeEffect
import pt.isec.a2024152576.cityfix.R

private fun isGranted(context: Context, permission: String): Boolean =
    ContextCompat.checkSelfPermission(context, permission) == PackageManager.PERMISSION_GRANTED

private fun missingPermissions(context: Context): List<String> {
    val needed = mutableListOf(Manifest.permission.ACCESS_FINE_LOCATION, Manifest.permission.ACCESS_COARSE_LOCATION)
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
        needed.add(Manifest.permission.POST_NOTIFICATIONS)
    }
    return needed.filter { !isGranted(context, it) }
}

private fun findActivity(context: Context): Activity? {
    var current = context
    while (current is ContextWrapper) {
        if (current is Activity) return current
        current = current.baseContext
    }
    return null
}

@Composable
fun PermissionDialog(
    text: String,
    confirmText: String,
    onConfirm: () -> Unit,
    dismissText: String,
    onDismiss: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        icon = {
            Box(
                modifier = Modifier
                    .size(48.dp)
                    .background(MaterialTheme.colorScheme.primaryContainer, CircleShape),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Default.MyLocation,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary
                )
            }
        },
        title = { Text(stringResource(R.string.perm_title)) },
        text = { Text(text) },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text(dismissText) }
        },
        confirmButton = {
            Button(onClick = onConfirm) { Text(confirmText) }
        }
    )
}

@Composable
fun NotificationPermissionRequest() {
    val launcher = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { }
    val context = LocalContext.current

    LaunchedEffect(Unit) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
            !isGranted(context, Manifest.permission.POST_NOTIFICATIONS)
        ) {
            launcher.launch(Manifest.permission.POST_NOTIFICATIONS)
        }
    }
}

@Composable
fun OperatorPermissions(onLocationGranted: () -> Unit) {
    val context = LocalContext.current
    val activity = findActivity(context)
    val preferences = remember { context.getSharedPreferences("permissions", Context.MODE_PRIVATE) }

    var showRationale by rememberSaveable { mutableStateOf(missingPermissions(context).isNotEmpty()) }
    var showSettings by rememberSaveable { mutableStateOf(false) }
    var showBackground by rememberSaveable { mutableStateOf(false) }

    fun askBackground() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q &&
            !isGranted(context, Manifest.permission.ACCESS_BACKGROUND_LOCATION) &&
            !preferences.getBoolean("background_asked", false)
        ) {
            showBackground = true
        }
    }

    val permissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestMultiplePermissions()
    ) {
        if (isGranted(context, Manifest.permission.ACCESS_FINE_LOCATION)) {
            onLocationGranted()
            askBackground()
        } else if (activity != null &&
            ActivityCompat.shouldShowRequestPermissionRationale(activity, Manifest.permission.ACCESS_FINE_LOCATION)
        ) {
            showRationale = true
        } else {
            showSettings = true
        }
    }

    val backgroundLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { }

    LifecycleResumeEffect(Unit) {
        if (isGranted(context, Manifest.permission.ACCESS_FINE_LOCATION)) {
            onLocationGranted()
            if (!showRationale && !showSettings) askBackground()
        }
        onPauseOrDispose { }
    }

    if (showRationale) {
        PermissionDialog(
            text = stringResource(R.string.perm_location_text),
            confirmText = stringResource(R.string.perm_continue),
            onConfirm = {
                showRationale = false
                permissionLauncher.launch(missingPermissions(context).toTypedArray())
            },
            dismissText = stringResource(R.string.perm_not_now),
            onDismiss = { showRationale = false }
        )
    }

    if (showSettings) {
        PermissionDialog(
            text = stringResource(R.string.perm_denied_text),
            confirmText = stringResource(R.string.perm_open_settings),
            onConfirm = {
                showSettings = false
                val intent = Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS).apply {
                    data = Uri.fromParts("package", context.packageName, null)
                }
                context.startActivity(intent)
            },
            dismissText = stringResource(R.string.perm_not_now),
            onDismiss = { showSettings = false }
        )
    }

    if (showBackground) {
        PermissionDialog(
            text = stringResource(R.string.perm_background_text),
            confirmText = stringResource(R.string.perm_continue),
            onConfirm = {
                showBackground = false
                preferences.edit().putBoolean("background_asked", true).apply()
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                    backgroundLauncher.launch(Manifest.permission.ACCESS_BACKGROUND_LOCATION)
                }
            },
            dismissText = stringResource(R.string.perm_not_now),
            onDismiss = {
                showBackground = false
                preferences.edit().putBoolean("background_asked", true).apply()
            }
        )
    }
}
