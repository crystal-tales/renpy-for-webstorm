package com.example.renpy

import com.intellij.icons.AllIcons
import com.intellij.lang.Language
import com.intellij.openapi.fileTypes.LanguageFileType
import javax.swing.Icon

object RenpyLanguage : Language("Ren'Py") {
    private fun readResolve(): Any = RenpyLanguage
}

object RenpyFileType : LanguageFileType(RenpyLanguage) {
    override fun getName(): String = "Ren'Py"
    override fun getDescription(): String = "Ren'Py script"
    override fun getDefaultExtension(): String = "rpy"
    override fun getIcon(): Icon = AllIcons.FileTypes.Text
}
