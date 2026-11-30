package com.example.pry_appvitancoworking.Modelo

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

//Luis - C03 Confirmar reserva: lo que se manda a reservar.php
@Serializable
data class ReservarRequest(
    @SerialName("id_usuario") val id_usuario: Int = 0,
    @SerialName("id_sala") val id_sala: Int = 0,
    @SerialName("modalidad") val modalidad: String = "hora",   //"hora" o "dia"
    @SerialName("fecha") val fecha: String = "",              //2026-11-20 (día que usa la sala)
    @SerialName("hora_inicio") val hora_inicio: String = "",  //"11:00"
    @SerialName("hora_fin") val hora_fin: String = "",        //"15:00"
    @SerialName("motivo") val motivo: String = "",
    @SerialName("servicios") val servicios: List<Int> = emptyList()   //id_servicio elegidos
)