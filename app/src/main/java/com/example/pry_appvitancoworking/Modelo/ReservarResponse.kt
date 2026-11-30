package com.example.pry_appvitancoworking.Modelo

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

//Luis - C03 Confirmar reserva: lo que devuelve reservar.php
@Serializable
data class ReservarResponse(
    @SerialName("exito") val exito: Boolean = false,
    @SerialName("mensaje") val mensaje: String = "",
    @SerialName("id_reserva") val id_reserva: Int = 0,
    @SerialName("estado") val estado: String = "",
    @SerialName("modalidad") val modalidad: String = "",
    @SerialName("horas") val horas: Int = 0,
    @SerialName("subtotal") val subtotal: Double = 0.0,
    @SerialName("descuento_pct") val descuento_pct: Double = 0.0,
    @SerialName("descuento") val descuento: Double = 0.0,
    @SerialName("servicios") val servicios: Double = 0.0,        //costo de los servicios extra
    @SerialName("total") val total: Double = 0.0,
    @SerialName("anticipo") val anticipo: Double = 0.0
)