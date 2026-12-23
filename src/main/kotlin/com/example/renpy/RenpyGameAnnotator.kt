package com.example.renpy

import com.intellij.lang.annotation.AnnotationHolder
import com.intellij.lang.annotation.Annotator
import com.intellij.lang.annotation.HighlightSeverity
import com.intellij.openapi.editor.DefaultLanguageHighlighterColors
import com.intellij.psi.PsiElement

/**
 * Colorea los identificadores que son clases o funciones públicas de tu juego.
 * El resaltado de sintaxis normal no conoce el proyecto, así que esto se añade encima.
 */
class RenpyGameAnnotator : Annotator {

    override fun annotate(element: PsiElement, holder: AnnotationHolder) {
        if (element.node?.elementType != RenpyTokens.IDENTIFIER) return

        val service = RenpyGameApiService.getInstance(element.project)
        val name = element.text
        val key = when {
            service.findClass(name) != null -> DefaultLanguageHighlighterColors.CLASS_NAME
            service.findFunction(name) != null -> DefaultLanguageHighlighterColors.FUNCTION_CALL
            else -> return
        }

        holder.newSilentAnnotation(HighlightSeverity.INFORMATION)
            .textAttributes(key)
            .create()
    }
}
