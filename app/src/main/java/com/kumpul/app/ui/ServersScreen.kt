package com.kumpul.app.ui

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.widget.Toast
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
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
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.kumpul.app.MainViewModel
import com.kumpul.app.R
import com.kumpul.app.data.Server

@Composable
fun ServersScreen(vm: MainViewModel) {
    val servers by vm.servers.collectAsStateWithLifecycle()
    val loading by vm.loading.collectAsStateWithLifecycle()
    val loadError by vm.loadError.collectAsStateWithLifecycle()
    val context = LocalContext.current
    val me = vm.myId

    var filter by remember { mutableStateOf("all") }
    var query by remember { mutableStateOf("") }
    var dialog by remember { mutableStateOf<String?>(null) } // "create" | "join"
    var addMenu by remember { mutableStateOf(false) }
    var userMenu by remember { mutableStateOf(false) }

    val shown = servers.filter { s ->
        (query.isBlank() || s.name.contains(query, ignoreCase = true)) &&
            when (filter) {
                "owner" -> s.ownerId == me
                "joined" -> s.ownerId != me
                else -> true
            }
    }

    Column(Modifier.fillMaxSize().statusBarsPadding()) {
        // ---- search + avatar
        Row(
            Modifier.fillMaxWidth().padding(start = 16.dp, top = 12.dp, end = 16.dp, bottom = 18.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            SearchPill(query, { query = it }, Modifier.weight(1f))
            Spacer(Modifier.width(12.dp))
            Box {
                PastelAvatar(vm.myName, 48.dp, Modifier.clickable { userMenu = true })
                DropdownMenu(expanded = userMenu, onDismissRequest = { userMenu = false }, containerColor = Pink) {
                    DropdownMenuItem(
                        text = { Text(stringResource(R.string.menu_logout), style = body(14)) },
                        onClick = {
                            userMenu = false
                            vm.signOut()
                        },
                    )
                }
            }
        }

        // ---- panel pink
        PinkPanel(Modifier.weight(1f)) {
            Column(Modifier.fillMaxSize().padding(start = 20.dp, top = 26.dp, end = 20.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        stringResource(R.string.servers_title),
                        style = display(38),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f),
                    )
                    Box {
                        Box(
                            Modifier.size(44.dp).clip(CircleShape).background(Chip).clickable { addMenu = true },
                            contentAlignment = Alignment.Center,
                        ) {
                            Icon(
                                Icons.Default.Add,
                                contentDescription = stringResource(R.string.servers_add),
                                tint = Ink,
                                modifier = Modifier.size(28.dp),
                            )
                        }
                        DropdownMenu(expanded = addMenu, onDismissRequest = { addMenu = false }, containerColor = Pink) {
                            DropdownMenuItem(
                                text = { Text(stringResource(R.string.menu_create_server), style = body(14)) },
                                onClick = {
                                    addMenu = false
                                    dialog = "create"
                                },
                            )
                            DropdownMenuItem(
                                text = { Text(stringResource(R.string.menu_join_server), style = body(14)) },
                                onClick = {
                                    addMenu = false
                                    dialog = "join"
                                },
                            )
                        }
                    }
                }
                Spacer(Modifier.height(14.dp))
                Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Pill(stringResource(R.string.filter_all), filter == "all") { filter = "all" }
                    Pill(stringResource(R.string.filter_owner), filter == "owner") { filter = "owner" }
                    Pill(stringResource(R.string.filter_joined), filter == "joined") { filter = "joined" }
                }
                Spacer(Modifier.height(16.dp))

                val error = loadError
                when {
                    // loading state
                    loading && servers.isEmpty() ->
                        Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                            CircularProgressIndicator(color = Ink)
                        }

                    // error state
                    error != null && servers.isEmpty() -> StateMessage(
                        emoji = "⚠️",
                        title = stringResource(R.string.servers_error_title),
                        subtitle = error.resolve(context),
                    ) {
                        Button(
                            onClick = { vm.loadServers() },
                            colors = ButtonDefaults.buttonColors(containerColor = Ink, contentColor = Color.White),
                        ) { Text(stringResource(R.string.common_retry), style = body(14, color = Color.White)) }
                    }

                    // data ada tetapi pencarian/filter tidak cocok
                    shown.isEmpty() && servers.isNotEmpty() -> StateMessage(
                        emoji = "🔍",
                        title = stringResource(R.string.servers_not_found_title),
                        subtitle = stringResource(R.string.servers_not_found_sub),
                    )

                    // empty state
                    shown.isEmpty() -> StateMessage(
                        emoji = "👥",
                        title = stringResource(R.string.servers_empty_title),
                        subtitle = stringResource(R.string.servers_empty_sub),
                    ) {
                        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            Button(
                                onClick = { dialog = "create" },
                                colors = ButtonDefaults.buttonColors(containerColor = Ink, contentColor = Color.White),
                            ) { Text(stringResource(R.string.btn_create), style = body(14, color = Color.White)) }
                            Button(
                                onClick = { dialog = "join" },
                                colors = ButtonDefaults.buttonColors(containerColor = Chip, contentColor = Ink),
                            ) { Text(stringResource(R.string.btn_join), style = body(14)) }
                        }
                    }

                    else -> LazyVerticalGrid(
                        columns = GridCells.Adaptive(150.dp),
                        horizontalArrangement = Arrangement.spacedBy(14.dp),
                        verticalArrangement = Arrangement.spacedBy(14.dp),
                        contentPadding = PaddingValues(bottom = 24.dp),
                        modifier = Modifier.fillMaxSize(),
                    ) {
                        items(shown, key = { it.id }) { s ->
                            ServerCard(
                                server = s,
                                mine = s.ownerId == me,
                                onOpen = { vm.open(s) },
                                onCopy = {
                                    copyToClipboard(context, s.inviteCode)
                                    Toast.makeText(
                                        context,
                                        context.getString(R.string.msg_code_copied, s.inviteCode),
                                        Toast.LENGTH_SHORT,
                                    ).show()
                                },
                            )
                        }
                    }
                }
            }
        }
    }

    when (dialog) {
        "create" -> AskDialog(
            title = stringResource(R.string.dialog_create_title),
            hint = stringResource(R.string.dialog_create_hint),
            onDismiss = { dialog = null },
            validate = ::vServerName,
        ) {
            dialog = null
            vm.createServer(it)
        }

        "join" -> AskDialog(
            title = stringResource(R.string.dialog_join_title),
            hint = stringResource(R.string.dialog_join_hint),
            onDismiss = { dialog = null },
            validate = ::vJoinCode,
        ) {
            dialog = null
            vm.joinServer(it)
        }
    }
}

@Composable
private fun SearchPill(value: String, onChange: (String) -> Unit, modifier: Modifier) {
    Row(
        modifier.height(48.dp).clip(RoundedCornerShape(30.dp)).background(Chip).padding(horizontal = 18.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(Icons.Default.Search, contentDescription = null, tint = Ink, modifier = Modifier.size(20.dp))
        Spacer(Modifier.width(10.dp))
        BasicTextField(
            value = value,
            onValueChange = onChange,
            singleLine = true,
            textStyle = body(13),
            cursorBrush = SolidColor(Ink),
            modifier = Modifier.weight(1f),
            decorationBox = { inner ->
                Box(contentAlignment = Alignment.CenterStart) {
                    if (value.isEmpty()) Text(stringResource(R.string.servers_search), style = body(13, color = InkSoft))
                    inner()
                }
            },
        )
    }
}

@Composable
private fun ServerCard(server: Server, mine: Boolean, onOpen: () -> Unit, onCopy: () -> Unit) {
    Column(
        Modifier
            .fillMaxWidth()
            .aspectRatio(0.95f)
            .clip(RoundedCornerShape(24.dp))
            .background(GreyCard)
            .pointerInput(server.id) {
                detectTapGestures(onTap = { onOpen() }, onLongPress = { onCopy() })
            }
            .padding(12.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
    ) {
        PastelAvatar(server.name, 70.dp)
        Spacer(Modifier.height(10.dp))
        Text(
            server.name,
            style = body(13, FontWeight.ExtraBold),
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
            textAlign = TextAlign.Center,
        )
        Spacer(Modifier.height(3.dp))
        Text(
            if (mine) stringResource(R.string.owner_label, server.inviteCode) else server.inviteCode,
            style = body(11, FontWeight.Bold, Color(0xFF4A3E42)),
        )
    }
}

private fun copyToClipboard(context: Context, text: String) {
    val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
    cm.setPrimaryClip(ClipData.newPlainText("kode", text))
}
