package com.example.pry_appvitancoworking.Modelo

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable


@Serializable
data class DetalleSalaResponse(
    @SerialName("exito") val exito: Boolean = false,
    @SerialName("mensaje") val mensaje: String = "",
    @SerialName("sala") val sala: dataDetalleSala? = null
) {
    @Serializable
    data class dataDetalleSala(
        @SerialName("id_sala") val id_sala: Int = 0,
        @SerialName("nombre") val nombre: String = "",
        @SerialName("tipo") val tipo: String = "",
        @SerialName("capacidad") val capacidad: Int = 0,
        @SerialName("descripcion") val descripcion: String = "",
        @SerialName("precio_hora") val precio_hora: Double = 0.0,
        @SerialName("precio_dia") val precio_dia: Double = 0.0,

        @SerialName("imagenes") val imagenes: List<String> = emptyList(),
        @SerialName("mobiliario") val mobiliario: List<dataMobiliario> = emptyList(),

        @SerialName("promocion") val promocion: dataPromocion? = null,

        @SerialName("video") val video: String? = null,
        @SerialName("hora_apertura") val hora_apertura: Int = 9,
        @SerialName("hora_cierre") val hora_cierre: Int = 22,
        @SerialName("horas_minimas") val horas_minimas: Int = 2
    )

    @Serializable
    data class dataMobiliario(
        @SerialName("id_mobiliario") val id_mobiliario: Int = 0,
        @SerialName("marca") val marca: String? = null,
        @SerialName("nombre") val nombre: String = "",
        @SerialName("descripcion") val descripcion: String? = null
    )
}