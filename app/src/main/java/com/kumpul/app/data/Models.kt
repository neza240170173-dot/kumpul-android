package com.kumpul.app.data

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

@Serializable
data class Server(
    val id: String,
    val name: String,
    @SerialName("invite_code") val inviteCode: String,
    @SerialName("owner_id") val ownerId: String,
    @SerialName("created_at") val createdAt: String? = null,
)

@Serializable
data class MemberServerRow(
    val role: String? = null,
    val servers: Server? = null,
)

@Serializable
data class Channel(
    val id: String,
    @SerialName("server_id") val serverId: String,
    val name: String,
)

@Serializable
data class Profile(
    val id: String,
    @SerialName("display_name") val displayName: String,
)

@Serializable
data class MemberRow(
    val role: String = "member",
    val profiles: Profile? = null,
)

@Serializable
data class Message(
    val id: String,
    @SerialName("channel_id") val channelId: String,
    @SerialName("user_id") val userId: String,
    val content: String,
    @SerialName("created_at") val createdAt: String,
)

@Serializable
data class NewServer(val name: String)

@Serializable
data class NewChannel(
    @SerialName("server_id") val serverId: String,
    val name: String,
)

@Serializable
data class NewMessage(
    @SerialName("channel_id") val channelId: String,
    val content: String,
)

@Serializable
data class NameUpdate(val name: String)

@Serializable
data class ContentUpdate(val content: String)
