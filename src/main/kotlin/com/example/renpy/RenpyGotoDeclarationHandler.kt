package com.example.renpy

import com.intellij.codeInsight.navigation.actions.GotoDeclarationHandler
import com.intellij.openapi.editor.Editor
import com.intellij.psi.PsiElement
import com.intellij.psi.PsiManager

/**
 * Ctrl+clic (Go to Declaration) sobre un identificador de Ren'Py.
 * Va directamente al destino, sin depender del sistema de referencias.
 *
 * Busca, en este orden:
 * 1. etiqueta (label) o variable (define/default) del proyecto
 * 2. clase o función de la API del juego
 */
class RenpyGotoDeclarationHandler : GotoDeclarationHandler {

    override fun getGotoDeclarationTargets(
        sourceElement: PsiElement?,
        offset: Int,
        editor: Editor?,
    ): Array<PsiElement>? {
        val element = sourceElement ?: return null
        if (element.node?.elementType != RenpyTokens.IDENTIFIER) return null

        val name = element.text
        val project = element.project

        RenpyIndexService.getInstance(project).find(name)?.let { target ->
            val psiFile = PsiManager.getInstance(project).findFile(target.file) ?: return null
            val found = psiFile.findElementAt(target.offset) ?: return null
            return arrayOf(found)
        }

        return RenpyGameApiService.getInstance(project).resolveTarget(name)?.let { arrayOf(it) }
    }
}