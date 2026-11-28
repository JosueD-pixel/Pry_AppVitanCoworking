package com.example.pry_appvitancoworking.Modelo

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable


@Serializable
data class HorariosResponse(
    @SerialName("exito") val exito: Boolean = false,
    @SerialName("mensaje") val mensaje: String = "",
    @SerialName("fecha") val fecha: String = "",
    @SerialName("horas_libres") val horas_libres: Int = 0,
    @SerialName("horas") val horas: List<dataHora> = emptyList()
) {

    @Serializable
    data class dataHora(
        @SerialName("hora") val hora: Int = 0,
        @SerialName("inicio") val inicio: String = "",
        @SerialName("fin") val fin: String = "",
        @SerialName("libre") val libre: Boolean = false
    )
}