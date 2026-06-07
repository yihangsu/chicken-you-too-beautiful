package com.jntm.cytb.toolwindow

import com.intellij.openapi.Disposable
import com.intellij.openapi.project.Project
import com.intellij.ui.JBColor
import com.intellij.ui.components.JBCheckBox
import com.intellij.ui.components.JBLabel
import com.intellij.ui.components.JBScrollPane
import com.intellij.util.ui.JBUI
import com.jntm.cytb.background.CytbIdeBackground
import com.jntm.cytb.game.BasketballGamePanel
import com.jntm.cytb.model.CytbCelebrationListener
import com.jntm.cytb.model.CytbEvent
import com.jntm.cytb.service.CytbProjectService
import com.jntm.cytb.settings.CytbSettingsState
import java.awt.BorderLayout
import java.awt.FlowLayout
import java.awt.Font
import java.awt.GridLayout
import javax.swing.JButton
import javax.swing.JComponent
import javax.swing.JPanel
import javax.swing.JSlider
import javax.swing.SwingUtilities
import javax.swing.Timer

class CytbToolWindowPanel(private val project: Project) : Disposable, CytbCelebrationListener {
    private val service = project.getService(CytbProjectService::class.java)
    private val settings = CytbSettingsState.getInstance()
    private val root = JPanel(BorderLayout(0, 10)).apply {
        border = JBUI.Borders.empty(12)
    }
    private val durationLabel = statLabel()
    private val compileLabel = statLabel()
    private val runLabel = statLabel()
    private val statusLabel = JBLabel("\u4eca\u65e5\u7ec3\u4e60\u5df2\u5f00\u59cb\u3002").apply {
        foreground = JBColor.namedColor("Label.infoForeground", JBColor(0x4B6B88, 0xA9C7E8))
    }
    private val settingsStatusLabel = JBLabel("").apply {
        foreground = JBColor.namedColor("Label.infoForeground", JBColor(0x5B6675, 0xAAB4C2))
    }
    private val notificationsEnabled = JBCheckBox("\u53f3\u4e0b\u89d2\u901a\u77e5").apply {
        isSelected = settings.notificationsEnabled
        addActionListener {
            settings.notificationsEnabled = isSelected
            settingsStatusLabel.text = if (isSelected) {
                "\u901a\u77e5\u5df2\u5f00\u542f"
            } else {
                "\u901a\u77e5\u5df2\u5173\u95ed"
            }
        }
    }
    private val backgroundOpacity = JSlider(0, 40, settings.backgroundOpacity).apply {
        majorTickSpacing = 20
        paintTicks = true
        toolTipText = "\u80cc\u666f\u900f\u660e\u5ea6"
        addChangeListener {
            settings.backgroundOpacity = value
            settingsStatusLabel.text = "\u80cc\u666f\u900f\u660e\u5ea6 $value%"
            if (!valueIsAdjusting) {
                CytbIdeBackground.updateOpacityIfInstalled(project, value)
            }
        }
    }
    private val gamePanel = BasketballGamePanel()
    private val statsTimer = Timer(1000) {
        refreshStats()
    }

    val component: JComponent
        get() = root

    init {
        val title = JBLabel("Chicken You Too Beautiful").apply {
            font = font.deriveFont(Font.BOLD, font.size2D + 2.0f)
        }

        val header = JPanel(BorderLayout(8, 8)).apply {
            add(title, BorderLayout.NORTH)
        }

        val stats = JPanel(GridLayout(3, 1, 0, 6)).apply {
            add(durationLabel)
            add(compileLabel)
            add(runLabel)
        }

        val center = JPanel(BorderLayout(0, 10)).apply {
            add(stats, BorderLayout.NORTH)
            add(statusLabel, BorderLayout.SOUTH)
        }

        val controls = JPanel(FlowLayout(FlowLayout.LEFT, 6, 0)).apply {
            add(
                JButton("\u81ea\u52a8\u51fa\u624b").apply {
                    addActionListener { gamePanel.autoShoot() }
                }
            )
            add(
                JButton("\u91cd\u7f6e\u7403\u573a").apply {
                    addActionListener { gamePanel.resetGame() }
                }
            )
        }

        val gameWrap = JPanel(BorderLayout(0, 6)).apply {
            add(gamePanel, BorderLayout.CENTER)
            add(controls, BorderLayout.SOUTH)
        }

        val content = JPanel(BorderLayout(0, 10)).apply {
            add(center, BorderLayout.NORTH)
            add(gameWrap, BorderLayout.CENTER)
            add(createSettingsPanel(), BorderLayout.SOUTH)
        }

        root.add(header, BorderLayout.NORTH)
        root.add(JBScrollPane(content), BorderLayout.CENTER)

        statsTimer.start()
        service.addListener(this, this)
        refreshStats()
        service.lastCelebration?.let { (_, message) ->
            statusLabel.text = message
        }
    }

    override fun onCelebration(event: CytbEvent, message: String) {
        SwingUtilities.invokeLater {
            val successful = event == CytbEvent.COMPILE_SUCCESS || event == CytbEvent.RUN_SUCCESS
            statusLabel.text = message
            if (successful) {
                gamePanel.autoShoot()
            }
            refreshStats()
        }
    }

    override fun dispose() {
        statsTimer.stop()
        gamePanel.dispose()
    }

    private fun refreshStats() {
        val duration = service.practiceDuration
        val hours = duration.toHours()
        val minutes = duration.toMinutes() % 60
        val seconds = duration.seconds % 60

        durationLabel.text = "\u4eca\u65e5\u7ec3\u4e60\u65f6\u957f: %02d:%02d:%02d".format(hours, minutes, seconds)
        compileLabel.text =
            "\u6784\u5efa: \u6210\u529f ${service.compileSuccessCount} / \u5931\u8d25 ${service.compileFailureCount}"
        runLabel.text =
            "\u8fd0\u884c: \u6210\u529f ${service.runSuccessCount} / \u5931\u8d25 ${service.runFailureCount}"
    }

    private fun createSettingsPanel(): JComponent {
        val opacityRow = JPanel(BorderLayout(8, 0)).apply {
            add(JBLabel("\u80cc\u666f"), BorderLayout.WEST)
            add(backgroundOpacity, BorderLayout.CENTER)
        }

        val buttons = JPanel(GridLayout(1, 2, 6, 0)).apply {
            add(
                JButton("\u5e94\u7528").apply {
                    addActionListener {
                        val imagePath = CytbIdeBackground.install(project, backgroundOpacity.value)
                        settings.backgroundOpacity = backgroundOpacity.value
                        settingsStatusLabel.text = "\u5df2\u5e94\u7528: ${imagePath.fileName}"
                    }
                }
            )
            add(
                JButton("\u6e05\u9664").apply {
                    addActionListener {
                        CytbIdeBackground.clear(project)
                        settingsStatusLabel.text = "\u80cc\u666f\u5df2\u6e05\u9664"
                    }
                }
            )
        }

        return JPanel(BorderLayout(0, 6)).apply {
            border = JBUI.Borders.emptyTop(4)
            add(notificationsEnabled, BorderLayout.NORTH)
            add(opacityRow, BorderLayout.CENTER)
            add(
                JPanel(BorderLayout(0, 4)).apply {
                    add(buttons, BorderLayout.NORTH)
                    add(settingsStatusLabel, BorderLayout.SOUTH)
                },
                BorderLayout.SOUTH
            )
        }
    }

    companion object {
        private fun statLabel(): JBLabel =
            JBLabel().apply {
                font = font.deriveFont(Font.BOLD)
            }
    }
}
