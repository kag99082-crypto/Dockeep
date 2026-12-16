package com.app.dockeep.ui.components

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import com.app.dockeep.R

@Composable
fun TelegramBackground(
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit,
) {
    val isDark = isSystemInDarkTheme()

    Box(modifier = modifier.fillMaxSize()) {
        // عکس doodle تلگرام
        Image(
            painter = painterResource(id = R.drawable.tg_bg),
            contentDescription = null,
            contentScale = ContentScale.Crop,
            modifier = Modifier.fillMaxSize(),
            alpha = if (isDark) 1f else 0.35f,
        )

        // لایه نیمه‌شفاف برای خوانایی متن روی عکس
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    if (isDark) Color.Black.copy(alpha = 0.15f)
                    else Color.White.copy(alpha = 0.35f)
                )
        )

        content()
    }
}
