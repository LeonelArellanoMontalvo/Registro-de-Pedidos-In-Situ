package com.example.registropedidosapp;

import android.content.Context;
import android.graphics.Color;
import android.graphics.drawable.GradientDrawable;
import android.net.Uri;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ArrayAdapter;
import android.widget.ImageView;
import android.widget.TextView;
import androidx.core.content.ContextCompat;
import java.io.File;
import java.util.List;

public class PedidoAdapter extends ArrayAdapter<Pedido> {

    public PedidoAdapter(Context context, List<Pedido> pedidos) {
        super(context, 0, pedidos);
    }

    @Override
    public View getView(int position, View convertView, ViewGroup parent) {
        Pedido pedido = getItem(position);

        if (convertView == null) {
            // Inflamos tu nuevo diseño personalizado
            convertView = LayoutInflater.from(getContext()).inflate(R.layout.item_pedido, parent, false);
        }

        // Vincular componentes
        ImageView imgMiniatura = convertView.findViewById(R.id.imgPedidoMiniatura);
        TextView txtCliente = convertView.findViewById(R.id.txtClienteItem);
        TextView txtDetalle = convertView.findViewById(R.id.txtDetalleItem);
        TextView txtEstado = convertView.findViewById(R.id.txtEstadoItem);

        // Asignar datos básicos
        txtCliente.setText(pedido.getCliente());
        txtDetalle.setText(pedido.getDetalle() + " (" + pedido.getTipoPago() + ")");
        txtEstado.setText(pedido.getEstado());

        // --- Lógica de Colores Dinámicos ---
        GradientDrawable badgeBackground = (GradientDrawable) txtEstado.getBackground().mutate();
        if ("Sincronizado".equalsIgnoreCase(pedido.getEstado())) {
            badgeBackground.setColor(Color.parseColor("#43A047")); // Verde
        } else {
            badgeBackground.setColor(Color.parseColor("#FB8C00")); // Naranja/Ambar
        }

        if (pedido.getFotoUrl() != null && !pedido.getFotoUrl().isEmpty()) {
            File imgFile = new File(pedido.getFotoUrl());
            if (imgFile.exists()) {
                imgMiniatura.setImageURI(Uri.fromFile(imgFile));
            } else {
                imgMiniatura.setImageResource(android.R.drawable.ic_menu_gallery);
            }
        } else {
            imgMiniatura.setImageResource(android.R.drawable.ic_menu_gallery);
        }

        return convertView;
    }
}