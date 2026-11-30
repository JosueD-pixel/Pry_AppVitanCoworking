package com.example.pry_appvitancoworking.Modelo

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

//Luis - C02 Detalle de la sala: lo que devuelve detalle_sala.php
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
        //rutas relativas (img/salas/...), se les pone RetrofitCliente.BASE_URL adelante
        @SerialName("imagenes") val imagenes: List<String> = emptyList(),
        @SerialName("mobiliario") val mobiliario: List<dataMobiliario> = emptyList(),
        //null si la sala no tiene promoción activa hoy (dataPromocion ya existe, es de Nathan)
        @SerialName("promocion") val promocion: dataPromocion? = null,
        //null si la sala no tiene video del recorrido
        @SerialName("video") val video: String? = null,
        @SerialName("hora_apertura") val hora_apertura: Int = 9,
        @SerialName("hora_cierre") val hora_cierre: Int = 22,
        @SerialName("horas_minimas") val horas_minimas: Int = 2,
        //servicios extra que el cliente puede agregar (tabla servicios)
        @SerialName("servicios") val servicios: List<dataServicio> = emptyList()
    )

    @Serializable
    data class dataMobiliario(
        @SerialName("id_mobiliario") val id_mobiliario: Int = 0,
        @SerialName("marca") val marca: String? = null,
        @SerialName("nombre") val nombre: String = "",
        @SerialName("descripcion") val descripcion: String? = null
    )

    //java.io.Serializable para que viaje a C03 dentro de dataResumenReserva
    @Serializable
    data class dataServicio(
        @SerialName("id_servicio") val id_servicio: Int = 0,
        @SerialName("nombre") val nombre: String = "",
        @SerialName("costo") val costo: Double = 0.0
    ) : java.io.Serializable
}