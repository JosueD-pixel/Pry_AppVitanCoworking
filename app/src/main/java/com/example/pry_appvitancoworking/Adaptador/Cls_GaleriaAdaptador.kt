package com.example.pry_appvitancoworking.Adaptador

import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.ImageView
import androidx.recyclerview.widget.RecyclerView
import com.bumptech.glide.Glide
import com.example.pry_appvitancoworking.R
import com.example.pry_appvitancoworking.Redes.RetrofitCliente

//C02 Galería: fotos de la sala, una por pantalla (se deslizan de lado)
class Cls_GaleriaAdaptador(
    private var listaFotos: List<String>
) : RecyclerView.Adapter<Cls_GaleriaAdaptador.FotoViewHolder>() {

    class FotoViewHolder(itemView: View) : RecyclerView.ViewHolder(itemView) {
        val imgFoto: ImageView = itemView.findViewById(R.id.imgFoto)
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): FotoViewHolder {
        val vista = LayoutInflater.from(parent.context).inflate(R.layout.item_galeria, parent, false)
        return FotoViewHolder(vista)
    }

    override fun onBindViewHolder(holder: FotoViewHolder, position: Int) {
        //La BD guarda la ruta relativa: img/salas/...
        Glide.with(holder.itemView.context)
            .load(RetrofitCliente.urlImagen(listaFotos[position]))
            .placeholder(R.color.grisImagen)
            .error(R.color.grisImagen)
            .centerCrop()
            .into(holder.imgFoto)
    }

    override fun getItemCount(): Int = listaFotos.size

    fun actualizarLista(nuevaLista: List<String>) {
        listaFotos = nuevaLista
        notifyDataSetChanged()
    }
}