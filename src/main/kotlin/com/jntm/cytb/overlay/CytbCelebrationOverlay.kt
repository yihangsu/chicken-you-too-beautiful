package com.jntm.cytb.overlay

import com.intellij.openapi.application.ApplicationManager
import com.intellij.openapi.diagnostic.Logger
import com.intellij.openapi.project.Project
import com.intellij.openapi.util.Disposer
import com.intellij.openapi.wm.WindowManager
import com.jntm.cytb.assets.CytbAssetPlayer
import com.jntm.cytb.model.CytbCelebrationListener
import com.jntm.cytb.model.CytbEvent
import com.jntm.cytb.service.CytbProjectService
import java.awt.BorderLayout
import java.awt.Color
import java.awt.Cursor
import java.awt.Dimension
import java.awt.Image
import java.awt.Window
import java.awt.event.ComponentAdapter
import java.awt.event.ComponentEvent
import java.awt.event.MouseAdapter
import java.awt.event.MouseEvent
import java.util.WeakHashMap
import javax.swing.ImageIcon
import javax.swing.JLabel
import javax.swing.JPanel
import javax.swing.SwingUtilities
import javax.swing.Timer
import javax.swing.JWindow

object CytbCelebrationOverlay {
    private val log = Logger.getInstance(CytbCelebrationOverlay::class.java)
    private const val DISPLAY_MILLIS = 2800
    private const val POPUP_WIDTH = 180
    private const val RIGHT_INSET = 72
    private const val TOP_INSET = 86
    private val handles = WeakHashMap<Project, OverlayHandle>()

    fun install(project: Project, service: CytbProjectService) {
        service.addListener(
            project,
            object : CytbCelebrationListener {
                override fun onCelebration(event: CytbEvent, message: String) {
                    ApplicationManager.getApplication().invokeLater {
                        show(project, event)
                    }
                }
            }
        )

        Disposer.register(project) {
            ApplicationManager.getApplication().invokeLater {
                remove(project)
            }
        }
    }

    private fun show(project: Project, event: CytbEvent) {
        val image = CytbAssetPlayer.resolveEventImage(event) ?: run {
            log.warn("Unable to resolve CYTB popup image for event: $event")
            return
        }
        val owner = resolveOwner(project) ?: run {
            log.warn("Unable to find IDE window for CYTB popup")
            return
        }
        if (!owner.isShowing) {
            log.warn("IDE window is not showing for CYTB popup")
            return
        }

        val icon = ImageIcon(image.toString())
        if (icon.iconWidth <= 0 || icon.iconHeight <= 0) {
            log.warn("Unable to load CYTB popup image: $image")
            return
        }
        val popupSize = popupSize(icon)
        val popupIcon = ImageIcon(icon.image.getScaledInstance(popupSize.width, popupSize.height, Image.SCALE_SMOOTH))

        remove(project)

        val panel = JPanel(BorderLayout()).apply {
            isOpaque = false
            cursor = Cursor.getPredefinedCursor(Cursor.HAND_CURSOR)
            preferredSize = popupSize
            add(JLabel(popupIcon), BorderLayout.CENTER)
            addMouseListener(
                object : MouseAdapter() {
                    override fun mouseClicked(event: MouseEvent) {
                        remove(project)
                    }
                }
            )
        }

        val window = JWindow(owner).apply {
            type = Window.Type.POPUP
            background = Color(0, 0, 0, 0)
            focusableWindowState = false
            setContentPane(panel)
            pack()
        }

        val ownerListener = object : ComponentAdapter() {
            override fun componentMoved(event: ComponentEvent) {
                position(window, owner, popupSize)
            }

            override fun componentResized(event: ComponentEvent) {
                position(window, owner, popupSize)
            }

            override fun componentHidden(event: ComponentEvent) {
                remove(project)
            }
        }
        val timer = Timer(DISPLAY_MILLIS) {
            remove(project)
        }.apply {
            isRepeats = false
        }

        handles[project] = OverlayHandle(window, owner, ownerListener, timer)
        owner.addComponentListener(ownerListener)
        position(window, owner, popupSize)
        window.isVisible = true
        timer.start()
    }

    private fun popupSize(icon: ImageIcon): Dimension {
        val width = minOf(POPUP_WIDTH, icon.iconWidth)
        val height = (icon.iconHeight * (width.toDouble() / icon.iconWidth)).toInt().coerceAtLeast(1)
        return Dimension(width, height)
    }

    private fun resolveOwner(project: Project): Window? =
        WindowManager.getInstance().suggestParentWindow(project)
            ?: WindowManager.getInstance().getIdeFrame(project)?.component?.let { component ->
                SwingUtilities.getWindowAncestor(component)
            }

    private fun position(window: JWindow, owner: Window, size: Dimension) {
        val ownerLocation = owner.locationOnScreen
        val targetX = ownerLocation.x + owner.width - size.width - RIGHT_INSET
        val targetY = ownerLocation.y + TOP_INSET
        val minX = ownerLocation.x + 12
        val maxX = ownerLocation.x + owner.width - size.width - 12
        val minY = ownerLocation.y + 12
        val maxY = ownerLocation.y + owner.height - size.height - 12
        val x = targetX.coerceIn(minX, maxOf(minX, maxX))
        val y = targetY.coerceIn(minY, maxOf(minY, maxY))
        window.setLocation(x, y)
    }

    private fun remove(project: Project) {
        val handle = handles.remove(project) ?: return
        handle.timer.stop()
        handle.owner.removeComponentListener(handle.ownerListener)
        handle.window.isVisible = false
        handle.window.dispose()
    }

    private data class OverlayHandle(
        val window: JWindow,
        val owner: Window,
        val ownerListener: ComponentAdapter,
        val timer: Timer
    )
}
