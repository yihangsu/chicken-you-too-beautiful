package com.jntm.cytb.progress

import com.intellij.ide.ui.laf.darcula.ui.DarculaProgressBarUI
import com.jntm.cytb.assets.CytbAssetPlayer
import java.awt.Graphics
import java.awt.Graphics2D
import java.awt.RenderingHints
import java.nio.file.Path
import javax.swing.ImageIcon
import javax.swing.JComponent
import kotlin.math.abs
import kotlin.math.max
import kotlin.math.min

class CytbProgressBarUI : DarculaProgressBarUI() {
    private var mascotPath: Path? = null
    private var mascotIcon: ImageIcon? = null
    private var bundledMascotLoaded = false

    override fun paintDeterminate(g: Graphics, c: JComponent) {
        super.paintDeterminate(g, c)
        paintMascot(g, c, false)
    }

    override fun paintIndeterminate(g: Graphics, c: JComponent) {
        super.paintIndeterminate(g, c)
        paintMascot(g, c, true)
    }

    private fun paintMascot(graphics: Graphics, component: JComponent, indeterminate: Boolean) {
        val icon = currentMascotIcon() ?: return
        if (icon.iconWidth <= 0 || icon.iconHeight <= 0 || component.width <= 0 || component.height <= 0) return

        val g = graphics.create() as Graphics2D
        try {
            g.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_BILINEAR)

            val insets = progressBar.insets
            val availableWidth = max(1, component.width - insets.left - insets.right)
            val targetHeight = min(24, max(14, component.height + 6))
            val scale = targetHeight.toDouble() / icon.iconHeight.toDouble()
            val targetWidth = max(1, (icon.iconWidth * scale).toInt())
            val x = if (indeterminate) {
                indeterminateX(availableWidth, targetWidth) + insets.left
            } else {
                determinateX(availableWidth, targetWidth) + insets.left
            }
            val y = (component.height - targetHeight) / 2

            g.drawImage(icon.image, x, y, targetWidth, targetHeight, component)
        } finally {
            g.dispose()
        }
    }

    private fun determinateX(availableWidth: Int, iconWidth: Int): Int {
        val percent = progressBar.percentComplete.takeIf { it.isFinite() }?.coerceIn(0.0, 1.0) ?: 0.0
        val fillEnd = (availableWidth * percent).toInt()
        return (fillEnd - iconWidth / 2).coerceIn(0, max(0, availableWidth - iconWidth))
    }

    private fun indeterminateX(availableWidth: Int, iconWidth: Int): Int {
        val travel = max(1, availableWidth - iconWidth)
        val cycle = travel * 2
        val phase = ((System.currentTimeMillis() / 8) % cycle).toInt()
        return if (phase <= travel) phase else travel - abs(phase - travel)
    }

    private fun currentMascotIcon(): ImageIcon? {
        val resolvedPath = CytbAssetPlayer.resolveProgressMascotImage()
        if (resolvedPath != null) {
            if (resolvedPath != mascotPath || bundledMascotLoaded) {
                mascotPath = resolvedPath
                mascotIcon = ImageIcon(resolvedPath.toString())
                bundledMascotLoaded = false
            }
            return mascotIcon
        }

        if (!bundledMascotLoaded || mascotPath != null) {
            mascotPath = resolvedPath
            mascotIcon = javaClass.getResource("/assets/progress-mascot.gif")?.let { ImageIcon(it) }
            bundledMascotLoaded = true
        }
        return mascotIcon
    }

}
