package com.example.registropedidosapp.remote;

import com.example.registropedidosapp.Pedido;
import com.google.gson.annotations.SerializedName;
import retrofit2.Call;
import retrofit2.http.Body;
import retrofit2.http.Header;
import retrofit2.http.POST;

public interface ApiService {
    @POST("auth/login")
    Call<LoginResponse> login(@Body LoginRequest request);

    @POST("orders")
    Call<okhttp3.ResponseBody> enviarPedido(
            @Header("Authorization") String token,
            @Body Pedido request
    );

    @POST("auth/register")
    Call<Void> registrar(@Body LoginRequest request);


    // Clases internas para la estructura del JSON
    class LoginRequest {
        String usuario;
        String contrasena;
        public LoginRequest(String u, String c) { this.usuario = u; this.contrasena = c; }
    }

    class LoginResponse {
        @SerializedName("token")
        String token;
        public String getToken() { return token; }
    }
}