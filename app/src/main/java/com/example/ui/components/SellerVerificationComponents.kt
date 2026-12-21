package com.example.ui.components

import android.Manifest
import android.content.ActivityNotFoundException
import android.content.pm.PackageManager
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Badge
import androidx.compose.material.icons.rounded.CameraAlt
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.ErrorOutline
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.VerifiedUser
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.core.content.FileProvider
import com.example.R
import com.example.data.model.SellerVerificationUiState
import java.io.File

@Composable
fun SellerVerifiedBadge(
    modifier: Modifier = Modifier,
    compact: Boolean = false
) {
    val badgeCd = stringResource(R.string.verified_seller_badge_cd)
    Surface(
        shape = RoundedCornerShape(50.dp),
        color = MaterialTheme.colorScheme.tertiaryContainer,
        modifier = modifier
            .semantics(mergeDescendants = true) { contentDescription = badgeCd }
            .testTag("verified_seller_badge")
    ) {
        Row(
            modifier = Modifier.padding(
                horizontal = if (compact) 7.dp else 9.dp,
                vertical = if (compact) 3.dp else 4.dp
            ),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Icon(
                imageVector = Icons.Rounded.VerifiedUser,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onTertiaryContainer,
                modifier = Modifier.size(if (compact) 13.dp else 15.dp)
            )
            Text(
                text = stringResource(R.string.verified_seller_badge),
                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                color = MaterialTheme.colorScheme.onTertiaryContainer
            )
        }
    }
}

@Composable
fun SellerVerificationPromptCard(
    isVerified: Boolean,
    onVerifyClick: () -> Unit,
    modifier: Modifier = Modifier,
    isListingContext: Boolean = false
) {
    Surface(
        shape = MaterialTheme.shapes.medium,
        color = if (isVerified) {
            MaterialTheme.colorScheme.tertiaryContainer.copy(alpha = 0.65f)
        } else {
            MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.45f)
        },
        tonalElevation = 1.dp,
        modifier = modifier
            .fillMaxWidth()
            .testTag("seller_verification_prompt_card")
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    modifier = Modifier.weight(1f),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(
                        imageVector = if (isVerified) Icons.Rounded.VerifiedUser else Icons.Rounded.Badge,
                        contentDescription = null,
                        tint = if (isVerified) {
                            MaterialTheme.colorScheme.tertiary
                        } else {
                            MaterialTheme.colorScheme.primary
                        },
                        modifier = Modifier.size(22.dp)
                    )
                    Text(
                        text = when {
                            isVerified -> stringResource(R.string.seller_verify_verified_title)
                            isListingContext -> stringResource(R.string.seller_verify_listing_prompt_title)
                            else -> stringResource(R.string.seller_verify_title)
                        },
                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                        color = MaterialTheme.colorScheme.onSurface
                    )
                }
                if (isVerified) {
                    SellerVerifiedBadge(compact = true)
                }
            }

            Text(
                text = when {
                    isVerified -> stringResource(R.string.seller_verify_verified_subtitle)
                    isListingContext -> stringResource(R.string.seller_verify_listing_prompt_body)
                    else -> stringResource(R.string.seller_verify_unverified_subtitle)
                },
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

            if (!isVerified) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    if (isListingContext) {
                        FilledTonalButton(
                            onClick = onVerifyClick,
                            modifier = Modifier
                                .weight(1f)
                                .height(48.dp)
                                .testTag("verify_seller_camera_button")
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.CameraAlt,
                                contentDescription = null,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(Modifier.width(8.dp))
                            Text(stringResource(R.string.seller_verify_cta))
                        }
                    } else {
                        Button(
                            onClick = onVerifyClick,
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(48.dp)
                                .testTag("verify_seller_camera_button")
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.CameraAlt,
                                contentDescription = null,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(Modifier.width(8.dp))
                            Text(stringResource(R.string.seller_verify_cta))
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun DriverLicenseVerificationDialog(
    verificationState: SellerVerificationUiState,
    onCaptureUri: (Uri, File?) -> Unit,
    onReset: () -> Unit,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    var pendingFilePath by rememberSaveable { mutableStateOf<String?>(null) }
    var localCameraError by remember { mutableStateOf<String?>(null) }

    val takeLicensePictureLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.TakePicture()
    ) { success ->
        val path = pendingFilePath
        pendingFilePath = null
        val file = path?.let { File(it) }
        if (success && file != null && file.exists()) {
            val uri = FileProvider.getUriForFile(
                context,
                "${context.packageName}.fileprovider",
                file
            )
            localCameraError = null
            onCaptureUri(uri, file)
        } else {
            file?.delete()
        }
    }

    fun launchCameraCapture() {
        localCameraError = null
        onReset()
        try {
            val (tempFile, tempUri) = ImageCompressUtils.createCameraPhotoTarget(context)
            pendingFilePath = tempFile.absolutePath
            takeLicensePictureLauncher.launch(tempUri)
        } catch (_: ActivityNotFoundException) {
            pendingFilePath = null
            localCameraError = context.getString(R.string.seller_verify_camera_unavailable)
        } catch (_: Exception) {
            pendingFilePath = null
            localCameraError = context.getString(R.string.seller_verify_camera_unavailable)
        }
    }

    val cameraPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) {
            launchCameraCapture()
        } else {
            localCameraError = context.getString(R.string.seller_verify_camera_permission_denied)
        }
    }

    val triggerCameraWithPermissionCheck: () -> Unit = {
        val hasCamera = ContextCompat.checkSelfPermission(
            context,
            Manifest.permission.CAMERA
        ) == PackageManager.PERMISSION_GRANTED
        if (hasCamera) {
            launchCameraCapture()
        } else {
            cameraPermissionLauncher.launch(Manifest.permission.CAMERA)
        }
    }

    val isInspecting = verificationState is SellerVerificationUiState.Inspecting
    val isVerified = verificationState is SellerVerificationUiState.Verified

    AlertDialog(
        onDismissRequest = {
            if (!isInspecting) {
                pendingFilePath?.let { File(it).delete() }
                pendingFilePath = null
                onDismiss()
            }
        },
        title = {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Icon(
                    imageVector = if (isVerified) Icons.Rounded.CheckCircle else Icons.Rounded.VerifiedUser,
                    contentDescription = null,
                    tint = if (isVerified) {
                        MaterialTheme.colorScheme.tertiary
                    } else {
                        MaterialTheme.colorScheme.primary
                    }
                )
                Text(stringResource(R.string.seller_verify_title))
            }
        },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                when (verificationState) {
                    is SellerVerificationUiState.Idle -> {
                        Text(
                            text = "Take a clear photo of the front of your physical driver's license on a flat, well-lit surface.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Surface(
                            shape = MaterialTheme.shapes.small,
                            color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.65f),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(
                                modifier = Modifier.padding(12.dp),
                                verticalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Text(
                                    text = "• Avoid overhead glare and blurry motion",
                                    style = MaterialTheme.typography.bodySmall
                                )
                                Text(
                                    text = "• Keep all four corners of the ID card inside the frame",
                                    style = MaterialTheme.typography.bodySmall
                                )
                                Text(
                                    text = "• Photograph the physical card (not a monitor or phone screen)",
                                    style = MaterialTheme.typography.bodySmall
                                )
                            }
                        }
                    }

                    is SellerVerificationUiState.Inspecting -> {
                        Surface(
                            shape = MaterialTheme.shapes.medium,
                            color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.45f),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("dl_verification_inspecting")
                        ) {
                            Row(
                                modifier = Modifier.padding(16.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                CircularProgressIndicator(modifier = Modifier.size(24.dp), strokeWidth = 2.5.dp)
                                Column {
                                    Text(
                                        text = stringResource(R.string.seller_verify_inspecting),
                                        style = MaterialTheme.typography.titleSmall
                                    )
                                    Text(
                                        text = "Checking ID authenticity in memory without saving the photo…",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                        }
                    }

                    is SellerVerificationUiState.Verified -> {
                        Surface(
                            shape = MaterialTheme.shapes.medium,
                            color = MaterialTheme.colorScheme.tertiaryContainer,
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("dl_verification_success")
                        ) {
                            Column(
                                modifier = Modifier.padding(14.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.CheckCircle,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.onTertiaryContainer
                                    )
                                    Text(
                                        text = stringResource(R.string.seller_verify_success_title),
                                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                        color = MaterialTheme.colorScheme.onTertiaryContainer
                                    )
                                }
                                Text(
                                    text = stringResource(R.string.seller_verify_success_body),
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onTertiaryContainer
                                )
                                SellerVerifiedBadge()
                            }
                        }
                    }

                    is SellerVerificationUiState.Rejected -> {
                        Surface(
                            shape = MaterialTheme.shapes.medium,
                            color = MaterialTheme.colorScheme.errorContainer,
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("dl_verification_rejected")
                        ) {
                            Row(
                                modifier = Modifier.padding(12.dp),
                                verticalAlignment = Alignment.Top,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.ErrorOutline,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.error
                                )
                                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                    Text(
                                        text = "ID Check Needs Another Photo",
                                        style = MaterialTheme.typography.titleSmall,
                                        color = MaterialTheme.colorScheme.error
                                    )
                                    Text(
                                        text = verificationState.reason,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurface
                                    )
                                }
                            }
                        }
                    }

                    is SellerVerificationUiState.Error -> {
                        Surface(
                            shape = MaterialTheme.shapes.medium,
                            color = MaterialTheme.colorScheme.errorContainer,
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("dl_verification_error")
                        ) {
                            Row(
                                modifier = Modifier.padding(12.dp),
                                verticalAlignment = Alignment.Top,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.ErrorOutline,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.error
                                )
                                Text(
                                    text = verificationState.message,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.error
                                )
                            }
                        }
                    }
                }

                if (localCameraError != null) {
                    Surface(
                        shape = MaterialTheme.shapes.small,
                        color = MaterialTheme.colorScheme.errorContainer,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = localCameraError.orEmpty(),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.error,
                            modifier = Modifier.padding(10.dp)
                        )
                    }
                }

                Surface(
                    shape = MaterialTheme.shapes.small,
                    color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(10.dp),
                        verticalAlignment = Alignment.Top,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Lock,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(16.dp)
                        )
                        Text(
                            text = stringResource(R.string.seller_verify_privacy_note),
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        },
        confirmButton = {
            if (isVerified) {
                Button(
                    onClick = onDismiss,
                    modifier = Modifier.testTag("dl_verify_done_button")
                ) {
                    Text("Done")
                }
            } else {
                Button(
                    onClick = triggerCameraWithPermissionCheck,
                    enabled = !isInspecting,
                    modifier = Modifier.testTag("dl_verify_take_photo_button")
                ) {
                    Icon(
                        imageVector = Icons.Rounded.CameraAlt,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(Modifier.width(6.dp))
                    Text(
                        stringResource(
                            if (verificationState is SellerVerificationUiState.Idle) {
                                R.string.seller_verify_take_photo
                            } else {
                                R.string.seller_verify_retake_photo
                            }
                        )
                    )
                }
            }
        },
        dismissButton = {
            if (!isInspecting && !isVerified) {
                OutlinedButton(
                    onClick = {
                        pendingFilePath?.let { File(it).delete() }
                        pendingFilePath = null
                        onDismiss()
                    },
                    modifier = Modifier.testTag("dl_verify_cancel_button")
                ) {
                    Text("Cancel")
                }
            }
        }
    )
}
