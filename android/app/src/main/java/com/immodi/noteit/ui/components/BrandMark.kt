package com.immodi.noteit.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.TextUnit
import com.immodi.noteit.ui.theme.Accent
import com.immodi.noteit.ui.theme.Ink
import com.immodi.noteit.ui.theme.Paper

@Composable
fun BrandMark(size: Dp, fontSize: TextUnit) {
    Box(
        modifier = Modifier
            .size(size)
            .background(Ink, RoundedCornerShape(size * 0.28f)),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text = "N",
            color = Paper,
            fontFamily = FontFamily.Serif,
            fontWeight = FontWeight.SemiBold,
            fontSize = fontSize,
        )
        Box(
            modifier = Modifier
                .align(Alignment.TopEnd)
                .padding(top = size * 0.14f, end = size * 0.14f)
                .size(size * 0.15f)
                .background(Accent, RoundedCornerShape(50)),
        )
    }
}
