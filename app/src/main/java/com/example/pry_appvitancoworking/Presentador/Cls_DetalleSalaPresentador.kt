package com.example.pry_appvitancoworking.Presentador

import com.example.pry_appvitancoworking.Modelo.Cls_ModeloDetalleSala
import com.example.pry_appvitancoworking.Modelo.DetalleSalaResponse.dataDetalleSala
import com.example.pry_appvitancoworking.Modelo.HorariosResponse.dataHora
import com.example.pry_appvitancoworking.Modelo.Cls_ModeloReservar.dataResumenReserva
import com.example.pry_appvitancoworking.Vista.DetalleSalaActivity
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale

//C02 Detalle de la sala: carga la sala, los 5 días (o los que salen de la fecha del
//calendario), las horas libres y lo que eligió el cliente:
//- Por hora: rango de horas (mínimo 2 seguidas)
//- Por día: el día completo, solo si no tiene ninguna reserva
class Cls_DetalleSalaPresentador(private val vista: DetalleSalaActivity) {
    private val modelo = Cls_ModeloDetalleSala()
    private val formatoApi = SimpleDateFormat("yyyy-MM-dd", Locale.US)

    private var sala: dataDetalleSala? = null
    private var dias: List<String> = emptyList()      //2026-11-20, 2026-11-21...
    private var diaElegido = 0
    private var horas: List<dataHora> = emptyList()
    private var elegidas: MutableList<Int> = mutableListOf()   //horas tocadas, siempre seguidas

    private var modalidad = "hora"     //"hora" o "dia"
    private var cargandoHoras = false  //mientras responde horarios_disponibles.php

    fun iniciar(id_sala: Int) {
        if (id_sala <= 0) {
            vista.mostrarError("No se pudo identificar la sala")
            return
        }
        vista.mostrarCargando(true)
        CoroutineScope(Dispatchers.Main).launch {
            try {
                //1 Pedir la sala a detalle_sala.php
                val respuesta = withContext(Dispatchers.IO) {
                    modelo.obtenerDetalle(id_sala)
                }
                vista.mostrarCargando(false)
                val datos = respuesta.sala
                if (respuesta.exito && datos != null) {
                    sala = datos
                    vista.mostrarSala(datos)
                    vista.mostrarModalidad(modalidad == "dia")
                    //2 Los 5 días a partir de hoy; se selecciona el primero
                    dias = calcularDias(5)
                    vista.mostrarDias(dias)
                    seleccionarDia(0)
                } else {
                    vista.mostrarError(respuesta.mensaje)
                }
            } catch (e: Exception) {
                vista.mostrarCargando(false)
                vista.mostrarError("Revisa tu conexión a internet")
            }
        }
    }

    //Botones Por hora / Por día
    fun cambiarModalidad(porDia: Boolean) {
        val nueva = if (porDia) "dia" else "hora"
        if (nueva == modalidad) return
        modalidad = nueva
        elegidas.clear()
        vista.marcarHoras(elegidas.toList())
        vista.mostrarModalidad(porDia)
        actualizarResumen()
    }

    fun seleccionarDia(posicion: Int) {
        val datos = sala ?: return
        if (posicion < 0 || posicion >= dias.size) return
        diaElegido = posicion
        elegidas.clear()
        horas = emptyList()
        cargandoHoras = true
        vista.marcarDia(posicion)
        actualizarResumen()
        CoroutineScope(Dispatchers.Main).launch {
            try {
                val respuesta = withContext(Dispatchers.IO) {
                    modelo.obtenerHorarios(datos.id_sala, dias[posicion])
                }
                if (respuesta.exito) {
                    horas = respuesta.horas
                    vista.mostrarHoras(horas)
                    //por día no se avisa con Toast: lo dice la tarjeta "Día completo"
                    if (modalidad == "hora" && respuesta.horas_libres == 0) vista.mostrarError(respuesta.mensaje)
                } else {
                    horas = emptyList()
                    vista.mostrarHoras(horas)
                    vista.mostrarError(respuesta.mensaje)
                }
            } catch (e: Exception) {
                vista.mostrarError("Revisa tu conexión a internet")
            } finally {
                cargandoHoras = false
                actualizarResumen()
            }
        }
    }

    //Primer toque = hora de inicio. Segundo toque = hora final: se marcan todas las de en medio.
    //Si ya hay un rango marcado, el siguiente toque empieza uno nuevo.
    //Tocar otra vez la misma hora (cuando solo hay una) la quita.
    fun tocarHora(hora: dataHora) {
        if (modalidad == "dia") return   //por día las horas están ocultas
        if (!hora.libre) {
            vista.mostrarError("Esa hora está ocupada")
            return
        }
        val h = hora.hora
        if (elegidas.size == 1) {
            val inicio = elegidas[0]
            if (h == inicio) {
                elegidas.clear()
            } else {
                val desde = minOf(inicio, h)
                val hasta = maxOf(inicio, h)
                //todas las horas de en medio deben estar libres
                val hayOcupadas = (desde..hasta).any { x -> horas.none { it.hora == x && it.libre } }
                if (hayOcupadas) {
                    vista.mostrarError("Hay horas ocupadas en medio, elige otro rango")
                    return
                }
                elegidas = (desde..hasta).toMutableList()
            }
        } else {
            //no había nada o ya había un rango: empieza de nuevo
            elegidas = mutableListOf(h)
        }
        vista.marcarHoras(elegidas.toList())
        actualizarResumen()
    }

    //Botón del calendario: los 5 días empiezan en la fecha elegida (2026-12-15)
    fun elegirFecha(fecha: String) {
        val dia = formatoApi.parse(fecha) ?: return
        dias = calcularDias(5, dia)
        vista.mostrarDias(dias)
        seleccionarDia(0)
    }

    fun reservar() {
        val datos = sala ?: return
        if (modalidad == "dia") {
            if (cargandoHoras) {
                vista.mostrarError("Espera, estamos revisando el día")
                return
            }
            if (!diaLibre()) {
                vista.mostrarError("Este día ya tiene reservas, elige otro día o reserva por hora")
                return
            }
            vista.abrirConfirmar(armarResumen(datos))
            return
        }
        if (elegidas.isEmpty()) {
            vista.mostrarError("Toca las horas que quieres")
            return
        }
        if (elegidas.size < datos.horas_minimas) {
            vista.mostrarError("La reserva mínima es de ${datos.horas_minimas} horas seguidas")
            return
        }
        vista.abrirConfirmar(armarResumen(datos))
    }

    //El día se puede reservar completo solo si TODAS sus horas están libres
    //(si es hoy y ya pasaron horas, esas salen ocupadas y tampoco se puede)
    private fun diaLibre(): Boolean = horas.isNotEmpty() && horas.all { it.libre }

    //Barra de abajo y tarjeta "Día completo"
    private fun actualizarResumen() {
        val datos = sala ?: return
        if (dias.isEmpty()) return

        if (modalidad == "dia") {
            val resumen = armarResumen(datos)
            val horario = "${resumen.textoInicio()} a ${resumen.textoFin()}"
            when {
                cargandoHoras -> {
                    vista.mostrarDiaCompleto(false, "Revisando el día...", "")
                    vista.mostrarResumen("Revisando el día...", "")
                }
                diaLibre() -> {
                    vista.mostrarDiaCompleto(true, "$horario · día libre", dinero(resumen.total()))
                    vista.mostrarResumen("${textoDia(resumen.fecha)} · Día completo ($horario)", dinero(resumen.total()))
                }
                else -> {
                    vista.mostrarDiaCompleto(false, "Este día ya tiene reservas", "")
                    vista.mostrarResumen("Elige un día sin reservas o reserva por hora", "")
                }
            }
            return
        }

        if (elegidas.isEmpty()) {
            vista.mostrarResumen("Toca la hora de inicio y la hora final", "")
            return
        }
        val resumen = armarResumen(datos)
        var texto = "${textoDia(resumen.fecha)} · ${resumen.textoInicio()} a ${resumen.textoFin()} (${resumen.horas()} h)"
        if (resumen.convieneDia()) texto += "\nTe conviene reservar por día (${dinero(resumen.precio_dia)})"
        vista.mostrarResumen(texto, dinero(resumen.total()))
    }

    private fun armarResumen(datos: dataDetalleSala): dataResumenReserva {
        val porDia = modalidad == "dia"
        return dataResumenReserva(
            id_sala = datos.id_sala,
            nombre = datos.nombre,
            tipo = datos.tipo,
            capacidad = datos.capacidad,
            imagen = datos.imagenes.firstOrNull() ?: "",
            modalidad = modalidad,
            fecha = dias[diaElegido],
            //por día se aparta todo el horario del coworking
            hora_inicio = if (porDia) datos.hora_apertura else elegidas.minOrNull() ?: 0,
            hora_fin = if (porDia) datos.hora_cierre else (elegidas.maxOrNull() ?: -1) + 1,
            precio_hora = datos.precio_hora,
            precio_dia = datos.precio_dia,
            descuento_pct = datos.promocion?.descuento ?: 0.0,
            hora_apertura = datos.hora_apertura,
            hora_cierre = datos.hora_cierre,
            servicios = datos.servicios
        )
    }

    //"2026-11-20" -> "Vie 20/11"
    private fun textoDia(fecha: String): String {
        val dia = formatoApi.parse(fecha) ?: return fecha
        return SimpleDateFormat("EEE dd/MM", Locale.forLanguageTag("es-MX")).format(dia)
            .replaceFirstChar { it.uppercase() }.replace(".", "")
    }

    private fun calcularDias(cuantos: Int, desde: Date = Date()): List<String> {
        val calendario = Calendar.getInstance()
        calendario.time = desde
        val lista = mutableListOf<String>()
        repeat(cuantos) {
            lista.add(formatoApi.format(calendario.time))
            calendario.add(Calendar.DAY_OF_MONTH, 1)
        }
        return lista
    }

    private fun dinero(valor: Double): String = "$" + String.format(Locale.US, "%,.0f", valor)
}