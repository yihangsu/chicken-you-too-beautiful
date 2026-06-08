package com.jntm.cytb.background

import com.intellij.ide.util.PropertiesComponent
import com.intellij.openapi.application.PathManager
import com.intellij.openapi.project.Project
import com.intellij.openapi.project.ProjectManager
import com.intellij.openapi.wm.impl.IdeBackgroundUtil
import com.intellij.ui.JBColor
import com.jntm.cytb.settings.CytbSettingsState
import java.nio.file.Files
import java.nio.file.Path
import java.nio.file.StandardCopyOption

object CytbIdeBackground {
    private const val RESOURCE_PATH = "/assets/ide-background.png"
    private const val LIGHT_RESOURCE_PATH = "/assets/ide-background-light.png"
    private const val EXPORTED_FILE_NAME = "cytb-ide-background.png"
    private const val EXPORTED_LIGHT_FILE_NAME = "cytb-ide-background-light.png"
    private const val LEGACY_RESOURCE_FILE_NAME = "ide-background.png"
    private const val PREVIOUS_VALUE_PREFIX = "cytb.background.previous."
    private const val PREVIOUS_SET_PREFIX = "cytb.background.previousSet."

    fun install(
        project: Project?,
        opacityPercent: Int = CytbSettingsState.getInstance().backgroundOpacity
    ): Path {
        val imagePath = exportBackgroundImage()
        val spec = "${imagePath.toBackgroundPath()},${effectiveOpacity(opacityPercent)},SCALE,CENTER"

        setBackground(PropertiesComponent.getInstance(), spec)
        targetProjects(project).forEach { setBackground(PropertiesComponent.getInstance(it), spec) }
        CytbStickyLinesBackgroundPatch.apply()
        IdeBackgroundUtil.resetBackgroundImagePainters()

        return imagePath
    }

    fun clear(project: Project?) {
        restoreBackground(PropertiesComponent.getInstance())
        targetProjects(project).forEach { restoreBackground(PropertiesComponent.getInstance(it)) }
        CytbStickyLinesBackgroundPatch.restore()
        IdeBackgroundUtil.resetBackgroundImagePainters()
    }

    fun updateOpacityIfInstalled(project: Project?, opacityPercent: Int) {
        if (isInstalled(project)) {
            install(project, opacityPercent)
        }
    }

    fun refreshIfInstalled(project: Project?) {
        if (isInstalled(project)) {
            install(project)
        }
    }

    fun isInstalled(project: Project?): Boolean {
        if (hasCytbBackground(PropertiesComponent.getInstance())) return true
        return targetProjects(project).any { hasCytbBackground(PropertiesComponent.getInstance(it)) }
    }

    private fun exportBackgroundImage(): Path {
        val resourcePath = if (isDarkTheme()) RESOURCE_PATH else LIGHT_RESOURCE_PATH
        val fileName = if (isDarkTheme()) EXPORTED_FILE_NAME else EXPORTED_LIGHT_FILE_NAME
        val target = PathManager.getConfigDir().resolve("cytb").resolve(fileName)
        Files.createDirectories(target.parent)

        val input = javaClass.getResourceAsStream(resourcePath)
            ?: error("Bundled background resource not found: $resourcePath")

        input.use {
            Files.copy(it, target, StandardCopyOption.REPLACE_EXISTING)
        }

        return target
    }

    private fun effectiveOpacity(opacityPercent: Int): Int {
        val bounded = opacityPercent.coerceIn(0, 40)
        if (bounded == 0 || isDarkTheme()) return bounded
        return bounded.coerceAtLeast(24)
    }

    private fun isDarkTheme(): Boolean = !JBColor.isBright()

    private fun setBackground(properties: PropertiesComponent, spec: String) {
        rememberPreviousValue(properties, IdeBackgroundUtil.EDITOR_PROP)
        rememberPreviousValue(properties, IdeBackgroundUtil.FRAME_PROP)
        properties.setValue(IdeBackgroundUtil.EDITOR_PROP, spec)
        properties.setValue(IdeBackgroundUtil.FRAME_PROP, spec)
    }

    private fun restoreBackground(properties: PropertiesComponent) {
        restoreValue(properties, IdeBackgroundUtil.EDITOR_PROP)
        restoreValue(properties, IdeBackgroundUtil.FRAME_PROP)
    }

    private fun hasCytbBackground(properties: PropertiesComponent): Boolean =
        listOf(IdeBackgroundUtil.EDITOR_PROP, IdeBackgroundUtil.FRAME_PROP)
            .any { key -> isCytbBackgroundSpec(properties.getValue(key)) }

    private fun rememberPreviousValue(properties: PropertiesComponent, key: String) {
        val markerKey = PREVIOUS_SET_PREFIX + key
        if (properties.getValue(markerKey) == "true") return

        val currentValue = properties.getValue(key) ?: ""
        val previousValue = if (isCytbBackgroundSpec(currentValue)) "" else currentValue
        properties.setValue(PREVIOUS_VALUE_PREFIX + key, previousValue)
        properties.setValue(markerKey, "true")
    }

    private fun isCytbBackgroundSpec(value: String?): Boolean =
        value?.let {
            it.contains(EXPORTED_FILE_NAME) ||
                it.contains(EXPORTED_LIGHT_FILE_NAME) ||
                it.contains(LEGACY_RESOURCE_FILE_NAME)
        } == true

    private fun restoreValue(properties: PropertiesComponent, key: String) {
        val markerKey = PREVIOUS_SET_PREFIX + key
        if (properties.getValue(markerKey) != "true") {
            return
        }

        val previousValue = properties.getValue(PREVIOUS_VALUE_PREFIX + key) ?: ""
        if (previousValue.isBlank()) {
            properties.unsetValue(key)
        } else {
            properties.setValue(key, previousValue)
        }
        properties.unsetValue(PREVIOUS_VALUE_PREFIX + key)
        properties.unsetValue(markerKey)
    }

    private fun targetProjects(project: Project?): List<Project> =
        if (project != null && !project.isDisposed) {
            listOf(project)
        } else {
            ProjectManager.getInstance().openProjects.filterNot { it.isDisposed }
        }

    private fun Path.toBackgroundPath(): String =
        toAbsolutePath().normalize().toString().replace('\\', '/')
}
