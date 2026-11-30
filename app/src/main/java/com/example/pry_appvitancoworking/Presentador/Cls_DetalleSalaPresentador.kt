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
//calendario), las horas libres y el rango de horas elegido (mínimo 2 seguidas)
class Cls_DetalleSalaPresentador(private val vista: DetalleSalaActivity) {
    private val modelo = Cls_ModeloDetalleSala()
    private val formatoApi = SimpleDateFormat("yyyy-MM-dd", Locale.US)

    private var sala: dataDetalleSala? = null
    private var dias: List<String> = emptyList()      //2026-11-20, 2026-11-21...
    private var diaElegido = 0
    private var horas: List<dataHora> = emptyList()
    private var elegidas: MutableList<Int> = mutableListOf()   //horas tocadas, siempre seguidas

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

    fun seleccionarDia(posicion: Int) {
        val datos = sala ?: return
        if (posicion < 0 || posicion >= dias.size) return
        diaElegido = posicion
        elegidas.clear()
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
                    if (respuesta.horas_libres == 0) vista.mostrarError(respuesta.mensaje)
                } else {
                    horas = emptyList()
                    vista.mostrarHoras(horas)
                    vista.mostrarError(respuesta.mensaje)
                }
            } catch (e: Exception) {
                vista.mostrarError("Revisa tu conexión a internet")
            }
        }
    }

    //Primer toque = hora de inicio. Segundo toque = hora final: se marcan todas las de en medio.
    //Si ya hay un rango marcado, el siguiente toque empieza uno nuevo.
    //Tocar otra vez la misma hora (cuando solo hay una) la quita.
    fun tocarHora(hora: dataHora) {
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

    //Barra de abajo: "Vie 20/11 · 11:00 a 15:00 (4 h)" y el total con promoción
    private fun actualizarResumen() {
        val datos = sala ?: return
        if (elegidas.isEmpty() || dias.isEmpty()) {
            vista.mostrarResumen("Toca la hora de inicio y la hora final", "")
            return
        }
        val resumen = armarResumen(datos)
        val dia = formatoApi.parse(resumen.fecha) ?: return
        val texto = SimpleDateFormat("EEE dd/MM", Locale.forLanguageTag("es-MX")).format(dia)
            .replaceFirstChar { it.uppercase() }.replace(".", "") +
                " · ${resumen.textoInicio()} a ${resumen.textoFin()} (${resumen.horas()} h)"
        vista.mostrarResumen(texto, dinero(resumen.total()))
    }

    private fun armarResumen(datos: dataDetalleSala) = dataResumenReserva(
        id_sala = datos.id_sala,
        nombre = datos.nombre,
        tipo = datos.tipo,
        capacidad = datos.capacidad,
        imagen = datos.imagenes.firstOrNull() ?: "",
        fecha = dias[diaElegido],
        hora_inicio = elegidas.min(),
        hora_fin = elegidas.max() + 1,
        precio_hora = datos.precio_hora,
        precio_dia = datos.precio_dia,
        descuento_pct = datos.promocion?.descuento ?: 0.0,
        hora_apertura = datos.hora_apertura,
        hora_cierre = datos.hora_cierre,
        servicios = datos.servicios
    )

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