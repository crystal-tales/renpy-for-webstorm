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

        // API de tu juego: tools/renpy-api-game.json del proyecto abierto
        RenpyGameApiService.getInstance(parameters.originalFile.project).current()?.let { api ->
            for (c in api.classList) {
                val name = c.name ?: continue
                if (c.isPrivate) continue
                resultSet.addElement(
                    LookupElementBuilder.create(name)
                        .withTypeText(c.module ?: "juego", true)
                        .withTailText(" (clase)", true)
                )
            }
            for (f in api.functionList) {
                val name = f.name ?: continue
                if (f.isPrivate) continue
                val signature = f.signature ?: name
                resultSet.addElement(
                    LookupElementBuilder.create(name)
                        .withTypeText(f.module ?: "juego", true)
                        .withTailText(signature.removePrefix(name), true)
                )
            }
        }

        // Nombres de parámetros dentro de la llamada a una función o clase del juego
        val callee = calleeBeforeCaret(textBeforeCaret)
        if (callee != null) {
            val service = RenpyGameApiService.getInstance(parameters.originalFile.project)
            val params: List<GameField> =
                service.findFunction(callee)?.parameters
                    ?: service.findClass(callee)?.fields
                    ?: emptyList()
            for (p in params) {
                val pname = p.name ?: continue
                resultSet.addElement(
                    LookupElementBuilder.create("$pname=")
                        .withTypeText(p.type ?: "", true)
                )
            }
        }
    }
}

/**
 * Nombre de la función o clase cuya llamada contiene el cursor, o null.
 * Recorre hacia atrás la línea actual buscando el '(' sin cerrar y lee el identificador que lo precede.
 */
private fun calleeBeforeCaret(textBeforeCaret: String): String? {
    val line = textBeforeCaret.substringAfterLast('\n')
    var depth = 0
    for (i in line.indices.reversed()) {
        when (line[i]) {
            ')' -> depth++
            '(' -> {
                if (depth == 0) {
                    return Regex("([A-Za-z_]\\w*)\\s*$").find(line.substring(0, i))?.groupValues?.get(1)
                }
                depth--
            }
        }
    }
    return null
}