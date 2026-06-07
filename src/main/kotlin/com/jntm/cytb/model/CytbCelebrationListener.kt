package com.jntm.cytb.model

fun interface CytbCelebrationListener {
    fun onCelebration(event: CytbEvent, message: String)
}
