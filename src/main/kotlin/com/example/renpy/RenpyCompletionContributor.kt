package com.example.renpy

import com.intellij.codeInsight.completion.CompletionContributor
import com.intellij.codeInsight.completion.CompletionParameters
import com.intellij.codeInsight.completion.CompletionProvider
import com.intellij.codeInsight.completion.CompletionResultSet
import com.intellij.codeInsight.completion.CompletionType
import com.intellij.codeInsight.lookup.LookupElementBuilder
import com.intellij.patterns.PlatformPatterns
import com.intellij.util.ProcessingContext

class RenpyCompletionContributor : CompletionContributor() {

    init {
        extend(
            CompletionType.BASIC,
            PlatformPatterns.psiElement().withLanguage(RenpyLanguage),
            RenpyCompletionProvider(),
        )
    }
}

class RenpyCompletionProvider : CompletionProvider<CompletionParameters>() {

    /** Palabra que termina en el cursor, incluyendo puntos para casos como "renpy.Ch". */
    private val prefixRegex = Regex("[\\w.]*$")

    override fun addCompletions(
        parameters: CompletionParameters,
        context: ProcessingContext,
        result: CompletionResultSet,
    ) {
        val textBeforeCaret = parameters.originalFile.text.substring(0, parameters.offset)
        val prefix = prefixRegex.find(textBeforeCaret)?.value ?: ""
        val resultSet = result.withPrefixMatcher(prefix)

        // Palabras clave de sentencias de Ren'Py
        for (word in RenpyKeywords.RENPY_STATEMENTS) {
            resultSet.addElement(
                LookupElementBuilder.create(word)
                    .bold()
                    .withTypeText("Ren'Py")
            )
        }

        // Palabras clave de Python
        for (word in RenpyKeywords.PYTHON_KEYWORDS) {
            resultSet.addElement(
                LookupElementBuilder.create(word)
                    .withTypeText("Python")
            )
        }

        // Funciones, clases y variables de la API de Ren'Py
        for (entry in RenpyApi.entries) {
            val lookup = LookupElementBuilder.create(entry.name)
                .withTypeText(entry.kind, true)
                .withTailText(entry.signature.takeIf { it.isNotEmpty() }?.let { " $it" } ?: "", true)
            resultSet.addElement(lookup)
        }
    }
}
