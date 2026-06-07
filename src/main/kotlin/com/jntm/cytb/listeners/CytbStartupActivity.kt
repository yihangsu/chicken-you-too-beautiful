package com.jntm.cytb.listeners

import com.intellij.execution.ExecutionListener
import com.intellij.execution.ExecutionManager
import com.intellij.execution.process.ProcessHandler
import com.intellij.execution.runners.ExecutionEnvironment
import com.intellij.ide.ui.LafManager
import com.intellij.ide.ui.LafManagerListener
import com.intellij.openapi.compiler.CompilationStatusListener
import com.intellij.openapi.compiler.CompileContext
import com.intellij.openapi.compiler.CompilerTopics
import com.intellij.openapi.project.Project
import com.intellij.openapi.startup.StartupActivity
import com.jntm.cytb.background.CytbIdeBackground
import com.jntm.cytb.model.CytbEvent
import com.jntm.cytb.overlay.CytbCelebrationOverlay
import com.jntm.cytb.progress.CytbProgressBarInstaller
import com.jntm.cytb.service.CytbProjectService

class CytbStartupActivity : StartupActivity.DumbAware {
    override fun runActivity(project: Project) {
        CytbProgressBarInstaller.install()
        CytbIdeBackground.refreshIfInstalled(project)
        val service = project.getService(CytbProjectService::class.java)
        CytbCelebrationOverlay.install(project, service)

        project.messageBus.connect(project).subscribe(
            LafManagerListener.TOPIC,
            object : LafManagerListener {
                override fun lookAndFeelChanged(source: LafManager) {
                    CytbIdeBackground.refreshIfInstalled(project)
                }
            }
        )

        project.messageBus.connect(project).subscribe(
            CompilerTopics.COMPILATION_STATUS,
            object : CompilationStatusListener {
                override fun compilationFinished(
                    aborted: Boolean,
                    errors: Int,
                    warnings: Int,
                    compileContext: CompileContext
                ) {
                    if (aborted) return
                    service.celebrate(
                        if (errors == 0) CytbEvent.COMPILE_SUCCESS else CytbEvent.COMPILE_FAILURE
                    )
                }
            }
        )

        project.messageBus.connect(project).subscribe(
            ExecutionManager.EXECUTION_TOPIC,
            object : ExecutionListener {
                override fun processTerminated(
                    executorId: String,
                    environment: ExecutionEnvironment,
                    handler: ProcessHandler,
                    exitCode: Int
                ) {
                    service.celebrate(
                        if (exitCode == 0) CytbEvent.RUN_SUCCESS else CytbEvent.RUN_FAILURE
                    )
                }
            }
        )
    }
}
