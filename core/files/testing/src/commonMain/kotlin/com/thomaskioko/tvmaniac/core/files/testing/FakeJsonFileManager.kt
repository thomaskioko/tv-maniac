package com.thomaskioko.tvmaniac.core.files.testing

import com.thomaskioko.tvmaniac.core.files.api.JsonFileManager
import kotlin.reflect.KClass

public class FakeJsonFileManager : JsonFileManager {

    private val values = mutableMapOf<String, Any>()

    public fun <T : Any> setFileContent(directoryPath: String, fileName: String, value: T) {
        values[keyOf(directoryPath, fileName)] = value
    }

    override fun <T : Any> writeToFile(directoryPath: String, fileName: String, value: T, type: KClass<T>) {
        values[keyOf(directoryPath, fileName)] = value
    }

    @Suppress("UNCHECKED_CAST")
    override fun <T : Any> getFileContent(directoryPath: String, fileName: String, type: KClass<T>): T? =
        values[keyOf(directoryPath, fileName)] as T?

    private fun keyOf(directoryPath: String, fileName: String): String = "$directoryPath/$fileName"
}
