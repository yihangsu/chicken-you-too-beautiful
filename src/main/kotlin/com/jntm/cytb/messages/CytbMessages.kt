package com.jntm.cytb.messages

import com.jntm.cytb.model.CytbEvent
import java.util.concurrent.ThreadLocalRandom

object CytbMessages {
    private val compileSuccess = arrayOf(
        "这段很美，构建通过。",
        "舞台灯亮了，编译节拍稳住。",
        "动作卡点成功，代码可以上场。"
    )

    private val compileFailure = arrayOf(
        "动作没跟上节拍，构建失败了。",
        "这次有点跑调，看看错误面板。",
        "篮球偏出篮筐，编译还要再练。"
    )

    private val runSuccess = arrayOf(
        "运行很顺，今天状态在线。",
        "这一段表演丝滑通过。",
        "启动成功，舞台开灯。"
    )

    private val runFailure = arrayOf(
        "运行摔了一下，先扶住异常栈。",
        "这个动作不太美，进程退出了。",
        "节拍断了，看看 Run 窗口。"
    )

    fun random(event: CytbEvent): String = when (event) {
        CytbEvent.COMPILE_SUCCESS -> pick(compileSuccess)
        CytbEvent.COMPILE_FAILURE -> pick(compileFailure)
        CytbEvent.RUN_SUCCESS -> pick(runSuccess)
        CytbEvent.RUN_FAILURE -> pick(runFailure)
        CytbEvent.MANUAL -> "Chicken You Too Beautiful."
    }

    private fun pick(messages: Array<String>): String =
        messages[ThreadLocalRandom.current().nextInt(messages.size)]
}
