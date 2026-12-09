package com.kumpul.app

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.kumpul.app.data.Repo
import com.kumpul.app.data.Server
import com.kumpul.app.data.UiMsg
import com.kumpul.app.data.failed
import com.kumpul.app.data.supabase
import io.github.jan.supabase.auth.auth
import io.github.jan.supabase.auth.providers.builtin.Email
import io.github.jan.supabase.auth.status.SessionStatus
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.launch
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.contentOrNull
import kotlinx.serialization.json.jsonPrimitive
import kotlinx.serialization.json.put

class MainViewModel : ViewModel() {

    val sessionStatus: StateFlow<SessionStatus> = supabase.auth.sessionStatus

    val servers = MutableStateFlow<List<Server>>(emptyList())
    val loading = MutableStateFlow(false)
    val loadError = MutableStateFlow<UiMsg?>(null)
    val authBusy = MutableStateFlow(false)
    val openServer = MutableStateFlow<Server?>(null)
    val events = MutableSharedFlow<UiMsg>(extraBufferCapacity = 8)

    init {
        viewModelScope.launch {
            sessionStatus.collect { status ->
                when (status) {
                    is SessionStatus.Authenticated -> loadServers()
                    is SessionStatus.NotAuthenticated -> {
                        servers.value = emptyList()
                        openServer.value = null
                    }
                    else -> Unit
                }
            }
        }
    }

    val myId: String? get() = supabase.auth.currentUserOrNull()?.id

    val myEmail: String get() = supabase.auth.currentUserOrNull()?.email.orEmpty()

    val myName: String
        get() {
            val user = supabase.auth.currentUserOrNull() ?: return "?"
            val meta = user.userMetadata?.get("display_name")?.jsonPrimitive?.contentOrNull
            return meta?.takeIf { it.isNotBlank() } ?: user.email ?: "?"
        }

    // ------------------------------------------------------------ auth
    fun signIn(email: String, password: String) {
        viewModelScope.launch {
            authBusy.value = true
            try {
                supabase.auth.signInWith(Email) {
                    this.email = email
                    this.password = password
                }
            } catch (e: Exception) {
                events.tryEmit(failed(R.string.fail_login, e))
            } finally {
                authBusy.value = false
            }
        }
    }

    fun signUp(name: String, email: String, password: String) {
        viewModelScope.launch {
            authBusy.value = true
            try {
                supabase.auth.signUpWith(Email) {
                    this.email = email
                    this.password = password
                    data = buildJsonObject { put("display_name", name) }
                }
                if (supabase.auth.currentSessionOrNull() == null) {
                    events.tryEmit(UiMsg(R.string.msg_signup_confirm))
                }
            } catch (e: Exception) {
                events.tryEmit(failed(R.string.fail_register, e))
            } finally {
                authBusy.value = false
            }
        }
    }

    fun signOut() {
        viewModelScope.launch {
            try {
                supabase.auth.signOut()
            } catch (e: Exception) {
                events.tryEmit(failed(R.string.fail_logout, e))
            }
        }
    }

    // ---------------------------------------------------------- server
    fun loadServers() {
        viewModelScope.launch {
            val uid = myId ?: return@launch
            loading.value = true
            loadError.value = null
            try {
                servers.value = Repo.myServers(uid)
            } catch (e: Exception) {
                loadError.value = failed(R.string.fail_load_servers, e)
            } finally {
                loading.value = false
            }
        }
    }

    fun createServer(name: String) {
        viewModelScope.launch {
            try {
                Repo.createServer(name)
                loadServers()
            } catch (e: Exception) {
                events.tryEmit(failed(R.string.fail_create_server, e))
            }
        }
    }

    fun joinServer(code: String) {
        viewModelScope.launch {
            try {
                Repo.joinServer(code.trim().uppercase())
                loadServers()
            } catch (e: Exception) {
                events.tryEmit(UiMsg(R.string.err_join_invalid))
            }
        }
    }

    fun renameServer(server: Server, name: String) {
        viewModelScope.launch {
            try {
                Repo.renameServer(server.id, name)
                openServer.value = server.copy(name = name)
                events.tryEmit(UiMsg(R.string.msg_server_renamed))
            } catch (e: Exception) {
                events.tryEmit(failed(R.string.fail_rename_server, e))
            }
        }
    }

    fun deleteServer(server: Server) {
        viewModelScope.launch {
            try {
                Repo.deleteServer(server.id)
                openServer.value = null
                events.tryEmit(UiMsg(R.string.msg_server_deleted))
                loadServers()
            } catch (e: Exception) {
                events.tryEmit(failed(R.string.fail_delete_server, e))
            }
        }
    }

    fun open(server: Server) {
        openServer.value = server
    }

    fun close() {
        openServer.value = null
        loadServers()
    }
}
