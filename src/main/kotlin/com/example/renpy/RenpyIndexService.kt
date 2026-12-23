package com.example.renpy

import com.intellij.openapi.components.Service
import com.intellij.openapi.project.Project
import com.intellij.openapi.vfs.VirtualFile
import com.intellij.psi.search.FileTypeIndex
import com.intellij.psi.search.GlobalSearchScope
import com.intellij.psi.util.CachedValue
import com.intellij.psi.util.CachedValueProvider
import com.intellij.psi.util.CachedValuesManager
import com.intellij.psi.util.PsiModificationTracker
import com.intellij.openapi.components.service

/**
 * Índice de etiquetas (label) y variables (define/default) de los .rpy del proyecto.
 *
 * Se construye una vez y se reconstruye solo cuando cambia algún fichero del proyecto
 * (lo controla PsiModificationTracker), así que Ctrl+clic y hover no vuelven a leer ficheros.
 */
@Service(Service.Level.PROJECT)
class RenpyIndexService(private val project: Project) {

    data class Target(val file: VirtualFile, val offset: Int)

    private class Index(
        val labels: Map<String, Target>,
        val variables: Map<String, Target>,
    )

    private val cached: CachedValue<Index> =
        CachedValuesManager.getManager(project).createCachedValue(
            {
                CachedValueProvider.Result.create(buildIndex(), PsiModificationTracker.MODIFICATION_COUNT)
            },
            false,
        )

    /** Busca primero una etiqueta con ese nombre y, si no existe, una variable. */
    fun find(name: String): Target? {
        val index = cached.value
        return index.labels[name] ?: index.variables[name]
    }

    private fun buildIndex(): Index {
        val labels = HashMap<String, Target>()
        val variables = HashMap<String, Target>()

        val labelRegex = Regex("^[ \\t]*label[ \\t]+([A-Za-z_][\\w]*)\\b", RegexOption.MULTILINE)
        val variableRegex = Regex("^[ \\t]*(?:define|default)[ \\t]+([A-Za-z_][\\w]*)\\b", RegexOption.MULTILINE)

        val files = FileTypeIndex.getFiles(RenpyFileType, GlobalSearchScope.projectScope(project))
        for (vf in files) {
            val text = try {
                String(vf.contentsToByteArray(), vf.charset)
            } catch (e: Exception) {
                continue
            }

            // Primera definición gana: se usa putIfAbsent para no sobrescribir
            for (m in labelRegex.findAll(text)) {
                val group = m.groups[1] ?: continue
                labels.putIfAbsent(group.value, Target(vf, group.range.first))
            }
            for (m in variableRegex.findAll(text)) {
                val group = m.groups[1] ?: continue
                variables.putIfAbsent(group.value, Target(vf, group.range.first))
            }
        }
        return Index(labels, variables)
    }

    companion object {
        fun getInstance(project: Project): RenpyIndexService = project.service()
    }
}
