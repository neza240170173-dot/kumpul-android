package com.kumpul.app.data

import io.github.jan.supabase.postgrest.from
import io.github.jan.supabase.postgrest.postgrest
import io.github.jan.supabase.postgrest.query.Columns
import io.github.jan.supabase.postgrest.query.Order
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.put

/** Semua akses database. Skema dan RLS sama dengan versi Flutter. */
object Repo {

    suspend fun myServers(userId: String): List<Server> =
        supabase.from("server_members")
            .select(Columns.raw("role, servers(id, name, invite_code, owner_id, created_at)")) {
                filter { eq("user_id", userId) }
            }
            .decodeList<MemberServerRow>()
            .mapNotNull { it.servers }

    suspend fun createServer(name: String) {
        supabase.from("servers").insert(NewServer(name))
    }

    suspend fun renameServer(id: String, name: String) {
        supabase.from("servers").update(NameUpdate(name)) { filter { eq("id", id) } }
    }

    suspend fun deleteServer(id: String) {
        supabase.from("servers").delete { filter { eq("id", id) } }
    }

    suspend fun joinServer(code: String) {
        supabase.postgrest.rpc("join_server", buildJsonObject { put("code", code) })
    }

    suspend fun channels(serverId: String): List<Channel> =
        supabase.from("channels")
            .select {
                filter { eq("server_id", serverId) }
                order("created_at", Order.ASCENDING)
            }
            .decodeList<Channel>()

    suspend fun addChannel(serverId: String, name: String) {
        supabase.from("channels").insert(NewChannel(serverId, name))
    }

    suspend fun members(serverId: String): List<MemberRow> =
        supabase.from("server_members")
            .select(Columns.raw("role, profiles(id, display_name)")) {
                filter { eq("server_id", serverId) }
            }
            .decodeList<MemberRow>()

    /** Terbaru di urutan pertama. */
    suspend fun messages(channelId: String): List<Message> =
        supabase.from("messages")
            .select {
                filter { eq("channel_id", channelId) }
                order("created_at", Order.DESCENDING)
                limit(100)
            }
            .decodeList<Message>()

    suspend fun sendMessage(channelId: String, content: String) {
        supabase.from("messages").insert(NewMessage(channelId, content))
    }

    suspend fun updateMessage(id: String, content: String) {
        supabase.from("messages").update(ContentUpdate(content)) { filter { eq("id", id) } }
    }

    suspend fun deleteMessage(id: String) {
        supabase.from("messages").delete { filter { eq("id", id) } }
    }
}
