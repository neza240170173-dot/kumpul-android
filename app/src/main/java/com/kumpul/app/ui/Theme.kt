package com.kumpul.app.ui

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp
import com.kumpul.app.R

// Palet pink dusty + abu-abu (sama seperti versi Flutter v3/v4)
val Grey = Color(0xFFA9A5A7)
val GreyCard = Color(0xFFA7A7A5)
val Pink = Color(0xFFDCBCC3)
val PinkDeep = Color(0xFFE79EB5)
val Chip = Color(0xFFE0E0E0)
val Ink = Color(0xFF2E2427)
val InkSoft = Color(0xFF6B5A5F)

val Gaegu = FontFamily(Font(R.font.gaegu_bold, FontWeight.Bold))
val Slab = FontFamily(Font(R.font.alfa_slab_one, FontWeight.Normal))
val Quicksand = FontFamily(
    Font(R.font.quicksand, FontWeight.Medium),
    Font(R.font.quicksand, FontWeight.SemiBold),
    Font(R.font.quicksand, FontWeight.Bold),
    Font(R.font.quicksand, FontWeight.ExtraBold),
)

/** Tulisan tangan untuk judul besar. */
fun display(size: Number, color: Color = Ink) = TextStyle(
    fontFamily = Gaegu,
    fontWeight = FontWeight.Bold,
    fontSize = size.toFloat().sp,
    lineHeight = (size.toFloat() * 1.05f).sp,
    color = color,
)

/** Slab tebal untuk judul. */
fun slab(size: Number, color: Color = Ink, spacing: Float = 0f) = TextStyle(
    fontFamily = Slab,
    fontSize = size.toFloat().sp,
    color = color,
    letterSpacing = spacing.sp,
)

/** Teks isi. */
fun body(size: Number, weight: FontWeight = FontWeight.Bold, color: Color = Ink) = TextStyle(
    fontFamily = Quicksand,
    fontWeight = weight,
    fontSize = size.toFloat().sp,
    color = color,
)

@Composable
fun KumpulTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = lightColorScheme(
            primary = Ink,
            onPrimary = Color.White,
            background = Grey,
            surface = Pink,
            onSurface = Ink,
        ),
        content = content,
    )
}
