package com.kumpul.app.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.kumpul.app.R
import com.kumpul.app.ServerController
import com.kumpul.app.data.Message

@Composable
fun ChatView(ctl: ServerController, names: Map<String, String>, myId: String?) {
    val messages by ctl.messages.collectAsStateWithLifecycle()
    val sending by ctl.sending.collectAsStateWithLifecycle()
    var text by remember { mutableStateOf("") }
    var actionFor by remember { mutableStateOf<Message?>(null) }
    var editing by remember { mutableStateOf<Message?>(null) }
    var deleting by remember { mutableStateOf<Message?>(null) }

    val send = { ctl.send(text) { text = "" } }

    Column(Modifier.fillMaxSize().padding(top = 14.dp)) {
        BoxWithConstraints(Modifier.weight(1f).fillMaxWidth()) {
            val maxBubble = maxWidth * 0.7f
            if (messages.isEmpty()) {
                StateMessage(
                    emoji = "💬",
                    title = stringResource(R.string.chat_empty_title),
                    subtitle = stringResource(R.string.chat_empty_sub),
                )
            } else {
                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    reverseLayout = true, // terbaru di bawah
                    contentPadding = PaddingValues(vertical = 8.dp),
                ) {
                    items(messages, key = { it.id }) { m ->
                        Bubble(
                            m = m,
                            mine = m.userId == myId,
                            name = names[m.userId] ?: stringResource(R.string.member),
                            maxWidth = maxBubble,
                            onLongPress = { actionFor = m },
                        )
                    }
                }
            }
        }

        // ---- kolom input
        Row(
            Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .imePadding()
                .padding(start = 14.dp, top = 6.dp, end = 14.dp, bottom = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            PillField(
                value = text,
                onValueChange = { text = it },
                placeholder = stringResource(R.string.chat_hint),
                modifier = Modifier.weight(1f),
                singleLine = false,
                maxLines = 4,
            )
            Spacer(Modifier.width(8.dp))
            Box(
                Modifier
                    .size(48.dp)
                    .clip(CircleShape)
                    .background(Ink)
                    .clickable(enabled = !sending) { send() },
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    Icons.AutoMirrored.Filled.Send,
                    contentDescription = stringResource(R.string.chat_send),
                    tint = Color.White,
                    modifier = Modifier.size(20.dp),
                )
            }
        }
    }

    // ---- ubah / hapus pesan (Update + Delete dengan konfirmasi)
    actionFor?.let { m ->
        MessageActionsDialog(
            onEdit = {
                actionFor = null
                editing = m
            },
            onDelete = {
                actionFor = null
                deleting = m
            },
            onDismiss = { actionFor = null },
        )
    }
    editing?.let { m ->
        AskDialog(
            title = stringResource(R.string.edit_message_title),
            hint = stringResource(R.string.chat_hint),
            onDismiss = { editing = null },
            initial = m.content,
            validate = ::vMessage,
        ) {
            editing = null
            ctl.edit(m, it)
        }
    }
    deleting?.let { m ->
        ConfirmDialog(
            title = stringResource(R.string.delete_message_title),
            confirmLabel = stringResource(R.string.common_delete),
            onDismiss = { deleting = null },
            message = m.content,
        ) {
            deleting = null
            ctl.delete(m)
        }
    }
}

@Composable
private fun Bubble(m: Message, mine: Boolean, name: String, maxWidth: Dp, onLongPress: () -> Unit) {
    val fg = if (mine) Color.White else Ink
    val shape = RoundedCornerShape(
        topStart = 20.dp,
        topEnd = 20.dp,
        bottomStart = if (mine) 20.dp else 5.dp,
        bottomEnd = if (mine) 5.dp else 20.dp,
    )
    Row(
        Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 4.dp),
        horizontalArrangement = if (mine) Arrangement.End else Arrangement.Start,
        verticalAlignment = Alignment.Bottom,
    ) {
        if (!mine) {
            PastelAvatar(name, 32.dp)
            Spacer(Modifier.width(8.dp))
        }
        Column(
            Modifier
                .widthIn(max = maxWidth)
                .clip(shape)
                .background(if (mine) Ink else Chip)
                .pointerInput(m.id, mine) {
                    if (mine) detectTapGestures(onLongPress = { onLongPress() })
                }
                .padding(horizontal = 14.dp, vertical = 9.dp),
        ) {
            if (!mine) {
                Text(
                    name,
                    style = body(12, FontWeight.ExtraBold, Color(0xFF9A5C70)),
                    modifier = Modifier.padding(bottom = 3.dp),
                )
            }
            Text(m.content, style = body(14, FontWeight.SemiBold, fg))
            Text(
                formatTime(m.createdAt),
                style = body(10, FontWeight.SemiBold, if (mine) Color.White.copy(alpha = 0.6f) else InkSoft),
                modifier = Modifier.align(Alignment.End).padding(top = 3.dp),
            )
        }
    }
}
