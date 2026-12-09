package com.kumpul.app.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TextField
import androidx.compose.material3.TextFieldDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.kumpul.app.R
import java.time.OffsetDateTime
import java.time.ZoneId
import java.time.format.DateTimeFormatter

val ErrorRed = Color(0xFFB3261E)

private val pastels = listOf(
    Color(0xFFE79EB5), Color(0xFFF3C6D0), Color(0xFFC9B6E4), Color(0xFFB5D6E6), Color(0xFFF5D6A0),
)

fun pastelFor(s: String): Color = pastels[(s.hashCode() and 0x7fffffff) % pastels.size]

@Composable
fun PastelAvatar(text: String, size: Dp, modifier: Modifier = Modifier) {
    val letter = text.firstOrNull()?.uppercase() ?: "?"
    Box(
        modifier.size(size).clip(CircleShape).background(pastelFor(text)),
        contentAlignment = Alignment.Center,
    ) {
        Text(letter, style = slab(size.value * 0.42f))
    }
}

@Composable
fun Pill(label: String, selected: Boolean = false, onClick: () -> Unit) {
    Box(
        Modifier
            .clip(RoundedCornerShape(30.dp))
            .background(if (selected) Ink else Chip)
            .clickable(onClick = onClick)
            .padding(horizontal = 18.dp, vertical = 9.dp),
        contentAlignment = Alignment.Center,
    ) {
        Text(label, style = body(13, color = if (selected) Color.White else Ink))
    }
}

/** Panel pink dengan sudut atas melengkung. */
@Composable
fun PinkPanel(modifier: Modifier = Modifier, content: @Composable BoxScope.() -> Unit) {
    val shape = RoundedCornerShape(topStart = 56.dp, topEnd = 56.dp)
    Box(
        modifier
            .fillMaxWidth()
            .shadow(12.dp, shape)
            .clip(shape)
            .background(Pink),
        content = content,
    )
}

/** Kolom input bentuk pil. errorText != null menampilkan pesan validasi di bawahnya. */
@Composable
fun PillField(
    value: String,
    onValueChange: (String) -> Unit,
    placeholder: String,
    modifier: Modifier = Modifier,
    leading: ImageVector? = null,
    password: Boolean = false,
    keyboardType: KeyboardType = KeyboardType.Text,
    imeAction: ImeAction = ImeAction.Default,
    onAction: (() -> Unit)? = null,
    singleLine: Boolean = true,
    maxLines: Int = 1,
    errorText: String? = null,
) {
    TextField(
        value = value,
        onValueChange = onValueChange,
        modifier = modifier,
        placeholder = { Text(placeholder, style = body(14, FontWeight.SemiBold, InkSoft)) },
        leadingIcon = if (leading != null) {
            { Icon(leading, contentDescription = null, tint = InkSoft, modifier = Modifier.size(20.dp)) }
        } else null,
        supportingText = if (errorText != null) {
            { Text(errorText, style = body(11, FontWeight.SemiBold, ErrorRed)) }
        } else null,
        isError = errorText != null,
        textStyle = body(14),
        singleLine = singleLine,
        maxLines = maxLines,
        visualTransformation = if (password) PasswordVisualTransformation() else VisualTransformation.None,
        keyboardOptions = KeyboardOptions(keyboardType = keyboardType, imeAction = imeAction),
        keyboardActions = KeyboardActions(
            onDone = { onAction?.invoke() },
            onSend = { onAction?.invoke() },
            onGo = { onAction?.invoke() },
        ),
        shape = RoundedCornerShape(30.dp),
        colors = TextFieldDefaults.colors(
            focusedContainerColor = Chip,
            unfocusedContainerColor = Chip,
            disabledContainerColor = Chip,
            errorContainerColor = Chip,
            focusedIndicatorColor = Color.Transparent,
            unfocusedIndicatorColor = Color.Transparent,
            disabledIndicatorColor = Color.Transparent,
            errorIndicatorColor = Color.Transparent,
            cursorColor = Ink,
            errorCursorColor = Ink,
            focusedTextColor = Ink,
            unfocusedTextColor = Ink,
            errorTextColor = Ink,
        ),
    )
}

// ---- aturan validasi (mengembalikan id string error, atau null kalau valid)
fun vServerName(s: String): Int? = if (s.isBlank() || s.length > 50) R.string.err_server_name else null
fun vJoinCode(s: String): Int? = if (s.trim().length != 6) R.string.err_code_length else null
fun vChannel(s: String): Int? = if (s.isBlank() || s.length > 40) R.string.err_channel_name else null
fun vMessage(s: String): Int? = if (s.isBlank() || s.length > 2000) R.string.err_message else null

/** Dialog satu kolom isian dengan validasi. */
@Composable
fun AskDialog(
    title: String,
    hint: String,
    onDismiss: () -> Unit,
    initial: String = "",
    validate: (String) -> Int? = { null },
    onConfirm: (String) -> Unit,
) {
    var text by remember { mutableStateOf(initial) }
    var error by remember { mutableStateOf<Int?>(null) }
    val submit = {
        val v = text.trim()
        val err = validate(v)
        if (err != null) error = err else onConfirm(v)
    }
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = Pink,
        shape = RoundedCornerShape(28.dp),
        title = { Text(title, style = slab(20)) },
        text = {
            PillField(
                value = text,
                onValueChange = {
                    text = it
                    error = null
                },
                placeholder = hint,
                modifier = Modifier.fillMaxWidth(),
                imeAction = ImeAction.Done,
                onAction = { submit() },
                errorText = error?.let { stringResource(it) },
            )
        },
        confirmButton = {
            Button(
                onClick = { submit() },
                colors = ButtonDefaults.buttonColors(containerColor = Ink, contentColor = Color.White),
            ) { Text(stringResource(R.string.common_ok), style = body(14, color = Color.White)) }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(stringResource(R.string.common_cancel), style = body(14, color = InkSoft))
            }
        },
    )
}

/** Dialog konfirmasi (dipakai untuk hapus dan keluar). */
@Composable
fun ConfirmDialog(
    title: String,
    confirmLabel: String,
    onDismiss: () -> Unit,
    message: String? = null,
    onConfirm: () -> Unit,
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = Pink,
        shape = RoundedCornerShape(28.dp),
        title = { Text(title, style = slab(18)) },
        text = if (message != null) {
            { Text(message, style = body(14, FontWeight.SemiBold)) }
        } else null,
        confirmButton = {
            Button(
                onClick = onConfirm,
                colors = ButtonDefaults.buttonColors(containerColor = Ink, contentColor = Color.White),
            ) { Text(confirmLabel, style = body(14, color = Color.White)) }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(stringResource(R.string.common_cancel), style = body(14, color = InkSoft))
            }
        },
    )
}

/** Dialog pilihan aksi untuk pesan milik sendiri: ubah atau hapus. */
@Composable
fun MessageActionsDialog(onEdit: () -> Unit, onDelete: () -> Unit, onDismiss: () -> Unit) {
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = Pink,
        shape = RoundedCornerShape(28.dp),
        title = { Text(stringResource(R.string.msg_actions_title), style = slab(18)) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Button(
                    onClick = onEdit,
                    modifier = Modifier.fillMaxWidth(),
                    colors = ButtonDefaults.buttonColors(containerColor = Chip, contentColor = Ink),
                ) { Text(stringResource(R.string.common_edit), style = body(14)) }
                Button(
                    onClick = onDelete,
                    modifier = Modifier.fillMaxWidth(),
                    colors = ButtonDefaults.buttonColors(containerColor = ErrorRed, contentColor = Color.White),
                ) { Text(stringResource(R.string.common_delete), style = body(14, color = Color.White)) }
            }
        },
        confirmButton = {},
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(stringResource(R.string.common_cancel), style = body(14, color = InkSoft))
            }
        },
    )
}

/** Tampilan untuk keadaan kosong, tidak ditemukan, atau error (dengan tombol opsional). */
@Composable
fun StateMessage(
    emoji: String,
    title: String,
    subtitle: String,
    modifier: Modifier = Modifier,
    content: @Composable ColumnScope.() -> Unit = {},
) {
    Column(
        modifier.fillMaxSize(),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
    ) {
        Text(emoji, fontSize = 52.sp)
        Spacer(Modifier.height(10.dp))
        Text(title, style = display(30), textAlign = TextAlign.Center)
        Spacer(Modifier.height(6.dp))
        Text(subtitle, style = body(13, FontWeight.SemiBold, InkSoft), textAlign = TextAlign.Center)
        Spacer(Modifier.height(18.dp))
        content()
    }
}

private fun normalizeIso(iso: String): String {
    var s = iso.replace(' ', 'T')
    if (Regex("[+-]\\d{2}$").containsMatchIn(s)) s += ":00"
    return s
}

/** ISO timestamp dari Supabase menjadi jam lokal "HH:mm". */
fun formatTime(iso: String): String = try {
    OffsetDateTime.parse(normalizeIso(iso)).atZoneSameInstant(ZoneId.systemDefault())
        .format(DateTimeFormatter.ofPattern("HH:mm"))
} catch (_: Exception) {
    ""
}

/** ISO timestamp menjadi tanggal, misal "8 Des 2026". */
fun formatDate(iso: String): String = try {
    OffsetDateTime.parse(normalizeIso(iso)).atZoneSameInstant(ZoneId.systemDefault())
        .format(DateTimeFormatter.ofPattern("d MMM yyyy"))
} catch (_: Exception) {
    ""
}
