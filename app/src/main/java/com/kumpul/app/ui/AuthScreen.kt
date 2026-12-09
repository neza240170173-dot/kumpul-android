package com.kumpul.app.ui

import android.util.Patterns
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Email
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Person
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.coerceIn
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.kumpul.app.MainViewModel
import com.kumpul.app.R

@Composable
fun AuthScreen(vm: MainViewModel) {
    val busy by vm.authBusy.collectAsStateWithLifecycle()
    var register by remember { mutableStateOf(false) }
    var name by remember { mutableStateOf("") }
    var email by remember { mutableStateOf("") }
    var password by remember { mutableStateOf("") }
    var nameErr by remember { mutableStateOf<Int?>(null) }
    var emailErr by remember { mutableStateOf<Int?>(null) }
    var passErr by remember { mutableStateOf<Int?>(null) }

    fun submit() {
        nameErr = if (register && name.isBlank()) R.string.err_name_required else null
        emailErr = when {
            email.isBlank() -> R.string.err_email_required
            !Patterns.EMAIL_ADDRESS.matcher(email.trim()).matches() -> R.string.err_email_invalid
            else -> null
        }
        passErr = if (password.length < 6) R.string.err_password_short else null
        if (nameErr != null || emailErr != null || passErr != null) return
        if (register) vm.signUp(name.trim(), email.trim(), password) else vm.signIn(email.trim(), password)
    }

    BoxWithConstraints(Modifier.fillMaxSize()) {
        val screenH = maxHeight
        val topH = (screenH * 0.36f).coerceIn(230.dp, 340.dp)

        Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState())) {
            // ---- bagian atas abu-abu
            Box(
                Modifier
                    .fillMaxWidth()
                    .height(topH)
                    .background(Brush.verticalGradient(listOf(Color(0xFFC7C7C5), Grey))),
            ) {
                Box(
                    Modifier
                        .fillMaxSize()
                        .statusBarsPadding()
                        .padding(start = 22.dp, top = 14.dp, end = 22.dp, bottom = 30.dp),
                ) {
                    Box(
                        Modifier
                            .align(Alignment.TopStart)
                            .clip(RoundedCornerShape(30.dp))
                            .background(Chip)
                            .padding(horizontal = 16.dp, vertical = 9.dp),
                    ) {
                        Text(stringResource(R.string.auth_badge), style = body(11).copy(letterSpacing = 0.8.sp))
                    }
                    Rings(Modifier.align(Alignment.TopEnd).padding(top = 18.dp))
                    Text(
                        stringResource(R.string.auth_headline),
                        style = display(44, Color.White),
                        modifier = Modifier.align(Alignment.BottomStart),
                    )
                }
            }

            // ---- panel pink berisi form
            PinkPanel(Modifier.heightIn(min = screenH - topH)) {
                Column(
                    Modifier
                        .fillMaxWidth()
                        .navigationBarsPadding()
                        .imePadding()
                        .padding(start = 24.dp, top = 30.dp, end = 24.dp, bottom = 32.dp),
                ) {
                    Text(stringResource(if (register) R.string.auth_title_register else R.string.auth_title_login), style = slab(26))
                    Spacer(Modifier.height(4.dp))
                    Text(
                        stringResource(if (register) R.string.auth_sub_register else R.string.auth_sub_login),
                        style = body(13, FontWeight.SemiBold, InkSoft),
                    )
                    Spacer(Modifier.height(22.dp))

                    if (register) {
                        PillField(
                            value = name,
                            onValueChange = { name = it },
                            placeholder = stringResource(R.string.auth_hint_name),
                            errorText = nameErr?.let { stringResource(it) },
                            modifier = Modifier.fillMaxWidth(),
                            leading = Icons.Default.Person,
                            imeAction = ImeAction.Next,
                        )
                        Spacer(Modifier.height(12.dp))
                    }
                    PillField(
                        value = email,
                        onValueChange = { email = it },
                        placeholder = stringResource(R.string.auth_hint_email),
                        errorText = emailErr?.let { stringResource(it) },
                        modifier = Modifier.fillMaxWidth(),
                        leading = Icons.Default.Email,
                        keyboardType = KeyboardType.Email,
                        imeAction = ImeAction.Next,
                    )
                    Spacer(Modifier.height(12.dp))
                    PillField(
                        value = password,
                        onValueChange = { password = it },
                        placeholder = stringResource(R.string.auth_hint_password),
                        errorText = passErr?.let { stringResource(it) },
                        modifier = Modifier.fillMaxWidth(),
                        leading = Icons.Default.Lock,
                        password = true,
                        keyboardType = KeyboardType.Password,
                        imeAction = ImeAction.Done,
                        onAction = { submit() },
                    )
                    Spacer(Modifier.height(22.dp))

                    Button(
                        onClick = { submit() },
                        enabled = !busy,
                        modifier = Modifier.fillMaxWidth().height(54.dp),
                        shape = CircleShape,
                        colors = ButtonDefaults.buttonColors(
                            containerColor = Ink,
                            contentColor = Color.White,
                            disabledContainerColor = Ink.copy(alpha = 0.6f),
                            disabledContentColor = Color.White,
                        ),
                    ) {
                        if (busy) {
                            CircularProgressIndicator(Modifier.size(22.dp), color = Color.White, strokeWidth = 2.dp)
                        } else {
                            Text(stringResource(if (register) R.string.auth_btn_register else R.string.auth_btn_login), style = body(16, color = Color.White))
                        }
                    }
                    Spacer(Modifier.height(8.dp))
                    TextButton(
                        onClick = { register = !register },
                        enabled = !busy,
                        modifier = Modifier.align(Alignment.CenterHorizontally),
                    ) {
                        Text(
                            stringResource(if (register) R.string.auth_to_login else R.string.auth_to_register),
                            style = body(13, color = Ink),
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun Rings(modifier: Modifier) {
    Box(modifier.size(104.dp), contentAlignment = Alignment.Center) {
        Box(Modifier.size(104.dp).border(2.dp, Color.White.copy(alpha = 0.35f), CircleShape))
        Box(Modifier.size(80.dp).border(2.dp, Color.White.copy(alpha = 0.55f), CircleShape))
        Box(
            Modifier.size(54.dp).clip(CircleShape).background(Color(0xFFF3D5DC)),
            contentAlignment = Alignment.Center,
        ) {
            Text("💬", fontSize = 24.sp)
        }
    }
}
