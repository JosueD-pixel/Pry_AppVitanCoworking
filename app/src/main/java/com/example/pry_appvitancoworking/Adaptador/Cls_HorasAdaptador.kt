package com.example.pry_appvitancoworking.Adaptador

import android.graphics.Paint
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.TextView
import androidx.core.content.ContextCompat
import androidx.recyclerview.widget.RecyclerView
import com.example.pry_appvitancoworking.Modelo.HorariosResponse.dataHora
import com.example.pry_appvitancoworking.R

//C02 Horario disponible: verde = libre, gris tachada = ocupada, azul = elegida
class Cls_HorasAdaptador(
    private var listaHoras: List<dataHora>,
    private val onHoraClick: (dataHora) -> Unit
) : RecyclerView.Adapter<Cls_HorasAdaptador.HoraViewHolder>() {

    private var elegidas: List<Int> = emptyList()

    class HoraViewHolder(itemView: View) : RecyclerView.ViewHolder(itemView) {
        val txtHora: TextView = itemView.findViewById(R.id.txtHora)
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): HoraViewHolder {
        val vista = LayoutInflater.from(parent.context).inflate(R.layout.item_hora, parent, false)
        return HoraViewHolder(vista)
    }

    override fun onBindViewHolder(holder: HoraViewHolder, position: Int) {
        val hora = listaHoras[position]
        val contexto = holder.itemView.context
        holder.txtHora.text = hora.inicio

        when {
            hora.hora in elegidas -> {
                holder.txtHora.setBackgroundResource(R.drawable.bg_hora_elegida)
                holder.txtHora.setTextColor(ContextCompat.getColor(contexto, R.color.white))
                holder.txtHora.paintFlags = holder.txtHora.paintFlags and Paint.STRIKE_THRU_TEXT_FLAG.inv()
            }
            hora.libre -> {
                holder.txtHora.setBackgroundResource(R.drawable.bg_hora_libre)
                holder.txtHora.setTextColor(ContextCompat.getColor(contexto, R.color.verdeHoraTexto))
                holder.txtHora.paintFlags = holder.txtHora.paintFlags and Paint.STRIKE_THRU_TEXT_FLAG.inv()
            }
            else -> {
                holder.txtHora.setBackgroundResource(R.drawable.bg_hora_ocupada)
                holder.txtHora.setTextColor(ContextCompat.getColor(contexto, R.color.grisHoraTexto))
                holder.txtHora.paintFlags = holder.txtHora.paintFlags or Paint.STRIKE_THRU_TEXT_FLAG
            }
        }

        holder.itemView.setOnClickListener { onHoraClick(hora) }
    }

    override fun getItemCount(): Int = listaHoras.size

    //Al cambiar de día llegan horas nuevas y se borra lo elegido
    fun actualizarLista(nuevaLista: List<dataHora>) {
        listaHoras = nuevaLista
        elegidas = emptyList()
        notifyDataSetChanged()
    }

    fun marcarElegidas(horas: List<Int>) {
        elegidas = horas
        notifyDataSetChanged()
    }
}