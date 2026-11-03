package com.example.backendcursos.database;

import android.content.ContentValues;
import android.content.Context;
import android.database.Cursor;
import android.database.sqlite.SQLiteDatabase;
import android.database.sqlite.SQLiteOpenHelper;

import androidx.annotation.Nullable;

import com.example.backendcursos.models.Curso;

public class DatabaseHelper extends SQLiteOpenHelper {

    public static final String DATABASE_NAME = "cursos_local.db";
    public static final String TABLE_NAME = "Curso_local_table";
    public static final String COL_1 = "ID";
    public static final String COL_2 = "NOMBRE";
    public static final String COL_3 = "DESCRIPCION";
    public static final String COL_4 = "DOCENTE_ID";

    public DatabaseHelper(@Nullable Context context) {
        super(context, DATABASE_NAME, null, 1);
    }

    @Override
    public void onCreate(SQLiteDatabase db) {
        db.execSQL("create table " + TABLE_NAME + " (ID INTEGER PRIMARY KEY AUTOINCREMENT, " +
                "NOMBRE TEXT, DESCRIPCION TEXT, DOCENTE_ID INTEGER)");
    }

    @Override
    public void onUpgrade(SQLiteDatabase db, int oldVersion, int newVersion) {
        db.execSQL("DROP TABLE IF EXISTS " + TABLE_NAME);
        onCreate(db);
    }

    // INSERT: ContentValues + insert()
    public boolean insertarCurso(Curso curso) {
        SQLiteDatabase db = this.getWritableDatabase();
        ContentValues contentValues = new ContentValues();
        contentValues.put(COL_2, curso.getNombre());
        contentValues.put(COL_3, curso.getDescripcion());
        contentValues.put(COL_4, curso.getDocenteId());

        long result = db.insert(TABLE_NAME, null, contentValues);
        return result != -1;
    }

    // SELECT: rawQuery() + Cursor
    public Cursor obtenerCursos() {
        SQLiteDatabase db = this.getReadableDatabase();
        return db.rawQuery("select * from " + TABLE_NAME, null);
    }
}