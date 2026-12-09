package com.kumpul.app.ui

import android.Manifest
import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.os.Build
import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Menu
import androidx.compose.material.icons.filled.Star
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.kumpul.app.AppState
import com.kumpul.app.MainViewModel
import com.kumpul.app.Notifier
import com.kumpul.app.R
import com.kumpul.app.ServerController
import com.kumpul.app.data.Server

@Composable
fun ServerScreen(vm: MainViewModel, server: Server) {
    val context = LocalContext.current
    val ctl = remember(server.id) { ServerController(server, context.applicationContext) }
    DisposableEffect(ctl) { onDispose { ctl.close() } }

    LaunchedEffect(ctl) {
        ctl.events.collect { Toast.makeText(context, it.resolve(context), Toast.LENGTH_LONG).show() }
    }

    // ---- Integrasi fitur perangkat: notifikasi lokal. Izin diminta saat runtime.
    val permLauncher = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
        Toast.makeText(
            context,
            if (granted) R.string.notif_enabled else R.string.notif_denied,
            Toast.LENGTH_SHORT,
        ).show()
    }
    LaunchedEffect(Unit) {
        if (Build.VERSION.SDK_INT >= 33 && !Notifier.hasPermission(context) && !AppState.askedNotifPermission) {
            AppState.askedNotifPermission = true
            permLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
        }
    }

    val channels by ctl.channels.collectAsStateWithLifecycle()
    val members by ctl.members.collectAsStateWithLifecycle()
    val selected by ctl.selected.collectAsStateWithLifecycle()
    val loading by ctl.loading.collectAsStateWithLifecycle()
    val loadError by ctl.loadError.collectAsStateWithLifecycle()

    var drawer by remember { mutableStateOf(false) }
    var addChannel by remember { mutableStateOf(false) }
    var renameDialog by remember { mutableStateOf(false) }
    var deleteDialog by remember { mutableStateOf(false) }

    BackHandler {
        if (drawer) {
            drawer = false
        } else {
            vm.close()
        }
    }
    LaunchedEffect(drawer) { if (drawer) ctl.refreshMembers() }

    val names = remember(members) {
        members.mapNotNull { it.profiles }.associate { it.id to it.displayName }
    }

    Box(Modifier.fillMaxSize()) {
        Column(Modifier.fillMaxSize().statusBarsPadding()) {
            // ---- bar atas
            Row(
                Modifier.fillMaxWidth().padding(start = 6.dp, top = 8.dp, end = 10.dp, bottom = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                IconButton(onClick = { vm.close() }) {
                    Icon(
                        Icons.AutoMirrored.Filled.ArrowBack,
                        contentDescription = stringResource(R.string.server_back),
                        tint = Ink,
                    )
                }
                PastelAvatar(server.name, 42.dp)
                Spacer(Modifier.width(12.dp))
                Text(
                    server.name,
                    style = slab(20),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f),
                )
                IconButton(onClick = { drawer = true }) {
                    Icon(
                        Icons.Default.Menu,
                        contentDescription = stringResource(R.string.server_menu),
                        tint = Ink,
                        modifier = Modifier.size(28.dp),
                    )
                }
            }

            // ---- chip channel
            Row(
                Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState())
                    .padding(horizontal = 16.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                channels.forEach { c ->
                    Pill("# ${c.name}", selected?.id == c.id) { ctl.select(c) }
                }
                if (ctl.isOwner) Pill(stringResource(R.string.channel_new)) { addChannel = true }
            }
            Spacer(Modifier.height(14.dp))

            // ---- panel chat
            PinkPanel(Modifier.weight(1f)) {
                val current = selected
                val error = loadError
                when {
                    loading -> Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                        CircularProgressIndicator(color = Ink)
                    }

                    error != null && channels.isEmpty() -> StateMessage(
                        emoji = "⚠️",
                        title = stringResource(R.string.servers_error_title),
                        subtitle = error.resolve(context),
                    ) {
                        Button(
                            onClick = { ctl.load() },
                            colors = ButtonDefaults.buttonColors(containerColor = Ink, contentColor = Color.White),
                        ) { Text(stringResource(R.string.common_retry), style = body(14, color = Color.White)) }
                    }

                    current == null -> Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                        Text(stringResource(R.string.no_channel), style = body(14))
                    }

                    else -> key(current.id) {
                        ChatView(ctl = ctl, names = names, myId = vm.myId)
                    }
                }
            }
        }

        // ---- drawer kanan (anggota, kode undangan, kelola server)
        AnimatedVisibility(visible = drawer, enter = fadeIn(), exit = fadeOut()) {
            Box(
                Modifier
                    .fillMaxSize()
                    .background(Color.Black.copy(alpha = 0.4f))
                    .clickable(interactionSource = remember { MutableInteractionSource() }, indication = null) {
                        drawer = false
                    },
            )
        }
        AnimatedVisibility(
            visible = drawer,
            modifier = Modifier.align(Alignment.CenterEnd),
            enter = slideInHorizontally { it },
            exit = slideOutHorizontally { it },
        ) {
            Column(
                Modifier
                    .fillMaxHeight()
                    .width(300.dp)
                    .clip(RoundedCornerShape(topStart = 28.dp, bottomStart = 28.dp))
                    .background(Pink)
                    .statusBarsPadding()
                    .navigationBarsPadding()
                    .verticalScroll(rememberScrollState())
                    .padding(18.dp),
            ) {
                Text(server.name, style = slab(22))
                server.createdAt?.let { iso ->
                    val d = formatDate(iso)
                    if (d.isNotEmpty()) {
                        Text(
                            stringResource(R.string.drawer_created, d),
                            style = body(12, FontWeight.SemiBold, InkSoft),
                            modifier = Modifier.padding(top = 2.dp),
                        )
                    }
                }
                Spacer(Modifier.height(14.dp))
                InviteCard(server.inviteCode) {
                    copyCode(context, server.inviteCode)
                    Toast.makeText(context, R.string.msg_code_copied_short, Toast.LENGTH_SHORT).show()
                }
                Spacer(Modifier.height(22.dp))
                Text(stringResource(R.string.drawer_members, members.size), style = display(28))
                Spacer(Modifier.height(8.dp))
                members.forEach { m ->
                    val n = m.profiles?.displayName ?: stringResource(R.string.member)
                    Row(Modifier.fillMaxWidth().padding(vertical = 5.dp), verticalAlignment = Alignment.CenterVertically) {
                        PastelAvatar(n, 38.dp)
                        Spacer(Modifier.width(12.dp))
                        Text(n, style = body(14), modifier = Modifier.weight(1f))
                        if (m.role == "owner") {
                            Icon(
                                Icons.Default.Star,
                                contentDescription = stringResource(R.string.owner_desc),
                                tint = Color(0xFFB8860B),
                                modifier = Modifier.size(18.dp),
                            )
                        }
                    }
                }

                if (ctl.isOwner) {
                    Spacer(Modifier.height(22.dp))
                    Button(
                        onClick = {
                            drawer = false
                            renameDialog = true
                        },
                        modifier = Modifier.fillMaxWidth(),
                        colors = ButtonDefaults.buttonColors(containerColor = Chip, contentColor = Ink),
                    ) { Text(stringResource(R.string.drawer_rename), style = body(14)) }
                    Spacer(Modifier.height(8.dp))
                    Button(
                        onClick = {
                            drawer = false
                            deleteDialog = true
                        },
                        modifier = Modifier.fillMaxWidth(),
                        colors = ButtonDefaults.buttonColors(containerColor = ErrorRed, contentColor = Color.White),
                    ) { Text(stringResource(R.string.drawer_delete), style = body(14, color = Color.White)) }
                }
            }
        }
    }

    if (addChannel) {
        AskDialog(
            title = stringResource(R.string.channel_dialog_title),
            hint = stringResource(R.string.channel_dialog_hint),
            onDismiss = { addChannel = false },
            validate = ::vChannel,
        ) {
            addChannel = false
            ctl.addChannel(it)
        }
    }
    if (renameDialog) {
        AskDialog(
            title = stringResource(R.string.rename_title),
            hint = stringResource(R.string.dialog_create_hint),
            onDismiss = { renameDialog = false },
            initial = server.name,
            validate = ::vServerName,
        ) {
            renameDialog = false
            vm.renameServer(server, it)
        }
    }
    if (deleteDialog) {
        ConfirmDialog(
            title = stringResource(R.string.delete_server_title),
            confirmLabel = stringResource(R.string.common_delete),
            onDismiss = { deleteDialog = false },
            message = stringResource(R.string.delete_server_message, server.name),
        ) {
            deleteDialog = false
            vm.deleteServer(server)
        }
    }
}

@Composable
private fun InviteCard(code: String, onCopy: () -> Unit) {
    Row(
        Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(22.dp))
            .background(Chip)
            .padding(start = 16.dp, top = 12.dp, end = 8.dp, bottom = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(Modifier.weight(1f)) {
            Text(stringResource(R.string.drawer_invite_code), style = body(11, color = InkSoft))
            Spacer(Modifier.height(2.dp))
            Text(code, style = slab(24, spacing = 3f))
        }
        TextButton(onClick = onCopy) {
            Text(stringResource(R.string.common_copy), style = body(13, FontWeight.ExtraBold))
        }
    }
}

private fun copyCode(context: Context, text: String) {
    val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
    cm.setPrimaryClip(ClipData.newPlainText("kode", text))
}
