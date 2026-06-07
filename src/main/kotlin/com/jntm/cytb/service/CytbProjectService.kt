package com.jntm.cytb.service

import com.intellij.notification.NotificationGroupManager
import com.intellij.notification.NotificationType
import com.intellij.openapi.Disposable
import com.intellij.openapi.project.Project
import com.intellij.openapi.util.Disposer
import com.intellij.util.containers.ContainerUtil
import com.jntm.cytb.messages.CytbMessages
import com.jntm.cytb.model.CytbCelebrationListener
import com.jntm.cytb.model.CytbEvent
import com.jntm.cytb.settings.CytbSettingsState
import java.time.Duration

class CytbProjectService(private val project: Project) {
    private val startedAtMillis = System.currentTimeMillis()
    private val listeners = ContainerUtil.createLockFreeCopyOnWriteList<CytbCelebrationListener>()

    var compileSuccessCount: Int = 0
        private set
    var compileFailureCount: Int = 0
        private set
    var runSuccessCount: Int = 0
        private set
    var runFailureCount: Int = 0
        private set
    var lastCelebration: Pair<CytbEvent, String>? = null
        private set
    var lastSuccessfulCelebration: Pair<CytbEvent, String>? = null
        private set

    val practiceDuration: Duration
        get() = Duration.ofMillis((System.currentTimeMillis() - startedAtMillis).coerceAtLeast(0L))

    fun addListener(parentDisposable: Disposable, listener: CytbCelebrationListener) {
        listeners.add(listener)
        Disposer.register(parentDisposable) {
            listeners.remove(listener)
        }
    }

    fun celebrate(event: CytbEvent, message: String = CytbMessages.random(event)) {
        updateCounters(event)
        val displayMessage = if (event == CytbEvent.COMPILE_FAILURE) {
            "你干嘛哎呦，编译失败了。"
        } else {
            message
        }

        lastCelebration = event to displayMessage
        if (event == CytbEvent.COMPILE_SUCCESS || event == CytbEvent.RUN_SUCCESS) {
            lastSuccessfulCelebration = event to displayMessage
        }

        val settings = CytbSettingsState.getInstance()
        if (settings.notificationsEnabled) {
            NotificationGroupManager.getInstance()
                .getNotificationGroup("CYTB.Notifications")
                .createNotification("Chicken You Too Beautiful", displayMessage, NotificationType.INFORMATION)
                .notify(project)
        }

        listeners.forEach { listener -> listener.onCelebration(event, displayMessage) }
    }

    private fun updateCounters(event: CytbEvent) {
        when (event) {
            CytbEvent.COMPILE_SUCCESS -> compileSuccessCount++
            CytbEvent.COMPILE_FAILURE -> compileFailureCount++
            CytbEvent.RUN_SUCCESS -> runSuccessCount++
            CytbEvent.RUN_FAILURE -> runFailureCount++
            CytbEvent.MANUAL -> Unit
        }
    }
}
