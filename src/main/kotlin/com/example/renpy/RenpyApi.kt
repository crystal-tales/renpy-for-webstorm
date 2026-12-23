package com.example.renpy

import com.google.gson.JsonArray
import com.google.gson.JsonParser

/**
 * Documentación de la API de Ren'Py, cargada una vez desde renpy-api/renpy.json.
 *
 * Formato de cada entrada (array):
 *   [0] módulo  [1] "renpy"/"config"/...  [2] firma  [3] (vacío)  [4] tipo (function/class/var)  [5] documentación
 */
object RenpyApi {

    data class Entry(
        val name: String,       // p. ej. "renpy.Choice" o "config.adjust_attributes"
        val kind: String,       // function, class o var
        val signature: String,  // p. ej. "(value, /, *args, **kwargs)"
        val doc: String,
    )

    /** Secciones del JSON que se ofrecen en el autocompletado. */
    private val SECTIONS = listOf("renpy", "config")

    val entries: List<Entry> by lazy { load() }

    private fun load(): List<Entry> {
        val stream = RenpyApi::class.java.getResourceAsStream("/renpy-api/renpy.json") ?: return emptyList()
        val root = stream.reader(Charsets.UTF_8).use { JsonParser.parseReader(it).asJsonObject }

        val result = ArrayList<Entry>()
        for (section in SECTIONS) {
            val obj = root.getAsJsonObject(section) ?: continue
            for ((name, value) in obj.entrySet()) {
                val arr = value.asJsonArray
                result.add(
                    Entry(
                        name = name,
                        kind = field(arr, 4),
                        signature = field(arr, 2),
                        doc = field(arr, 5),
                    )
                )
            }
        }
        return result
    }

    private fun field(arr: JsonArray, index: Int): String =
        if (index < arr.size() && !arr[index].isJsonNull) arr[index].asString else ""
}
