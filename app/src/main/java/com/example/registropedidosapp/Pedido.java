package com.example.registropedidosapp;

import com.google.gson.annotations.SerializedName;

public class Pedido {

    private int id;

    private String cliente;
    private String telefono;
    private String direccion;
    private String detalle;

    @SerializedName("tipo_pago")
    private String tipoPago;

    private String estado;

    @SerializedName("latitud")
    private double latitud;
    @SerializedName("longitud")
    private double longitud;

    @SerializedName("foto")
    private String fotoUrl;

    public Pedido() {}

    // Getters y Setters
    public int getId() { return id; }
    public void setId(int id) { this.id = id; }

    public String getCliente() { return cliente; }
    public void setCliente(String cliente) { this.cliente = cliente; }

    public String getTelefono() { return telefono; }
    public void setTelefono(String telefono) { this.telefono = telefono; }

    public String getDireccion() { return direccion; }
    public void setDireccion(String direccion) { this.direccion = direccion; }

    public String getDetalle() { return detalle; }
    public void setDetalle(String detalle) { this.detalle = detalle; }

    public String getTipoPago() { return tipoPago; }
    public void setTipoPago(String tipoPago) { this.tipoPago = tipoPago; }

    public String getEstado() { return estado; }
    public void setEstado(String estado) { this.estado = estado; }

    public double getLatitud() { return latitud; }
    public void setLatitud(double latitud) { this.latitud = latitud; }

    public double getLongitud() { return longitud; }
    public void setLongitud(double longitud) { this.longitud = longitud; }

    public String getFotoUrl() { return fotoUrl; }
    public void setFoto(String fotoUrl) { this.fotoUrl = fotoUrl; }
}