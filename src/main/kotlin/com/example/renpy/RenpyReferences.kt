package com.example.renpy

import com.intellij.openapi.util.TextRange
import com.intellij.patterns.PlatformPatterns
import com.intellij.psi.PsiElement
import com.intellij.psi.PsiManager
import com.intellij.psi.PsiReference
import com.intellij.psi.PsiReferenceBase
import com.intellij.psi.PsiReferenceContributor
import com.intellij.psi.PsiReferenceProvider
import com.intellij.psi.PsiReferenceRegistrar
import com.intellij.util.ProcessingContext

/**
 * Referencia desde un identificador a su definición en el proyecto:
 * - "label nombre:" para jump/call
 * - "define nombre = ..." o "default nombre = ..." para variables
 * - clases y funciones de la API del juego
 *
 * La búsqueda usa RenpyIndexService, así que no vuelve a leer ficheros.
 */
class RenpyNameReference(element: PsiElement) :
    PsiReferenceBase<PsiElement>(element, TextRange(0, element.textLength), false) {

    private val name = element.text

    override fun resolve(): PsiElement? {
        val project = element.project

        RenpyIndexService.getInstance(project).find(name)?.let { target ->
            val psiFile = PsiManager.getInstance(project).findFile(target.file) ?: return null
            return psiFile.findElementAt(target.offset)
        }
        // Si no es etiqueta ni variable, puede ser una clase o función de la API del juego
        return RenpyGameApiService.getInstance(project).resolveTarget(name)
    }

    // Sin autocompletado de referencias: el autocompletado de palabras clave ya lo cubre.
    override fun getVariants(): Array<Any> = emptyArray()
}

class RenpyReferenceContributor : PsiReferenceContributor() {
    override fun registerReferenceProviders(registrar: PsiReferenceRegistrar) {
        registrar.registerReferenceProvider(
            PlatformPatterns.psiElement(RenpyTokens.IDENTIFIER),
            object : PsiReferenceProvider() {
                override fun getReferencesByElement(
                    element: PsiElement,
                    context: ProcessingContext,
                ): Array<PsiReference> = arrayOf(RenpyNameReference(element))
            },
        )
    }
}