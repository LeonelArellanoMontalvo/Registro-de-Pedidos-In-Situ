package com.example.registropedidosapp;

import android.content.Context;
import android.database.sqlite.SQLiteDatabase;
import android.database.sqlite.SQLiteOpenHelper;

import androidx.annotation.Nullable;

public class AdminSQLiteOpenHelper extends SQLiteOpenHelper {

    // Nombre y versión de la base de datos
    private static final String DATABASE_NAME = "pedidos_db";
    private static final int DATABASE_VERSION = 1;


    private static final String CREATE_TABLE_PEDIDOS = "CREATE TABLE pedidos (" +
            "id INTEGER PRIMARY KEY AUTOINCREMENT, " +
            "cliente TEXT, " +
            "telefono TEXT, " +
            "direccion TEXT, " +
            "detalle TEXT, " +
            "tipo_pago TEXT, " +
            "foto_path TEXT, " +
            "latitud REAL, " +
            "longitud REAL, " +
            "fecha_creacion TEXT, " +
            "estado TEXT, " +
            "mensaje_error TEXT)";

    public AdminSQLiteOpenHelper(@Nullable Context context) {
        super(context, DATABASE_NAME, null, DATABASE_VERSION);
    }

    @Override
    public void onCreate(SQLiteDatabase db) {
        db.execSQL(CREATE_TABLE_PEDIDOS);
    }

    @Override
    public void onUpgrade(SQLiteDatabase db, int oldVersion, int newVersion) {
        db.execSQL("DROP TABLE IF EXISTS pedidos");
        onCreate(db);
    }
}