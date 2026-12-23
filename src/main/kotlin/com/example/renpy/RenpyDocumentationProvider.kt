package com.example.renpy

import com.intellij.lang.documentation.AbstractDocumentationProvider
import com.intellij.openapi.editor.Editor
import com.intellij.psi.PsiElement
import com.intellij.psi.PsiFile

/**
 * Muestra la documentación de renpy.json al pasar el ratón (Quick Documentation)
 * sobre nombres como renpy.Choice o config.adjust_attributes.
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
        return if (RenpyApi.entries.any { it.name == name }) contextElement else null
    }

    override fun generateDoc(element: PsiElement?, originalElement: PsiElement?): String? {
        val target = element ?: return null
        val name = dottedNameAt(target) ?: return null
        val entry = RenpyApi.entries.find { it.name == name } ?: return null

        return buildString {
            append("<b>").append(escape(entry.name)).append("</b>")
            if (entry.kind.isNotEmpty()) append(" <i>(").append(escape(entry.kind)).append(")</i>")
            if (entry.signature.isNotEmpty()) {
                append("<br><code>").append(escape(entry.signature)).append("</code>")
            }
            if (entry.doc.isNotEmpty()) {
                append("<hr><pre>").append(escape(entry.doc)).append("</pre>")
            }
        }
    }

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

    private fun escape(s: String) = s.replace("&", "&amp;").replace("<", "&lt;").replace(">", "&gt;")
}
