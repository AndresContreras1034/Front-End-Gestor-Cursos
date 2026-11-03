package com.example.backendcursos.utils;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;

/** Lectura tolerante de JsonObject: prueba varias claves y nunca lanza excepciones. */
public final class JsonLeniente {

    private JsonLeniente() {}

    public static JsonObject obj(JsonObject o, String clave) {
        if (o == null) return new JsonObject();
        JsonElement e = o.get(clave);
        return e != null && e.isJsonObject() ? e.getAsJsonObject() : new JsonObject();
    }

    public static JsonArray arr(JsonObject o, String clave) {
        if (o == null) return new JsonArray();
        JsonElement e = o.get(clave);
        return e != null && e.isJsonArray() ? e.getAsJsonArray() : new JsonArray();
    }

    public static String str(JsonObject o, String... claves) {
        if (o == null) return null;
        for (String c : claves) {
            JsonElement e = o.get(c);
            if (e != null && e.isJsonPrimitive()) return e.getAsString();
        }
        return null;
    }

    public static Integer entero(JsonObject o, String... claves) {
        if (o == null) return null;
        for (String c : claves) {
            JsonElement e = o.get(c);
            if (e != null && e.isJsonPrimitive()) {
                try {
                    return e.getAsInt();
                } catch (Exception ignorada) {
                    // siguiente clave
                }
            }
        }
        return null;
    }

    public static boolean bool(JsonObject o, String clave) {
        if (o == null) return false;
        JsonElement e = o.get(clave);
        try {
            return e != null && e.isJsonPrimitive() && e.getAsBoolean();
        } catch (Exception ex) {
            return false;
        }
    }
}
