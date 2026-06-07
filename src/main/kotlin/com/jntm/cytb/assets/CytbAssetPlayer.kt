package com.jntm.cytb.assets

import com.intellij.openapi.diagnostic.Logger
import com.intellij.openapi.application.PathManager
import com.jntm.cytb.model.CytbEvent
import java.nio.file.Files
import java.nio.file.Path
import java.nio.file.StandardCopyOption

object CytbAssetPlayer {
    private val log = Logger.getInstance(CytbAssetPlayer::class.java)
    private const val SUCCESS_RESOURCE = "/assets/celebration.png"
    private const val SUCCESS_FILE_NAME = "cytb-celebration.png"
    private const val FAILURE_RESOURCE = "/assets/failure.png"
    private const val FAILURE_FILE_NAME = "cytb-failure.png"

    fun resolveCelebrationImage(): Path? = resolveBundledImage(SUCCESS_RESOURCE, SUCCESS_FILE_NAME)

    fun resolveEventImage(event: CytbEvent): Path? {
        val resource = when (event) {
            CytbEvent.COMPILE_FAILURE,
            CytbEvent.RUN_FAILURE -> FAILURE_RESOURCE
            CytbEvent.COMPILE_SUCCESS,
            CytbEvent.RUN_SUCCESS,
            CytbEvent.MANUAL -> SUCCESS_RESOURCE
        }
        val fileName = when (event) {
            CytbEvent.COMPILE_FAILURE,
            CytbEvent.RUN_FAILURE -> FAILURE_FILE_NAME
            CytbEvent.COMPILE_SUCCESS,
            CytbEvent.RUN_SUCCESS,
            CytbEvent.MANUAL -> SUCCESS_FILE_NAME
        }
        return resolveBundledImage(resource, fileName)
    }

    private fun resolveBundledImage(resourcePath: String, fileName: String): Path? {
        return exportBundledAsset(resourcePath, fileName)
    }

    fun resolveDancerImage(): Path? = null

    fun resolveProgressMascotImage(): Path? = null

    fun playCelebrationSound() = Unit

    private fun exportBundledAsset(resourcePath: String, fileName: String): Path? {
        return try {
            val target = PathManager.getConfigDir().resolve("cytb").resolve(fileName)
            Files.createDirectories(target.parent)

            val input = javaClass.getResourceAsStream(resourcePath) ?: return null
            input.use {
                Files.copy(it, target, StandardCopyOption.REPLACE_EXISTING)
            }

            target
        } catch (exception: Exception) {
            log.warn("Unable to export CYTB asset: $resourcePath", exception)
            null
        }
    }
}
