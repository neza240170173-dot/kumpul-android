package com.kumpul.app

import android.content.Context
import com.kumpul.app.data.Channel
import com.kumpul.app.data.MemberRow
import com.kumpul.app.data.Message
import com.kumpul.app.data.Repo
import com.kumpul.app.data.Server
import com.kumpul.app.data.UiMsg
import com.kumpul.app.data.failed
import com.kumpul.app.data.supabase
import io.github.jan.supabase.auth.auth
import io.github.jan.supabase.realtime.PostgresAction
import io.github.jan.supabase.realtime.RealtimeChannel
import io.github.jan.supabase.realtime.channel
import io.github.jan.supabase.realtime.decodeRecord
import io.github.jan.supabase.realtime.postgresChangeFlow
import io.github.jan.supabase.realtime.realtime
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.launch
import kotlinx.serialization.json.contentOrNull
import kotlinx.serialization.json.jsonPrimitive

/** State dan aksi untuk satu server: channel, anggota, pesan, realtime, dan notifikasi. */
class ServerController(val server: Server, private val appContext: Context) {

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
    private var rt: RealtimeChannel? = null

    val channels = MutableStateFlow<List<Channel>>(emptyList())
    val members = MutableStateFlow<List<MemberRow>>(emptyList())
    val selected = MutableStateFlow<Channel?>(null)
    val messages = MutableStateFlow<List<Message>>(emptyList()) // terbaru di indeks 0
    val loading = MutableStateFlow(true)
    val loadError = MutableStateFlow<UiMsg?>(null)
    val sending = MutableStateFlow(false)
    val events = MutableSharedFlow<UiMsg>(extraBufferCapacity = 8)

    private val myId: String? get() = supabase.auth.currentUserOrNull()?.id
    val isOwner: Boolean get() = server.ownerId == myId

    init {
        load()
        startRealtime()
    }

    fun load() {
        scope.launch {
            loading.value = true
            loadError.value = null
            try {
                val ch = Repo.channels(server.id)
                channels.value = ch
                members.value = Repo.members(server.id)
                if (selected.value == null && ch.isNotEmpty()) select(ch.first())
            } catch (e: Exception) {
                loadError.value = failed(R.string.fail_load_server_data, e)
            } finally {
                loading.value = false
            }
        }
    }

    fun refreshMembers() {
        scope.launch {
            try {
                members.value = Repo.members(server.id)
            } catch (_: Exception) {
            }
        }
    }

    fun select(channel: Channel) {
        selected.value = channel
        messages.value = emptyList()
        scope.launch { reloadMessages(channel.id) }
    }

    private suspend fun reloadMessages(channelId: String) {
        try {
            val list = Repo.messages(channelId)
            if (selected.value?.id == channelId) messages.value = list
        } catch (e: Exception) {
            events.tryEmit(failed(R.string.fail_load_messages, e))
        }
    }

    fun addChannel(rawName: String) {
        val name = rawName.trim().lowercase().replace(Regex("\\s+"), "-")
        if (name.isEmpty()) return
        scope.launch {
            try {
                Repo.addChannel(server.id, name)
                channels.value = Repo.channels(server.id)
            } catch (e: Exception) {
                events.tryEmit(failed(R.string.fail_create_channel, e))
            }
        }
    }

    fun send(text: String, onSent: () -> Unit) {
        val channel = selected.value ?: return
        val content = text.trim()
        if (content.isEmpty() || sending.value) return
        scope.launch {
            sending.value = true
            try {
                Repo.sendMessage(channel.id, content)
                onSent()
                reloadMessages(channel.id) // jaga-jaga kalau realtime telat
            } catch (e: Exception) {
                events.tryEmit(failed(R.string.fail_send, e))
            } finally {
                sending.value = false
            }
        }
    }

    fun edit(message: Message, newText: String) {
        val content = newText.trim()
        if (content.isEmpty() || content == message.content) return
        scope.launch {
            try {
                Repo.updateMessage(message.id, content)
                messages.value = messages.value.map { if (it.id == message.id) it.copy(content = content) else it }
            } catch (e: Exception) {
                events.tryEmit(failed(R.string.fail_edit_message, e))
            }
        }
    }

    fun delete(message: Message) {
        scope.launch {
            try {
                Repo.deleteMessage(message.id)
                messages.value = messages.value.filter { it.id != message.id }
            } catch (e: Exception) {
                events.tryEmit(failed(R.string.fail_delete_message, e))
            }
        }
    }

    // ---------------------------------------------------------- realtime
    private fun startRealtime() {
        scope.launch {
            try {
                val ch = supabase.channel("messages-${server.id}-${System.nanoTime()}")
                rt = ch
                val changes = ch.postgresChangeFlow<PostgresAction>(schema = "public") {
                    table = "messages"
                }
                ch.subscribe()
                changes.collect { action ->
                    when (action) {
                        is PostgresAction.Insert -> onInsert(action.decodeRecord<Message>())
                        is PostgresAction.Update -> {
                            val m = action.decodeRecord<Message>()
                            messages.value = messages.value.map { if (it.id == m.id) m else it }
                        }
                        is PostgresAction.Delete -> {
                            val id = action.oldRecord["id"]?.jsonPrimitive?.contentOrNull
                            if (id != null) messages.value = messages.value.filter { it.id != id }
                        }
                        else -> Unit
                    }
                }
            } catch (e: Exception) {
                events.tryEmit(failed(R.string.realtime_lost, e))
            }
        }
    }

    private fun onInsert(m: Message) {
        val channel = channels.value.firstOrNull { it.id == m.channelId } ?: return // bukan channel server ini
        val inOpenChannel = m.channelId == selected.value?.id
        if (inOpenChannel && messages.value.none { it.id == m.id }) {
            messages.value = listOf(m) + messages.value
        }
        // Notifikasi lokal untuk pesan orang lain (tidak muncul kalau chat-nya sedang dibuka di layar)
        if (m.userId != myId && !(inOpenChannel && AppState.foreground)) {
            val sender = members.value.mapNotNull { it.profiles }.firstOrNull { it.id == m.userId }?.displayName
                ?: appContext.getString(R.string.member)
            Notifier.show(
                appContext,
                title = "${server.name} · #${channel.name}",
                text = "$sender: ${m.content}",
                id = m.id.hashCode(),
            )
        }
    }

    fun close() {
        val ch = rt
        rt = null
        scope.cancel()
        if (ch != null) {
            CoroutineScope(Dispatchers.Default).launch {
                try {
                    ch.unsubscribe()
                    supabase.realtime.removeChannel(ch)
                } catch (_: Exception) {
                }
            }
        }
    }
}
