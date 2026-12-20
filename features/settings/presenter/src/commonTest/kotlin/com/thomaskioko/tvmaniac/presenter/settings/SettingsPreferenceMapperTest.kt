package com.thomaskioko.tvmaniac.presenter.settings

import com.thomaskioko.tvmaniac.datastore.api.AutoBackupInterval
import com.thomaskioko.tvmaniac.datastore.api.DiscoverSection
import com.thomaskioko.tvmaniac.datastore.api.PosterCornerStyle
import com.thomaskioko.tvmaniac.datastore.api.PosterWidth
import com.thomaskioko.tvmaniac.settings.presenter.model.SettingsBackupInterval
import com.thomaskioko.tvmaniac.settings.presenter.model.SettingsDiscoverSection
import com.thomaskioko.tvmaniac.settings.presenter.model.SettingsPosterCornerStyle
import com.thomaskioko.tvmaniac.settings.presenter.model.SettingsPosterWidth
import com.thomaskioko.tvmaniac.settings.presenter.toAutoBackupInterval
import com.thomaskioko.tvmaniac.settings.presenter.toDiscoverSection
import com.thomaskioko.tvmaniac.settings.presenter.toPosterCornerStyle
import com.thomaskioko.tvmaniac.settings.presenter.toPosterWidth
import com.thomaskioko.tvmaniac.settings.presenter.toSettingsBackupInterval
import com.thomaskioko.tvmaniac.settings.presenter.toSettingsDiscoverSection
import com.thomaskioko.tvmaniac.settings.presenter.toSettingsPosterCornerStyle
import com.thomaskioko.tvmaniac.settings.presenter.toSettingsPosterWidth
import io.kotest.matchers.shouldBe
import kotlin.test.Test

internal class SettingsPreferenceMapperTest {

    @Test
    fun `should keep each poster width given the stored width`() {
        PosterWidth.entries.map { it.toSettingsPosterWidth() } shouldBe listOf(
            SettingsPosterWidth.COMPACT,
            SettingsPosterWidth.STANDARD,
            SettingsPosterWidth.COMFORTABLE,
            SettingsPosterWidth.LARGE,
        )
    }

    @Test
    fun `should keep each poster width given the picked width`() {
        SettingsPosterWidth.entries.map { it.toPosterWidth() } shouldBe listOf(
            PosterWidth.COMPACT,
            PosterWidth.STANDARD,
            PosterWidth.COMFORTABLE,
            PosterWidth.LARGE,
        )
    }

    @Test
    fun `should keep the poster scale given each stored width`() {
        PosterWidth.entries.map { it.toSettingsPosterWidth().scale } shouldBe PosterWidth.entries.map { it.scale }
    }

    @Test
    fun `should keep the entry name given each stored width`() {
        PosterWidth.entries.map { it.toSettingsPosterWidth().name } shouldBe PosterWidth.entries.map { it.name }
    }

    @Test
    fun `should keep each corner style given the stored style`() {
        PosterCornerStyle.entries.map { it.toSettingsPosterCornerStyle() } shouldBe listOf(
            SettingsPosterCornerStyle.SHARP,
            SettingsPosterCornerStyle.CLASSIC,
            SettingsPosterCornerStyle.ROUNDED,
            SettingsPosterCornerStyle.PILL,
        )
    }

    @Test
    fun `should keep each corner style given the picked style`() {
        SettingsPosterCornerStyle.entries.map { it.toPosterCornerStyle() } shouldBe listOf(
            PosterCornerStyle.SHARP,
            PosterCornerStyle.CLASSIC,
            PosterCornerStyle.ROUNDED,
            PosterCornerStyle.PILL,
        )
    }

    @Test
    fun `should keep the corner radius given each stored style`() {
        PosterCornerStyle.entries.map { it.toSettingsPosterCornerStyle().cornerRadius } shouldBe
            PosterCornerStyle.entries.map { it.cornerRadius }
    }

    @Test
    fun `should keep the entry name given each stored style`() {
        PosterCornerStyle.entries.map { it.toSettingsPosterCornerStyle().name } shouldBe PosterCornerStyle.entries.map { it.name }
    }

    @Test
    fun `should keep each backup interval given the stored interval`() {
        AutoBackupInterval.entries.map { it.toSettingsBackupInterval() } shouldBe listOf(
            SettingsBackupInterval.DAILY,
            SettingsBackupInterval.WEEKLY,
            SettingsBackupInterval.FORTNIGHTLY,
            SettingsBackupInterval.MONTHLY,
        )
    }

    @Test
    fun `should keep each backup interval given the picked interval`() {
        SettingsBackupInterval.entries.map { it.toAutoBackupInterval() } shouldBe listOf(
            AutoBackupInterval.DAILY,
            AutoBackupInterval.WEEKLY,
            AutoBackupInterval.FORTNIGHTLY,
            AutoBackupInterval.MONTHLY,
        )
    }

    @Test
    fun `should keep the day count given each stored backup interval`() {
        AutoBackupInterval.entries.map { it.toSettingsBackupInterval().days } shouldBe
            AutoBackupInterval.entries.map { it.days }
    }

    @Test
    fun `should keep the entry name given each stored interval`() {
        AutoBackupInterval.entries.map { it.toSettingsBackupInterval().name } shouldBe AutoBackupInterval.entries.map { it.name }
    }

    @Test
    fun `should keep each discover section given the stored section`() {
        DiscoverSection.entries.map { it.toSettingsDiscoverSection() } shouldBe listOf(
            SettingsDiscoverSection.START_WATCHING,
            SettingsDiscoverSection.TRENDING_TODAY,
            SettingsDiscoverSection.UPCOMING,
            SettingsDiscoverSection.POPULAR,
            SettingsDiscoverSection.TOP_RATED,
        )
    }

    @Test
    fun `should keep each discover section given the toggled section`() {
        SettingsDiscoverSection.entries.map { it.toDiscoverSection() } shouldBe listOf(
            DiscoverSection.START_WATCHING,
            DiscoverSection.TRENDING_TODAY,
            DiscoverSection.UPCOMING,
            DiscoverSection.POPULAR,
            DiscoverSection.TOP_RATED,
        )
    }

    @Test
    fun `should keep the entry name given each stored section`() {
        DiscoverSection.entries.map { it.toSettingsDiscoverSection().name } shouldBe DiscoverSection.entries.map { it.name }
    }
}
