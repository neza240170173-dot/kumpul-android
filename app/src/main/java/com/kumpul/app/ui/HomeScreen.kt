package com.kumpul.app.ui

import android.content.Intent
import android.provider.Settings
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Person
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.kumpul.app.MainViewModel
import com.kumpul.app.Notifier
import com.kumpul.app.R

/** Layar utama dengan Bottom Navigation: tab Server dan tab Profil. */
@Composable
fun HomeScreen(vm: MainViewModel) {
    var tab by rememberSaveable { mutableIntStateOf(0) }
    val itemColors = NavigationBarItemDefaults.colors(
        selectedIconColor = Color.White,
        selectedTextColor = Ink,
        indicatorColor = Ink,
        unselectedIconColor = Ink,
        unselectedTextColor = InkSoft,
    )
    Column(Modifier.fillMaxSize()) {
        Box(Modifier.weight(1f).fillMaxWidth()) {
            if (tab == 0) ServersScreen(vm) else ProfileScreen(vm)
        }
        NavigationBar(containerColor = Chip) {
            NavigationBarItem(
                selected = tab == 0,
                onClick = { tab = 0 },
                icon = { Icon(Icons.Default.Home, contentDescription = null) },
                label = { Text(stringResource(R.string.nav_servers), style = body(12)) },
                colors = itemColors,
            )
            NavigationBarItem(
                selected = tab == 1,
                onClick = { tab = 1 },
                icon = { Icon(Icons.Default.Person, contentDescription = null) },
                label = { Text(stringResource(R.string.nav_profile), style = body(12)) },
                colors = itemColors,
            )
        }
    }
}

@Composable
fun ProfileScreen(vm: MainViewModel) {
    val context = LocalContext.current
    val servers by vm.servers.collectAsStateWithLifecycle()
    var confirmLogout by remember { mutableStateOf(false) }
    val notifOn = Notifier.hasPermission(context)

    Column(Modifier.fillMaxSize().statusBarsPadding()) {
        Text(
            stringResource(R.string.profile_title),
            style = display(44, Color.White),
            modifier = Modifier.padding(start = 24.dp, top = 18.dp, bottom = 18.dp),
        )
        PinkPanel(Modifier.weight(1f)) {
            Column(
                Modifier
                    .fillMaxSize()
                    .verticalScroll(rememberScrollState())
                    .padding(start = 24.dp, top = 34.dp, end = 24.dp, bottom = 24.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                PastelAvatar(vm.myName, 96.dp)
                Spacer(Modifier.height(12.dp))
                Text(vm.myName, style = slab(22), textAlign = TextAlign.Center)
                Text(vm.myEmail, style = body(13, FontWeight.SemiBold, InkSoft), textAlign = TextAlign.Center)
                Spacer(Modifier.height(22.dp))

                InfoRow(stringResource(R.string.profile_servers_count, servers.size))
                Spacer(Modifier.height(10.dp))
                InfoRow(stringResource(if (notifOn) R.string.profile_notif_on else R.string.profile_notif_off))
                Spacer(Modifier.height(14.dp))

                Button(
                    onClick = {
                        val intent = Intent(Settings.ACTION_APP_NOTIFICATION_SETTINGS)
                            .putExtra(Settings.EXTRA_APP_PACKAGE, context.packageName)
                        context.startActivity(intent)
                    },
                    modifier = Modifier.fillMaxWidth(),
                    colors = ButtonDefaults.buttonColors(containerColor = Chip, contentColor = Ink),
                ) { Text(stringResource(R.string.profile_notif_button), style = body(14)) }
                Spacer(Modifier.height(10.dp))
                Button(
                    onClick = { confirmLogout = true },
                    modifier = Modifier.fillMaxWidth().height(50.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = Ink, contentColor = Color.White),
                ) { Text(stringResource(R.string.profile_logout), style = body(14, color = Color.White)) }

                Spacer(Modifier.height(24.dp))
                Text(
                    stringResource(R.string.profile_about),
                    style = body(11, FontWeight.SemiBold, InkSoft),
                    textAlign = TextAlign.Center,
                )
            }
        }
    }

    if (confirmLogout) {
        ConfirmDialog(
            title = stringResource(R.string.logout_title),
            confirmLabel = stringResource(R.string.menu_logout),
            onDismiss = { confirmLogout = false },
        ) {
            confirmLogout = false
            vm.signOut()
        }
    }
}

@Composable
private fun InfoRow(text: String) {
    Box(
        Modifier.fillMaxWidth().clip(RoundedCornerShape(20.dp)).background(Chip).padding(horizontal = 18.dp, vertical = 14.dp),
    ) {
        Text(text, style = body(14))
    }
}
