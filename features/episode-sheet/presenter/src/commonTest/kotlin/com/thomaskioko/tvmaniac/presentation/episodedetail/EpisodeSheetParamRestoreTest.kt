package com.thomaskioko.tvmaniac.presentation.episodedetail

import com.arkivanov.essenty.statekeeper.SerializableContainer
import com.thomaskioko.tvmaniac.espisodedetails.nav.model.EpisodeSheetParam
import io.kotest.matchers.shouldBe
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.put
import kotlin.test.Test

class EpisodeSheetParamRestoreTest {

    @Test
    fun `should restore the sheet given the saved state still holds a source`() {
        val saved = SerializableContainer(
            value = buildJsonObject {
                put("episodeId", 99)
                put("source", "DISCOVER")
            },
            strategy = JsonObject.serializer(),
        )
        val restored = Json.decodeFromString(
            SerializableContainer.serializer(),
            Json.encodeToString(SerializableContainer.serializer(), saved),
        )

        restored.consume(EpisodeSheetParam.serializer()) shouldBe EpisodeSheetParam(episodeId = 99)
    }
}
