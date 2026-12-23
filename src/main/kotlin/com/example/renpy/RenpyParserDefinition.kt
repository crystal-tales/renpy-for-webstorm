package com.example.renpy

import com.intellij.extapi.psi.ASTWrapperPsiElement
import com.intellij.extapi.psi.PsiFileBase
import com.intellij.lang.ASTNode
import com.intellij.lang.ParserDefinition
import com.intellij.lang.PsiBuilder
import com.intellij.lang.PsiParser
import com.intellij.lexer.Lexer
import com.intellij.openapi.project.Project
import com.intellij.psi.FileViewProvider
import com.intellij.psi.PsiElement
import com.intellij.psi.PsiFile
import com.intellij.psi.TokenType
import com.intellij.psi.tree.IFileElementType
import com.intellij.psi.tree.TokenSet

/** Fichero Ren'Py en el árbol PSI. */
class RenpyFile(viewProvider: FileViewProvider) : PsiFileBase(viewProvider, RenpyLanguage) {
    override fun getFileType() = RenpyFileType
}

/**
 * Parser deliberadamente plano: cada token queda como hoja bajo un único nodo raíz.
 * No hay estructura sintáctica; solo sirve para que el autocompletado tenga PSI sobre el que trabajar.
 */
class RenpyParser : PsiParser {
    override fun parse(root: com.intellij.psi.tree.IElementType, builder: PsiBuilder): ASTNode {
        val marker = builder.mark()
        while (!builder.eof()) {
            builder.advanceLexer()
        }
        marker.done(root)
        return builder.treeBuilt
    }
}

class RenpyParserDefinition : ParserDefinition {

    companion object {
        val FILE: IFileElementType = IFileElementType(RenpyLanguage)
    }

    override fun createLexer(project: Project?): Lexer = RenpyLexer()

    override fun createParser(project: Project?): PsiParser = RenpyParser()

    override fun getFileNodeType(): IFileElementType = FILE

    override fun getWhitespaceTokens(): TokenSet = TokenSet.create(TokenType.WHITE_SPACE)

    override fun getCommentTokens(): TokenSet = TokenSet.create(RenpyTokens.COMMENT)

    override fun getStringLiteralElements(): TokenSet = TokenSet.create(RenpyTokens.STRING)

    override fun createElement(node: ASTNode): PsiElement = ASTWrapperPsiElement(node)

    override fun createFile(viewProvider: FileViewProvider): PsiFile = RenpyFile(viewProvider)
}
