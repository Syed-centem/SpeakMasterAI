package com.speakmaster.ai.data.security

import com.russhwolf.settings.Settings

expect class SecureSettingsFactory {
    fun create(): Settings
}
