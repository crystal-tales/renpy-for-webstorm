package com.example.renpy

import com.intellij.lexer.LexerBase
import com.intellij.psi.TokenType
import com.intellij.psi.tree.IElementType

/** Tipos de token de Ren'Py. */
object RenpyTokens {
    val COMMENT = IElementType("RENPY_COMMENT", RenpyLanguage)
    val STRING = IElementType("RENPY_STRING", RenpyLanguage)
    val NUMBER = IElementType("RENPY_NUMBER", RenpyLanguage)
    val KEYWORD = IElementType("RENPY_KEYWORD", RenpyLanguage)
    val BUILTIN = IElementType("RENPY_BUILTIN", RenpyLanguage)
    val IDENTIFIER = IElementType("RENPY_IDENTIFIER", RenpyLanguage)
    val OPERATOR = IElementType("RENPY_OPERATOR", RenpyLanguage)
    /** '$' al inicio de línea: en Ren'Py indica una línea de Python. */
    val DOLLAR = IElementType("RENPY_DOLLAR", RenpyLanguage)
    val OTHER = IElementType("RENPY_OTHER", RenpyLanguage)
}

/** Palabras clave de Ren'Py y de Python. Ampliar aquí cuando haga falta. */
object RenpyKeywords {
    val RENPY_STATEMENTS = setOf(
        "label", "jump", "call", "return", "menu", "scene", "show", "hide", "with",
        "play", "stop", "queue", "define", "default", "init", "python", "screen",
        "transform", "image", "say", "voice", "window", "nvl", "extend", "pause",
        "at", "as", "from", "onlayer", "zorder", "behind", "expression", "set",
    )

    val PYTHON_KEYWORDS = setOf(
        "and", "or", "not", "in", "is", "True", "False", "None", "import", "for",
        "if", "elif", "else", "while", "break", "continue", "try", "except",
        "finally", "raise", "assert", "lambda", "global", "nonlocal", "yield",
        "with", "pass", "def", "class", "return", "del", "async", "await",
    )

    val BUILTINS = setOf(
        "renpy", "persistent", "config", "gui", "store", "print", "len", "range",
        "str", "int", "float", "list", "dict", "set", "tuple", "bool",
    )
}

/**
 * Lexer simple: tokeniza todo el buffer de una vez al empezar.
 * Suficiente para resaltado; no mantiene estado entre líneas.
 */
class RenpyLexer : LexerBase() {
    private data class Tok(val type: IElementType, val start: Int, val end: Int)

    private var buffer: CharSequence = ""
    private var bufferEnd = 0
    private val tokens = ArrayList<Tok>()
    private var index = 0

    override fun start(buffer: CharSequence, startOffset: Int, endOffset: Int, initialState: Int) {
        this.buffer = buffer
        this.bufferEnd = endOffset
        this.tokens.clear()
        this.index = 0
        tokenize(startOffset, endOffset)
    }

    override fun getState(): Int = 0

    override fun getTokenType(): IElementType? = tokens.getOrNull(index)?.type

    override fun getTokenStart(): Int = tokens[index].start

    override fun getTokenEnd(): Int = tokens[index].end

    override fun advance() {
        index++
    }

    override fun getBufferSequence(): CharSequence = buffer

    override fun getBufferEnd(): Int = bufferEnd

    private fun tokenize(from: Int, to: Int) {
        var i = from
        while (i < to) {
            val c = buffer[i]
            val start = i
            when {
                c == '#' -> {
                    while (i < to && buffer[i] != '\n') i++
                    add(RenpyTokens.COMMENT, start, i)
                }
                c == '"' || c == '\'' -> {
                    i = scanString(i, to, c)
                    add(RenpyTokens.STRING, start, i)
                }
                c.isWhitespace() -> {
                    while (i < to && buffer[i].isWhitespace()) i++
                    add(TokenType.WHITE_SPACE, start, i)
                }
                c.isDigit() -> {
                    while (i < to && (buffer[i].isLetterOrDigit() || buffer[i] == '.')) i++
                    add(RenpyTokens.NUMBER, start, i)
                }
                c.isLetter() || c == '_' -> {
                    while (i < to && (buffer[i].isLetterOrDigit() || buffer[i] == '_')) i++
                    val word = buffer.subSequence(start, i).toString()
                    val type = when (word) {
                        in RenpyKeywords.RENPY_STATEMENTS, in RenpyKeywords.PYTHON_KEYWORDS -> RenpyTokens.KEYWORD
                        in RenpyKeywords.BUILTINS -> RenpyTokens.BUILTIN
                        else -> RenpyTokens.IDENTIFIER
                    }
                    add(type, start, i)
                }
                c == '$' -> {
                    i++
                    add(RenpyTokens.DOLLAR, start, i)
                }
                "+-*/%=<>!&|^~:.,;()[]{}".indexOf(c) >= 0 -> {
                    i++
                    add(RenpyTokens.OPERATOR, start, i)
                }
                else -> {
                    i++
                    add(RenpyTokens.OTHER, start, i)
                }
            }
        }
    }

    /** Devuelve la posición tras la cadena que empieza en [from]. Respeta escapes y se corta al fin de línea. */
    private fun scanString(from: Int, to: Int, quote: Char): Int {
        var i = from + 1
        while (i < to) {
            val ch = buffer[i]
            if (ch == '\\') {
                i += 2
                continue
            }
            if (ch == quote) return i + 1
            if (ch == '\n') return i
            i++
        }
        return to
    }

    private fun add(type: IElementType, start: Int, end: Int) {
        if (end > start) tokens.add(Tok(type, start, end))
    }
}