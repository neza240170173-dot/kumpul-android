package com.kumpul.app.data

import io.github.jan.supabase.SupabaseClient
import io.github.jan.supabase.auth.Auth
import io.github.jan.supabase.createSupabaseClient
import io.github.jan.supabase.postgrest.Postgrest
import io.github.jan.supabase.realtime.Realtime

object Config {
    const val URL = "https://ktsjrqseilllutcrgygh.supabase.co"
    const val KEY = "sb_publishable_4cfCiY-j6vXi-_xdV8HfVg_yKx26FFq"
}

val supabase: SupabaseClient by lazy {
    createSupabaseClient(Config.URL, Config.KEY) {
        install(Auth)
        install(Postgrest)
        install(Realtime)
    }
}
