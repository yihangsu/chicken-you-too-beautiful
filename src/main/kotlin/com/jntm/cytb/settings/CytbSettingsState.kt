package com.jntm.cytb.settings

import com.intellij.openapi.application.ApplicationManager
import com.intellij.openapi.components.PersistentStateComponent
import com.intellij.openapi.components.State
import com.intellij.openapi.components.Storage
import com.intellij.util.xmlb.XmlSerializerUtil

@State(name = "CytbSettings", storages = [Storage("cytb-settings.xml")])
class CytbSettingsState : PersistentStateComponent<CytbSettingsState> {
    var notificationsEnabled: Boolean = true
    var backgroundOpacity: Int = 14

    override fun getState(): CytbSettingsState {
        normalize()
        return this
    }

    override fun loadState(state: CytbSettingsState) {
        XmlSerializerUtil.copyBean(state, this)
        normalize()
    }

    private fun normalize() {
        backgroundOpacity = backgroundOpacity.coerceIn(0, 40)
    }

    companion object {
        @JvmStatic
        fun getInstance(): CytbSettingsState =
            ApplicationManager.getApplication().getService(CytbSettingsState::class.java)
    }
}
