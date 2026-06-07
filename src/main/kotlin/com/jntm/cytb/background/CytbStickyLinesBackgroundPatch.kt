package com.jntm.cytb.background

import com.intellij.ide.util.PropertiesComponent
import com.intellij.openapi.editor.colors.ColorKey
import com.intellij.openapi.editor.colors.EditorColors
import com.intellij.openapi.editor.colors.EditorColorsManager
import com.intellij.openapi.editor.ex.EditorSettingsExternalizable
import java.awt.Color

object CytbStickyLinesBackgroundPatch {
    private const val PREVIOUS_VALUE_PREFIX = "cytb.stickyLines.previous."
    private const val PREVIOUS_SET_PREFIX = "cytb.stickyLines.previousSet."
    private const val PREVIOUS_SHOWN_VALUE = "cytb.stickyLines.previousShown"
    private const val PREVIOUS_SHOWN_SET = "cytb.stickyLines.previousShownSet"
    private val transparent = Color(0, 0, 0, 0)
    private val patchedKeys = listOf(
        EditorColors.STICKY_LINES_BACKGROUND,
        EditorColors.STICKY_LINES_HOVERED_COLOR
    )

    fun apply() {
        val scheme = EditorColorsManager.getInstance().globalScheme ?: return
        val properties = PropertiesComponent.getInstance()

        patchedKeys.forEach { key ->
            rememberPreviousColor(properties, scheme.name, key, scheme.getColor(key))
            scheme.setColor(key, transparent)
        }
        disableStickyLines(properties)
    }

    fun restore() {
        val scheme = EditorColorsManager.getInstance().globalScheme ?: return
        val properties = PropertiesComponent.getInstance()

        patchedKeys.forEach { key ->
            restoreColor(properties, scheme.name, key)
        }
        restoreStickyLines(properties)
    }

    private fun disableStickyLines(properties: PropertiesComponent) {
        val settings = EditorSettingsExternalizable.getInstance()
        if (properties.getValue(PREVIOUS_SHOWN_SET) != "true") {
            properties.setValue(PREVIOUS_SHOWN_VALUE, settings.areStickyLinesShown().toString())
            properties.setValue(PREVIOUS_SHOWN_SET, "true")
        }
        settings.setStickyLinesShown(false)
    }

    private fun restoreStickyLines(properties: PropertiesComponent) {
        if (properties.getValue(PREVIOUS_SHOWN_SET) != "true") return

        val previous = properties.getBoolean(PREVIOUS_SHOWN_VALUE, true)
        EditorSettingsExternalizable.getInstance().setStickyLinesShown(previous)
        properties.unsetValue(PREVIOUS_SHOWN_VALUE)
        properties.unsetValue(PREVIOUS_SHOWN_SET)
    }

    private fun rememberPreviousColor(
        properties: PropertiesComponent,
        schemeName: String,
        key: ColorKey,
        color: Color?
    ) {
        val markerKey = markerKey(schemeName, key)
        if (properties.getValue(markerKey) == "true") return

        properties.setValue(valueKey(schemeName, key), color?.toStoredValue() ?: "null")
        properties.setValue(markerKey, "true")
    }

    private fun restoreColor(properties: PropertiesComponent, schemeName: String, key: ColorKey) {
        val markerKey = markerKey(schemeName, key)
        if (properties.getValue(markerKey) != "true") return

        val stored = properties.getValue(valueKey(schemeName, key))
        val color = stored?.toStoredColor()
        EditorColorsManager.getInstance().globalScheme?.setColor(key, color)
        properties.unsetValue(valueKey(schemeName, key))
        properties.unsetValue(markerKey)
    }

    private fun valueKey(schemeName: String, key: ColorKey): String =
        PREVIOUS_VALUE_PREFIX + schemeName + "." + key.externalName

    private fun markerKey(schemeName: String, key: ColorKey): String =
        PREVIOUS_SET_PREFIX + schemeName + "." + key.externalName

    private fun Color.toStoredValue(): String =
        "$red,$green,$blue,$alpha"

    private fun String.toStoredColor(): Color? {
        if (this == "null") return null

        val channels = split(",").mapNotNull { it.toIntOrNull() }
        if (channels.size != 4) return null

        return Color(
            channels[0].coerceIn(0, 255),
            channels[1].coerceIn(0, 255),
            channels[2].coerceIn(0, 255),
            channels[3].coerceIn(0, 255)
        )
    }
}
