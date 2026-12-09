package com.kumpul.app.data

import android.content.Context
import androidx.annotation.StringRes
import com.kumpul.app.R
import java.io.IOException

/** Pesan untuk pengguna: dari strings.xml (res) atau teks mentah (raw). */
data class UiMsg(
    @StringRes val res: Int = 0,
    val args: List<Any> = emptyList(),
    val raw: String? = null,
) {
    fun resolve(c: Context): String {
        if (res == 0) return raw.orEmpty()
        val a = args.map { if (it is UiMsg) it.resolve(c) else it }
        return c.getString(res, *a.toTypedArray())
    }
}

/** Ubah exception menjadi pesan yang mudah dipahami. */
fun friendly(e: Throwable): UiMsg {
    val chain = generateSequence(e) { it.cause }.take(6).toList()
    val m = e.message.orEmpty()
    return when {
        chain.any { it is IOException || it.javaClass.simpleName.contains("Timeout", true) } ->
            UiMsg(R.string.err_network)
        m.contains("Invalid login credentials", true) -> UiMsg(R.string.err_bad_credentials)
        m.contains("already registered", true) -> UiMsg(R.string.err_email_taken)
        m.contains("not confirmed", true) -> UiMsg(R.string.err_email_unconfirmed)
        m.contains("Password should be", true) || m.contains("weak", true) -> UiMsg(R.string.err_weak_password)
        else -> UiMsg(raw = m.ifBlank { e.javaClass.simpleName })
    }
}

fun failed(@StringRes prefix: Int, e: Throwable) = UiMsg(prefix, listOf(friendly(e)))
