package com.example.renpy

import com.google.gson.Gson
import com.google.gson.annotations.SerializedName
import com.intellij.openapi.components.Service
import com.intellij.openapi.components.service
import com.intellij.openapi.diagnostic.Logger
import com.intellij.openapi.project.Project
import com.intellij.openapi.vfs.LocalFileSystem
import com.intellij.psi.PsiElement
import com.intellij.psi.PsiManager
import java.io.File

/*
 * Modelo de renpy-api-game.json, generado por tools/build_game_api.py.
 * Gson rellena los campos por nombre; por eso todos son nullables o tienen valor por defecto.
 */

class GameSource {
    var file: String? = null
    var line: Int = 0
}

class GameField {
    var name: String? = null
    var type: String? = null
    var required: Boolean = false
    var default: String? = null
    var description: String? = null
}

class GameMethod {
    var name: String? = null
    var signature: String? = null
    var description: String? = null
    var parameters: List<GameField>? = null
    var returns: String? = null
}

class GameClass {
    var name: String? = null
    var module: String? = null
    @SerializedName("private")
    var isPrivate: Boolean = false
    var description: String? = null
    var source: GameSource? = null
    var fields: List<GameField>? = null
    var methods: List<GameMethod>? = null
}

class GameFunction {
    var name: String? = null
    var signature: String? = null
    var module: String? = null
    @SerializedName("private")
    var isPrivate: Boolean = false
    var description: String? = null
    var parameters: List<GameField>? = null
    var returns: String? = null
    var errors: String? = null
    var source: GameSource? = null
}

class GameApi {
    var classes: List<GameClass>? = null
    var functions: List<GameFunction>? = null

    val classList: List<GameClass> get() = classes.orEmpty()
    val functionList: List<GameFunction> get() = functions.orEmpty()
}

/**
 * Lee tools/renpy-api-game.json de la raíz del proyecto (o renpy-api-game.json si no existe la anterior).
 *
 * Comprueba la fecha de modificación del fichero en cada consulta. Si ha cambiado, lo vuelve a leer.
 * Así, al regenerar el JSON con el script, el plugin usa la versión nueva sin reiniciar WebStorm.
 */
@Service(Service.Level.PROJECT)
class RenpyGameApiService(private val project: Project) {

    private val log = Logger.getInstance(RenpyGameApiService::class.java)

    private var loadedFile: File? = null
    private var loadedStamp = -1L
    private var loadedApi: GameApi? = null

    /** API del juego vigente, o null si no hay fichero o no se puede leer. */
    @Synchronized
    fun current(): GameApi? {
        val base = project.basePath ?: return null
        val file = CANDIDATES.map { File(base, it) }.firstOrNull { it.isFile }

        if (file == null) {
            loadedFile = null
            loadedStamp = -1L
            loadedApi = null
            return null
        }

        val stamp = file.lastModified()
        if (file != loadedFile || stamp != loadedStamp) {
            loadedApi = try {
                file.reader(Charsets.UTF_8).use { Gson().fromJson(it, GameApi::class.java) }
            } catch (e: Exception) {
                log.warn("No se pudo leer ${file.path}: ${e.message}")
                null
            }
            loadedFile = file
            loadedStamp = stamp
        }
        return loadedApi
    }

    /** Clase pública del juego con ese nombre, o null. */
    fun findClass(name: String): GameClass? =
        current()?.classList?.firstOrNull { it.name == name && !it.isPrivate }

    /** Función pública del juego con ese nombre, o null. */
    fun findFunction(name: String): GameFunction? =
        current()?.functionList?.firstOrNull { it.name == name && !it.isPrivate }

    /**
     * Elemento PSI donde está definido el nombre en el código fuente del juego (para Ctrl+clic).
     * Usa el fichero y la línea del JSON; si el nombre aparece en esa línea, posiciona el cursor sobre él.
     */
    fun resolveTarget(name: String): PsiElement? {
        val base = project.basePath ?: return null
        val source = findClass(name)?.source ?: findFunction(name)?.source ?: return null
        val relative = source.file ?: return null

        val vf = LocalFileSystem.getInstance().findFileByIoFile(File(base, relative)) ?: return null
        val psiFile = PsiManager.getInstance(project).findFile(vf) ?: return null
        val text = psiFile.text

        // Inicio de la línea indicada (líneas numeradas desde 1)
        var lineStart = 0
        var line = 1
        while (line < source.line) {
            val newline = text.indexOf('\n', lineStart)
            if (newline < 0) break
            lineStart = newline + 1
            line++
        }
        val lineEnd = text.indexOf('\n', lineStart).let { if (it < 0) text.length else it }
        val inLine = text.substring(lineStart, lineEnd).indexOf(name)
        val offset = if (inLine >= 0) lineStart + inLine else lineStart

        return psiFile.findElementAt(offset) ?: psiFile
    }

    companion object {
        /** Rutas buscadas dentro del proyecto, por orden de preferencia. */
        val CANDIDATES = listOf("tools/renpy-api-game.json", "renpy-api-game.json")

        fun getInstance(project: Project): RenpyGameApiService = project.service()
    }
}