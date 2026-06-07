package com.jntm.cytb.progress

import java.awt.Container
import java.awt.Window
import javax.swing.JProgressBar
import javax.swing.SwingUtilities
import javax.swing.Timer

object CytbProgressBarInstaller {
    @Volatile
    private var installed = false
    private var scanner: Timer? = null

    fun install() {
        if (installed) return

        SwingUtilities.invokeLater {
            if (installed) return@invokeLater
            installed = true
            Window.getWindows().forEach(::updateProgressBars)
            scanner = Timer(1000) {
                Window.getWindows().forEach(::updateProgressBars)
            }.apply {
                isRepeats = true
                start()
            }
        }
    }

    private fun updateProgressBars(container: Container) {
        container.components.forEach { component ->
            if (component is JProgressBar) {
                if (component.ui !is CytbProgressBarUI) {
                    component.setUI(CytbProgressBarUI())
                }
            }
            if (component is Container) {
                updateProgressBars(component)
            }
        }
    }
}
