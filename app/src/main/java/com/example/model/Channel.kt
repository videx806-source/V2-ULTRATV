package com.example.model

import androidx.compose.ui.graphics.Color
import com.example.ui.theme.*

enum class ChannelGroup(val SpanishName: String, val color: Color) {
    TODOS("TODOS", Accent),
    GENERAL("GENERAL", GroupGeneral),
    EVENTOS("EVENTOS", GroupEventos),
    MUSICA("MÚSICA", GroupMusica),
    PLUTO("PLUTO", GroupPluto)
}

data class Channel(
    val name: String,
    val path: String,
    val group: ChannelGroup
) {
    val streamUrl: String
        get() = "https://api.videx.lol/keyvidex.php?keyvidex=videx&stream=${path.removePrefix("/")}"
}
