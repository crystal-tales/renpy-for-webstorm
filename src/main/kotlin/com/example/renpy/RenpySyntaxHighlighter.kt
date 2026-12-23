package com.example.renpy

import com.intellij.lexer.Lexer
import com.intellij.openapi.editor.DefaultLanguageHighlighterColors
import com.intellij.openapi.editor.colors.TextAttributesKey
import com.intellij.openapi.fileTypes.SyntaxHighlighter
import com.intellij.openapi.fileTypes.SyntaxHighlighterBase
import com.intellij.openapi.fileTypes.SyntaxHighlighterFactory
import com.intellij.openapi.project.Project
import com.intellij.openapi.vfs.VirtualFile
import com.intellij.psi.TokenType
import com.intellij.psi.tree.IElementType

class RenpySyntaxHighlighter : SyntaxHighlighterBase() {

    override fun getHighlightingLexer(): Lexer = RenpyLexer()

    override fun getTokenHighlights(tokenType: IElementType): Array<TextAttributesKey> =
        pack(ATTRIBUTES[tokenType])

    companion object {
        private val ATTRIBUTES: Map<IElementType, TextAttributesKey> = mapOf(
            RenpyTokens.COMMENT to DefaultLanguageHighlighterColors.LINE_COMMENT,
            RenpyTokens.STRING to DefaultLanguageHighlighterColors.STRING,
            RenpyTokens.NUMBER to DefaultLanguageHighlighterColors.NUMBER,
            RenpyTokens.KEYWORD to DefaultLanguageHighlighterColors.KEYWORD,
            RenpyTokens.BUILTIN to DefaultLanguageHighlighterColors.PREDEFINED_SYMBOL,
            RenpyTokens.OPERATOR to DefaultLanguageHighlighterColors.OPERATION_SIGN,
            RenpyTokens.DOLLAR to DefaultLanguageHighlighterColors.KEYWORD,
            RenpyTokens.OTHER to DefaultLanguageHighlighterColors.IDENTIFIER,
            TokenType.BAD_CHARACTER to DefaultLanguageHighlighterColors.IDENTIFIER,
        )
    }
}

class RenpySyntaxHighlighterFactory : SyntaxHighlighterFactory() {
    override fun getSyntaxHighlighter(project: Project?, virtualFile: VirtualFile?): SyntaxHighlighter =
        RenpySyntaxHighlighter()
}