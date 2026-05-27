package com.example.model

import com.squareup.moshi.Json
import com.squareup.moshi.JsonClass

@JsonClass(generateAdapter = true)
data class Event(
    @Json(name = "id") val id: String,
    @Json(name = "titulo") val titulo: String,
    @Json(name = "equipos") val equipos: String,
    @Json(name = "liga") val liga: String,
    @Json(name = "fecha") val fecha: String,
    @Json(name = "hora") val hora: String,
    @Json(name = "zona_horaria") val zonaHoraria: String?,
    @Json(name = "imagen_url") val imagenUrl: String,
    @Json(name = "stream_url") val streamUrl: String,
    @Json(name = "estado") val estado: String, // "en_vivo", "proximo", "finalizado"
    @Json(name = "destacado") val destacado: Boolean?
)

@JsonClass(generateAdapter = true)
data class EventResponse(
    @Json(name = "eventos") val eventos: List<Event>
)
