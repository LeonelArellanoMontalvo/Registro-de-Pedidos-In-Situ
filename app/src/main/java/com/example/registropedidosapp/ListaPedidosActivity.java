package com.example.registropedidosapp;

import android.content.ContentValues;
import android.content.Context;
import android.content.Intent;
import android.content.SharedPreferences;
import android.database.Cursor;
import android.database.sqlite.SQLiteDatabase;
import android.os.Bundle;
import android.widget.Button;
import android.widget.ImageButton;
import android.widget.ListView;
import android.widget.Toast;
import androidx.appcompat.app.AppCompatActivity;
import com.example.registropedidosapp.remote.ApiService;
import java.util.ArrayList;
import java.util.List;
import retrofit2.Retrofit;
import retrofit2.converter.gson.GsonConverterFactory;
import android.widget.TextView;
import android.widget.ImageView;
import android.view.View;
import java.io.File;
import android.net.Uri;
import androidx.appcompat.app.AlertDialog;

public class ListaPedidosActivity extends AppCompatActivity {

    private ListView lvPedidos;
    private Button btnSincronizar;
    private List<Pedido> listaPedidos;
    private PedidoAdapter adapter;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_lista_pedidos);

        // 1. PRIMERO: Vincular TODOS los componentes
        lvPedidos = findViewById(R.id.lvPedidos);
        btnSincronizar = findViewById(R.id.btnSincronizar);
        com.google.android.material.floatingactionbutton.FloatingActionButton fab = findViewById(R.id.fabNuevoPedido);

        // 2. SEGUNDO: Cargar los datos iniciales
        cargarPedidosDesdeSQLite();

        // --- NUEVO: Configurar el click para ver detalles ---
        lvPedidos.setOnItemClickListener((parent, view, position, id) -> {
            Pedido seleccionado = listaPedidos.get(position);
            mostrarDialogoDetalles(seleccionado);
        });

        // 3. TERCERO: Configurar los clicks (Listeners)
        fab.setOnClickListener(v -> {
            Intent intent = new Intent(ListaPedidosActivity.this, MenuActivity.class);
            startActivity(intent);
        });

        btnSincronizar.setOnClickListener(v -> sincronizarPedidos());

        Button btnExportar = findViewById(R.id.btnExportarCSV);
        btnExportar.setOnClickListener(v -> exportarA_CSV());

        ImageButton btnLogout = findViewById(R.id.btnLogout);
        btnLogout.setOnClickListener(v -> {
            // 1. Limpiar SharedPreferences (para que no guarde el token si lo usas)
            SharedPreferences pref = getSharedPreferences("AppPrefs", Context.MODE_PRIVATE);
            pref.edit().clear().apply();

            // 2. Regresar al Login y limpiar el historial de pantallas
            Intent intent = new Intent(ListaPedidosActivity.this, MainActivity.class);
            intent.setFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TASK);
            startActivity(intent);
            finish();
        });
    }

    private void cargarPedidosDesdeSQLite() {
        listaPedidos = new ArrayList<>();
        AdminSQLiteOpenHelper admin = new AdminSQLiteOpenHelper(this);
        SQLiteDatabase db = admin.getReadableDatabase();

        Cursor fila = db.rawQuery("SELECT * FROM pedidos", null);

        if (fila.moveToFirst()) {
            // Obtenemos los índices de las columnas una sola vez para mayor eficiencia
            int idIdx = fila.getColumnIndex("id");
            int clienteIdx = fila.getColumnIndex("cliente");
            int telefonoIdx = fila.getColumnIndex("telefono");
            int direccionIdx = fila.getColumnIndex("direccion");
            int detalleIdx = fila.getColumnIndex("detalle");
            int pagoIdx = fila.getColumnIndex("tipo_pago");
            int fotoIdx = fila.getColumnIndex("foto_path");
            int latIdx = fila.getColumnIndex("latitud");
            int lonIdx = fila.getColumnIndex("longitud");
            int estadoIdx = fila.getColumnIndex("estado");

            do {
                Pedido p = new Pedido();
                p.setId(fila.getInt(idIdx));
                p.setCliente(fila.getString(clienteIdx));
                p.setTelefono(fila.getString(telefonoIdx));
                p.setDireccion(fila.getString(direccionIdx));
                p.setDetalle(fila.getString(detalleIdx));
                p.setTipoPago(fila.getString(pagoIdx));
                p.setFoto(fila.getString(fotoIdx));
                p.setLatitud(fila.getDouble(latIdx));
                p.setLongitud(fila.getDouble(lonIdx));
                p.setEstado(fila.getString(estadoIdx));

                listaPedidos.add(p);
            } while (fila.moveToNext());
        }
        fila.close();
        db.close();

        adapter = new PedidoAdapter(this, listaPedidos);
        lvPedidos.setAdapter(adapter);
    }

    // --- NUEVO MÉTODO: Mostrar la ventana flotante ---
    private void mostrarDialogoDetalles(Pedido p) {
        AlertDialog.Builder builder = new AlertDialog.Builder(this);
        View layout = getLayoutInflater().inflate(R.layout.dialog_detalles, null);

        TextView tvInfo = layout.findViewById(R.id.tvDetalleInfo);
        ImageView ivDetalle = layout.findViewById(R.id.ivDetalleFoto);

        String detallesString = "👤 Cliente: " + p.getCliente() + "\n" +
                "📞 Tel: " + p.getTelefono() + "\n" +
                "📍 Dirección: " + p.getDireccion() + "\n" +
                "📝 Detalle: " + p.getDetalle() + "\n" +
                "💳 Pago: " + p.getTipoPago() + "\n" +
                "📡 GPS: " + p.getLatitud() + ", " + p.getLongitud();

        tvInfo.setText(detallesString);

        // Cargar imagen desde la ruta local si existe
        if (p.getFotoUrl() != null && !p.getFotoUrl().isEmpty()) {
            File imgFile = new File(p.getFotoUrl());
            if (imgFile.exists()) {
                ivDetalle.setImageURI(Uri.fromFile(imgFile));
            } else {
                ivDetalle.setImageResource(android.R.drawable.ic_menu_gallery); // Icono por defecto
            }
        }

        builder.setView(layout)
                .setPositiveButton("Cerrar", (dialog, which) -> dialog.dismiss())
                .show();
    }



// Asegúrate de tener este import al inicio de tu archivo:
// import okhttp3.ResponseBody;

    private void sincronizarPedidos() {
        // 1. Mostrar mensaje de "Cargando"
        android.app.ProgressDialog progressDialog = new android.app.ProgressDialog(this);
        progressDialog.setMessage("Sincronizando pedidos con el servidor...");
        progressDialog.setCancelable(false);
        progressDialog.show();

        SharedPreferences pref = getSharedPreferences("AppPrefs", Context.MODE_PRIVATE);
        String token = "Bearer " + pref.getString("token", "");

        boolean hayPendientes = false;
        for (Pedido p : listaPedidos) {
            if ("Pendiente".equals(p.getEstado())) {
                hayPendientes = true;
                break;
            }
        }

        if (!hayPendientes) {
            progressDialog.dismiss();
            Toast.makeText(this, "No hay pedidos pendientes por sincronizar", Toast.LENGTH_SHORT).show();
            return;
        }

        // Configuración de Retrofit con tu URL de Render
        Retrofit retrofit = new Retrofit.Builder()
                .baseUrl("https://backend-pedidos-9bku.onrender.com/")
                .addConverterFactory(GsonConverterFactory.create())
                .build();

        ApiService api = retrofit.create(ApiService.class);
        AdminSQLiteOpenHelper admin = new AdminSQLiteOpenHelper(this);
        SQLiteDatabase db = admin.getWritableDatabase();

        final int[] pendientesPorProcesar = {0};
        for (Pedido p : listaPedidos) if ("Pendiente".equals(p.getEstado())) pendientesPorProcesar[0]++;

        for (Pedido p : listaPedidos) {
            if ("Pendiente".equals(p.getEstado())) {
                // CAMBIO AQUÍ: Usamos okhttp3.ResponseBody en lugar de Void
                api.enviarPedido(token, p).enqueue(new retrofit2.Callback<okhttp3.ResponseBody>() {
                    @Override
                    public void onResponse(retrofit2.Call<okhttp3.ResponseBody> call, retrofit2.Response<okhttp3.ResponseBody> response) {
                        pendientesPorProcesar[0]--;

                        if (response.isSuccessful()) {
                            // Si el código es 200 o 201 (Éxito)
                            ContentValues v = new ContentValues();
                            v.put("estado", "Sincronizado");
                            db.update("pedidos", v, "id=?", new String[]{String.valueOf(p.getId())});

                            runOnUiThread(() -> {
                                Toast.makeText(ListaPedidosActivity.this, "Sincronizado: " + p.getCliente(), Toast.LENGTH_SHORT).show();
                                cargarPedidosDesdeSQLite();
                            });
                        } else {
                            // Si el código es 404, 401, 500, etc.
                            android.util.Log.e("SYNC_ERROR", "Código de error: " + response.code());
                            runOnUiThread(() ->
                                    Toast.makeText(ListaPedidosActivity.this, "Error " + response.code() + " en: " + p.getCliente(), Toast.LENGTH_SHORT).show()
                            );
                        }

                        if (pendientesPorProcesar[0] == 0) progressDialog.dismiss();
                    }

                    @Override
                    public void onFailure(retrofit2.Call<okhttp3.ResponseBody> call, Throwable t) {
                        pendientesPorProcesar[0]--;
                        android.util.Log.e("SYNC_ERROR", "Fallo total: " + t.getMessage());

                        runOnUiThread(() -> {
                            Toast.makeText(ListaPedidosActivity.this, "Fallo de red: " + t.getMessage(), Toast.LENGTH_SHORT).show();
                            if (pendientesPorProcesar[0] == 0) progressDialog.dismiss();
                        });
                    }
                });
            }
        }
    }

    @Override
    protected void onResume() {
        super.onResume();
        // Esto hace que cada vez que regreses a esta pantalla, se vuelvan a leer los datos de SQLite
        cargarPedidosDesdeSQLite();
    }

    private void exportarA_CSV() {
        if (listaPedidos == null || listaPedidos.isEmpty()) {
            Toast.makeText(this, "No hay pedidos registrados para exportar", Toast.LENGTH_SHORT).show();
            return; // Salimos del método
        }

        File directorio = getExternalFilesDir(null);
        String nombreArchivo = "pedidos_exportados.csv";
        File archivo = new File(directorio, nombreArchivo);

        try {
            java.io.FileWriter writer = new java.io.FileWriter(archivo);
            // Cabecera del CSV
            writer.append("ID,Cliente,Telefono,Direccion,Pago,Estado,Latitud,Longitud\n");

            for (Pedido p : listaPedidos) {
                writer.append(String.valueOf(p.getId())).append(",");
                writer.append(p.getCliente()).append(",");
                writer.append(p.getTelefono()).append(",");
                writer.append(p.getDireccion().replace(",", " ")).append(","); // Evitar romper el CSV
                writer.append(p.getTipoPago()).append(",");
                writer.append(p.getEstado()).append(",");
                writer.append(String.valueOf(p.getLatitud())).append(",");
                writer.append(String.valueOf(p.getLongitud())).append("\n");
            }

            writer.flush();
            writer.close();

            Toast.makeText(this, "CSV guardado en: " + archivo.getAbsolutePath(), Toast.LENGTH_LONG).show();

            // Compartir el archivo automáticamente
            compartirArchivoCSV(archivo);

        } catch (java.io.IOException e) {
            Toast.makeText(this, "Error al exportar: " + e.getMessage(), Toast.LENGTH_SHORT).show();
        }
    }

    private void compartirArchivoCSV(File file) {
        Uri path = androidx.core.content.FileProvider.getUriForFile(this, getPackageName() + ".provider", file);
        Intent intent = new Intent(Intent.ACTION_SEND);
        intent.setType("text/csv");
        intent.putExtra(Intent.EXTRA_STREAM, path);
        intent.addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION);
        startActivity(Intent.createChooser(intent, "Enviar reporte por..."));
    }
}