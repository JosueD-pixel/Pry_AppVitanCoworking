package com.example.pry_appvitancoworking.Modelo

import com.example.pry_appvitancoworking.Redes.RetrofitCliente
import java.io.Serializable

//Luis - C03 Confirmar reserva: manda la reserva a reservar.php
class Cls_ModeloReservar {
    suspend fun reservar(id_usuario: Int, resumen: dataResumenReserva, motivo: String, servicios: List<Int>): ReservarResponse {
        val request = ReservarRequest(
            id_usuario = id_usuario,
            id_sala = resumen.id_sala,
            modalidad = resumen.modalidad,
            fecha = resumen.fecha,
            hora_inicio = resumen.textoInicio(),
            hora_fin = resumen.textoFin(),
            motivo = motivo,
            servicios = servicios
        )
        return RetrofitCliente.apiService.reservar(request)
    }

    //Luis - Lo que el cliente eligió en C02 y se manda a C03 por el Intent.
    //La cotización NO se guarda en la BD: se calcula aquí (reservar.php la vuelve a calcular).
    data class dataResumenReserva(
        val id_sala: Int = 0,
        val nombre: String = "",
        val tipo: String = "",
        val capacidad: Int = 0,
        val imagen: String = "",          //primera foto, ruta relativa
        val modalidad: String = "hora",   //"hora" o "dia"
        val fecha: String = "",           //2026-11-20
        val hora_inicio: Int = 0,         //11 -> 11:00 (por día: hora de apertura)
        val hora_fin: Int = 0,            //15 -> 15:00 (por día: hora de cierre)
        val precio_hora: Double = 0.0,
        val precio_dia: Double = 0.0,
        val descuento_pct: Double = 0.0,  //10.0 = 10 %, 0 si no hay promoción
        val hora_apertura: Int = 9,
        val hora_cierre: Int = 22,
        val servicios: List<DetalleSalaResponse.dataServicio> = emptyList()   //los que se pueden elegir
    ) : Serializable {

        fun horas(): Int = hora_fin - hora_inicio

        //true si el cliente eligió "Por día"
        fun esDiaCompleto(): Boolean = modalidad == "dia"

        //Por día: precio del día. Por hora: horas × precio por hora (sin tope)
        fun subtotal(): Double = if (esDiaCompleto()) precio_dia else horas() * precio_hora

        //Por hora: true si ya sale igual o más caro que el día (para sugerir "Por día")
        fun convieneDia(): Boolean = !esDiaCompleto() && horas() * precio_hora >= precio_dia

        fun descuento(): Double = subtotal() * descuento_pct / 100.0
        //subtotal − % de promoción + servicios (la promoción no aplica a los servicios)
        fun total(costoServicios: Double = 0.0): Double = subtotal() - descuento() + costoServicios
        fun anticipo(costoServicios: Double = 0.0): Double = total(costoServicios) * 0.5     //anticipo del 50 %

        fun textoInicio(): String = String.format("%02d:00", hora_inicio)
        fun textoFin(): String = String.format("%02d:00", hora_fin)
    }
}