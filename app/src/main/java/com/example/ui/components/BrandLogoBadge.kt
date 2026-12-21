package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.ui.theme.BrandDeepSlate

/**
 * Reusable Demon Challengers brand emblem badge framed in the app's
 * Modern Emerald & Slate light-only identity.
 */
@Composable
fun BrandLogoBadge(
    modifier: Modifier = Modifier,
    size: Dp = 36.dp,
    cornerRadius: Dp = 10.dp,
    contentDescription: String = "Demon Challengers logo",
    testTag: String? = null
) {
    val badgeModifier = modifier
        .size(size)
        .let { if (testTag != null) it.testTag(testTag) else it }
    Surface(
        shape = RoundedCornerShape(cornerRadius),
        color = BrandDeepSlate,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.55f)),
        modifier = badgeModifier
    ) {
        Image(
            painter = painterResource(id = R.drawable.img_demon_challenger_logo),
            contentDescription = contentDescription,
            contentScale = ContentScale.Crop,
            modifier = Modifier.fillMaxSize()
        )
    }
}
