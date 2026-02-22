package com.example.registropedidosapp;

import android.content.Context;
import android.content.ContextWrapper;
import android.content.Intent;
import android.graphics.Bitmap;
import android.os.Bundle;
import android.provider.MediaStore;
import android.widget.Button;
import android.widget.EditText;
import android.widget.ImageView;
import android.widget.RadioButton;
import android.widget.RadioGroup;
import android.widget.Toast;
import androidx.annotation.Nullable;
import androidx.appcompat.app.AppCompatActivity;

import com.google.zxing.integration.android.IntentIntegrator;
import com.google.zxing.integration.android.IntentResult;

import android.content.ContentValues;
import android.database.sqlite.SQLiteDatabase;

import java.io.File;
import java.io.FileOutputStream;

public class MenuActivity extends AppCompatActivity {

    private EditText etCliente, etTelefono, etDireccion, etDetalle;
    private RadioGroup rgPago;
    private RadioButton rbEfectivo, rbTransferencia; // Agregados
    private Button btnScanQR, btnFoto, btnGuardar;
    private ImageView ivFoto;

    private com.google.android.gms.location.FusedLocationProviderClient fusedLocationClient;
    private double latitud = 0.0, longitud = 0.0;
    private String currentPhotoPath = ""; // Variable para guardar la ruta de la foto
    private static final int REQUEST_IMAGE_CAPTURE = 1;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_menu);

        // 1. Vinculación
        etCliente = findViewById(R.id.etCliente);
        etTelefono = findViewById(R.id.etTelefono);
        etDireccion = findViewById(R.id.etDireccion);
        etDetalle = findViewById(R.id.etDetalle);
        rgPago = findViewById(R.id.rgPago);
        rbEfectivo = findViewById(R.id.rbEfectivo);
        rbTransferencia = findViewById(R.id.rbTransferencia);
        btnScanQR = findViewById(R.id.btnScanQR);
        btnFoto = findViewById(R.id.btnFoto);
        btnGuardar = findViewById(R.id.btnGuardar);
        ivFoto = findViewById(R.id.ivFoto);

        fusedLocationClient = com.google.android.gms.location.LocationServices.getFusedLocationProviderClient(this);



        // 2. Eventos
        btnScanQR.setOnClickListener(v -> {
            IntentIntegrator integrator = new IntentIntegrator(MenuActivity.this);
            integrator.setDesiredBarcodeFormats(IntentIntegrator.QR_CODE);
            integrator.setPrompt("Escaneando QR del Cliente");
            integrator.setCameraId(0);
            integrator.setBeepEnabled(true);
            integrator.setBarcodeImageEnabled(true);
            integrator.setOrientationLocked(true);
            integrator.initiateScan();
        });

        btnFoto.setOnClickListener(v -> abrirCamara());

        btnGuardar.setOnClickListener(v -> {
            AdminSQLiteOpenHelper admin = new AdminSQLiteOpenHelper(this);
            SQLiteDatabase db = admin.getWritableDatabase();

            ContentValues registro = new ContentValues();
            registro.put("cliente", etCliente.getText().toString());
            registro.put("telefono", etTelefono.getText().toString());
            registro.put("direccion", etDireccion.getText().toString());
            registro.put("detalle", etDetalle.getText().toString());

            String pago = rbEfectivo.isChecked() ? "Efectivo" : "Transferencia";
            registro.put("tipo_pago", pago);
            registro.put("foto_path", currentPhotoPath);
            registro.put("latitud", latitud);
            registro.put("longitud", longitud);
            registro.put("estado", "Pendiente");


            db.insert("pedidos", null, registro);
            db.close();

            Toast.makeText(this, "Pedido guardado localmente (Offline)", Toast.LENGTH_LONG).show();
            finish();
        });

        if (latitud == 0.0) {
            Toast.makeText(this, "Esperando señal de GPS...", Toast.LENGTH_SHORT).show();
            obtenerUbicacion(); // Reintentar capturar
            return; // No dejar guardar hasta que haya coordenadas
        }
    }

    private void obtenerUbicacion() {
        if (androidx.core.app.ActivityCompat.checkSelfPermission(this, android.Manifest.permission.ACCESS_FINE_LOCATION) != android.content.pm.PackageManager.PERMISSION_GRANTED) {
            androidx.core.app.ActivityCompat.requestPermissions(this, new String[]{android.Manifest.permission.ACCESS_FINE_LOCATION}, 100);
            return;
        }
        fusedLocationClient.getLastLocation().addOnSuccessListener(this, location -> {
            if (location != null) {
                // Asignar a las variables globales de la clase
                this.latitud = location.getLatitude();
                this.longitud = location.getLongitude();
                Toast.makeText(this, "Coordenadas: " + latitud + ", " + longitud, Toast.LENGTH_SHORT).show();
            } else {
                Toast.makeText(this, "No se pudo obtener ubicación. Intente de nuevo.", Toast.LENGTH_SHORT).show();
            }
        });
    }

    private void abrirCamara() {
        Intent takePictureIntent = new Intent(MediaStore.ACTION_IMAGE_CAPTURE);
        if (takePictureIntent.resolveActivity(getPackageManager()) != null) {
            startActivityForResult(takePictureIntent, REQUEST_IMAGE_CAPTURE);
        }
    }

    @Override
    protected void onActivityResult(int requestCode, int resultCode, @Nullable Intent data) {
        IntentResult result = IntentIntegrator.parseActivityResult(requestCode, resultCode, data);

        if (result != null && result.getContents() != null) {
            // Maneja QR
            parsearDatosQR(result.getContents());
        } else if (requestCode == REQUEST_IMAGE_CAPTURE && resultCode == RESULT_OK && data != null) {
            // Maneja FOTO
            Bundle extras = data.getExtras();
            Bitmap imageBitmap = (Bitmap) extras.get("data");
            ivFoto.setImageBitmap(imageBitmap);

            this.currentPhotoPath = guardarImagenLocal(imageBitmap);
            Toast.makeText(this, "Foto guardada localmente", Toast.LENGTH_SHORT).show();
        } else {
            super.onActivityResult(requestCode, resultCode, data);
        }
    }

    private void parsearDatosQR(String contenidoQR) {
        try {
            String[] partes = contenidoQR.split("\\|");
            for (String parte : partes) {
                if (parte.startsWith("CLIENTE=")) etCliente.setText(parte.replace("CLIENTE=", ""));
                else if (parte.startsWith("TEL=")) etTelefono.setText(parte.replace("TEL=", ""));
                else if (parte.startsWith("DIR=")) etDireccion.setText(parte.replace("DIR=", ""));
            }
        } catch (Exception e) {
            Toast.makeText(this, "QR Inválido", Toast.LENGTH_SHORT).show();
        }
    }

    private String guardarImagenLocal(Bitmap bitmap) {
        ContextWrapper cw = new ContextWrapper(getApplicationContext());
        File directory = cw.getDir("fotos_pedidos", Context.MODE_PRIVATE);
        File file = new File(directory, "foto_" + System.currentTimeMillis() + ".jpg");

        try (FileOutputStream fos = new FileOutputStream(file)) {
            bitmap.compress(Bitmap.CompressFormat.JPEG, 90, fos);
            return file.getAbsolutePath(); // Retorna la ruta completa: /data/user/0/...
        } catch (Exception e) {
            e.printStackTrace();
            return "";
        }
    }
}