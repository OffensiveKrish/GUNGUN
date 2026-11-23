/**
 * Gungun Project (C) 2026
 * Licensed under GPL-3.0 | See git history for contributors
 */

package com.gungun.music.listentogether

import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json

@Serializable
data class ListenTogetherServer(
    val name: String,
    val url: String,
    val location: String,
    val operator: String
)

object ListenTogetherServers {
    val servers: List<ListenTogetherServer> = emptyList()

    val defaultServerUrl: String = ""

    fun findByUrl(url: String): ListenTogetherServer? = null
}
