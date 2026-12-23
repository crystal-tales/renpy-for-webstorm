package com.example.renpy

import com.intellij.lang.documentation.AbstractDocumentationProvider
import com.intellij.openapi.editor.Editor
import com.intellij.psi.PsiElement
import com.intellij.psi.PsiFile
import com.intellij.openapi.project.Project

/**
 * Quick Documentation (hover / Ctrl+Q) para:
 * - la API oficial de Ren'Py (renpy.json, dentro del plugin)
 * - la API de tu juego (tools/renpy-api-game.json, del proyecto abierto)
 */
class RenpyDocumentationProvider : AbstractDocumentationProvider() {

    override fun getCustomDocumentationElement(
        editor: Editor,
        file: PsiFile,
        contextElement: PsiElement?,
        targetOffset: Int,
    ): PsiElement? {
        if (contextElement == null) return null
        val name = dottedNameAt(contextElement) ?: return null
        val known = RenpyApi.entries.any { it.name == name } ||
            findGameEntry(contextElement.project, name) != null
        return if (known) contextElement else null
    }

    override fun generateDoc(element: PsiElement?, originalElement: PsiElement?): String? {
        val target = element ?: return null
        val name = dottedNameAt(target) ?: return null

        RenpyApi.entries.find { it.name == name }?.let { return renpyDoc(it) }

        return when (val game = findGameEntry(target.project, name)) {
            is GameClass -> classDoc(game)
            is GameFunction -> functionDoc(game)
            else -> null
        }
    }

    /** Clase o función pública del juego con ese nombre, si existe. */
    private fun findGameEntry(project: Project, name: String): Any? {
        val api = RenpyGameApiService.getInstance(project).current() ?: return null
        api.classList.firstOrNull { it.name == name && !it.isPrivate }?.let { return it }
        api.functionList.firstOrNull { it.name == name && !it.isPrivate }?.let { return it }
        return null
    }

    // ------------------------------------------------------------ Ren'Py oficial

    private fun renpyDoc(entry: RenpyApi.Entry): String = buildString {
        append("<b>").append(esc(entry.name)).append("</b>")
        if (entry.kind.isNotEmpty()) append(" <i>(").append(esc(entry.kind)).append(")</i>")
        if (entry.signature.isNotEmpty()) append("<br><code>").append(esc(entry.signature)).append("</code>")
        if (entry.doc.isNotEmpty()) append("<hr><pre>").append(esc(entry.doc)).append("</pre>")
    }

    // ------------------------------------------------------------ Tu juego

    private fun classDoc(c: GameClass): String = buildString {
        append("<b>").append(esc(c.name ?: "")).append("</b> <i>(clase")
        c.module?.let { append(", ").append(esc(it)) }
        append(")</i>")
        c.description?.takeIf { it.isNotEmpty() }?.let { append("<br>").append(esc(it)) }

        val fields = c.fields.orEmpty()
        if (fields.isNotEmpty()) {
            append("<hr><b>Campos</b>")
            appendFieldList(fields)
        }

        val methods = c.methods.orEmpty()
        if (methods.isNotEmpty()) {
            append("<hr><b>Métodos</b><ul>")
            for (m in methods) {
                append("<li><code>").append(esc(m.signature ?: m.name ?: "")).append("</code>")
                m.description?.takeIf { it.isNotEmpty() }?.let { append("<br>").append(esc(it)) }
                append("</li>")
            }
            append("</ul>")
        }
    }

    private fun functionDoc(f: GameFunction): String = buildString {
        append("<b>").append(esc(f.name ?: "")).append("</b> <i>(función")
        f.module?.let { append(", ").append(esc(it)) }
        append(")</i>")
        f.signature?.let { append("<br><code>").append(esc(it)).append("</code>") }
        f.description?.takeIf { it.isNotEmpty() }?.let { append("<br>").append(esc(it)) }

        val params = f.parameters.orEmpty()
        if (params.isNotEmpty()) {
            append("<hr><b>Parámetros</b>")
            appendFieldList(params)
        }

        f.returns?.takeIf { it.isNotEmpty() }?.let { append("<hr><b>Devuelve</b>: ").append(esc(it)) }
        f.errors?.takeIf { it.isNotEmpty() }?.let { append("<br><b>Errores</b>: ").append(esc(it)) }
    }

    private fun StringBuilder.appendFieldList(fields: List<GameField>) {
        append("<ul>")
        for (p in fields) {
            append("<li><code>").append(esc(p.name ?: "")).append("</code>")
            val meta = buildList {
                p.type?.takeIf { it.isNotEmpty() }?.let { add(esc(it)) }
                add(if (p.required) "obligatorio" else "opcional")
                p.default?.takeIf { it.isNotEmpty() }?.let { add("por defecto: " + esc(it)) }
            }
            append(" (").append(meta.joinToString(", ")).append(")")
            p.description?.takeIf { it.isNotEmpty() }?.let { append(": ").append(esc(it)) }
            append("</li>")
        }
        append("</ul>")
    }

    // ------------------------------------------------------------ Utilidades

    /** Nombre con puntos (p. ej. "renpy.Choice") que contiene el elemento. */
    private fun dottedNameAt(element: PsiElement): String? {
        val text = element.containingFile?.text ?: return null
        var start = element.textRange.startOffset
        var end = element.textRange.endOffset
        while (start > 0 && isNamePart(text[start - 1])) start--
        while (end < text.length && isNamePart(text[end])) end++
        return text.substring(start, end).takeIf { it.isNotEmpty() }
    }

    private fun isNamePart(c: Char) = c.isLetterOrDigit() || c == '_' || c == '.'

    private fun esc(s: String) = s.replace("&", "&amp;").replace("<", "&lt;").replace(">", "&gt;")
}