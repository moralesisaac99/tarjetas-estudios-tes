package com.tes.app.core.data.preferences

import android.content.Context
import android.net.Uri
import com.tes.app.core.media.VisualSettings
import com.tes.app.designsystem.card_templates.CardTemplateStyle
import com.tes.app.designsystem.theme.ThemePreset
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

data class AppSettingsState(
    val safFolderUri: String? = null,
    val themePreset: ThemePreset = ThemePreset.SLATE_DARK,
    val cardTemplate: CardTemplateStyle = CardTemplateStyle.EDITORIAL,
    val allowWikimediaAutoFetch: Boolean = true,
    val notificationIntervalMinutes: Long = 120L,
    val syncIntervalHours: Long = 6L,
    val activeCourseFilter: String? = null,
    val lastSyncSummary: String? = null
) {
    fun toVisualSettings(): VisualSettings = VisualSettings(
        allowWikimediaAutoFetch = allowWikimediaAutoFetch
    )
}

class TesPreferences(context: Context) {

    private val prefs = context.getSharedPreferences("tes_prefs", Context.MODE_PRIVATE)
    private val _state = MutableStateFlow(readState())
    val state: StateFlow<AppSettingsState> = _state.asStateFlow()

    fun getSafUri(): Uri? = _state.value.safFolderUri?.let { Uri.parse(it) }

    fun setSafFolderUri(uri: Uri?) {
        prefs.edit().putString(KEY_SAF_URI, uri?.toString()).apply()
        _state.value = readState()
    }

    fun setThemePreset(preset: ThemePreset) {
        prefs.edit().putString(KEY_THEME_PRESET, preset.name).apply()
        _state.value = readState()
    }

    fun setCardTemplate(style: CardTemplateStyle) {
        prefs.edit().putString(KEY_CARD_TEMPLATE, style.name).apply()
        _state.value = readState()
    }

    fun setAllowWikimediaAutoFetch(enabled: Boolean) {
        prefs.edit().putBoolean(KEY_ALLOW_WIKI, enabled).apply()
        _state.value = readState()
    }

    fun setNotificationIntervalMinutes(minutes: Long) {
        prefs.edit().putLong(KEY_NOTIF_INTERVAL_MIN, minutes.coerceAtLeast(15L)).apply()
        _state.value = readState()
    }

    fun setSyncIntervalHours(hours: Long) {
        prefs.edit().putLong(KEY_SYNC_INTERVAL_HOURS, hours.coerceAtLeast(1L)).apply()
        _state.value = readState()
    }

    fun setActiveCourseFilter(course: String?) {
        prefs.edit().putString(KEY_COURSE_FILTER, course?.takeIf { it.isNotBlank() }).apply()
        _state.value = readState()
    }

    fun setLastSyncSummary(summary: String) {
        prefs.edit().putString(KEY_LAST_SYNC_SUMMARY, summary).apply()
        _state.value = readState()
    }

    private fun readState(): AppSettingsState = AppSettingsState(
        safFolderUri = prefs.getString(KEY_SAF_URI, null),
        themePreset = prefs.getString(KEY_THEME_PRESET, null)
            ?.let { runCatching { ThemePreset.valueOf(it) }.getOrNull() }
            ?: ThemePreset.SLATE_DARK,
        cardTemplate = prefs.getString(KEY_CARD_TEMPLATE, null)
            ?.let { runCatching { CardTemplateStyle.valueOf(it) }.getOrNull() }
            ?: CardTemplateStyle.EDITORIAL,
        allowWikimediaAutoFetch = prefs.getBoolean(KEY_ALLOW_WIKI, true),
        notificationIntervalMinutes = prefs.getLong(KEY_NOTIF_INTERVAL_MIN, 120L),
        syncIntervalHours = prefs.getLong(KEY_SYNC_INTERVAL_HOURS, 6L),
        activeCourseFilter = prefs.getString(KEY_COURSE_FILTER, null),
        lastSyncSummary = prefs.getString(KEY_LAST_SYNC_SUMMARY, null)
    )

    companion object {
        private const val KEY_SAF_URI = "saf_folder_uri"
        private const val KEY_THEME_PRESET = "theme_preset"
        private const val KEY_CARD_TEMPLATE = "card_template"
        private const val KEY_ALLOW_WIKI = "allow_wikimedia_auto_fetch"
        private const val KEY_NOTIF_INTERVAL_MIN = "notification_interval_min"
        private const val KEY_SYNC_INTERVAL_HOURS = "sync_interval_hours"
        private const val KEY_COURSE_FILTER = "active_course_filter"
        private const val KEY_LAST_SYNC_SUMMARY = "last_sync_summary"
    }
}
