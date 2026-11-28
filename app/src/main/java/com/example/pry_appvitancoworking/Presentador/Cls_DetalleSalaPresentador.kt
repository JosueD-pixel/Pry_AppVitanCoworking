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
import java.util.Locale

//C02 Detalle de la sala: carga la sala, los 5 días, las horas libres de cada día
//y lleva la cuenta de las horas que el cliente va tocando (mínimo 2 seguidas)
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

    //Toca una hora libre: se agrega si va pegada a las que ya eligió; si toca la
    //primera o la última se quita; si toca una lejos empieza de nuevo desde esa
    fun tocarHora(hora: dataHora) {
        if (!hora.libre) {
            vista.mostrarError("Esa hora está ocupada")
            return
        }
        val h = hora.hora
        if (elegidas.isEmpty()) {
            elegidas.add(h)
        } else {
            val primera = elegidas.min()
            val ultima = elegidas.max()
            when {
                h == primera || h == ultima -> elegidas.remove(h)
                h == ultima + 1 || h == primera - 1 -> elegidas.add(h)
                else -> elegidas = mutableListOf(h)
            }
        }
        elegidas.sort()
        vista.marcarHoras(elegidas.toList())
        actualizarResumen()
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
            vista.mostrarResumen("Toca las horas libres que quieres", "")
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
        hora_cierre = datos.hora_cierre
    )

    private fun calcularDias(cuantos: Int): List<String> {
        val calendario = Calendar.getInstance()
        val lista = mutableListOf<String>()
        repeat(cuantos) {
            lista.add(formatoApi.format(calendario.time))
            calendario.add(Calendar.DAY_OF_MONTH, 1)
        }
        return lista
    }

    private fun dinero(valor: Double): String = "$" + String.format(Locale.US, "%,.0f", valor)
}