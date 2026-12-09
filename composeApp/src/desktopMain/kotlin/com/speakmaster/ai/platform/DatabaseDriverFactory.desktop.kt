package com.speakmaster.ai.data.db

import app.cash.sqldelight.db.SqlDriver
import app.cash.sqldelight.driver.jdbc.sqlite.JdbcSqliteDriver
import com.speakmaster.ai.db.SpeakMasterDatabase
import java.io.File

actual class DatabaseDriverFactory {
    actual fun createDriver(): SqlDriver {
        val dir = File(System.getProperty("user.home"), ".speakmaster")
        if (!dir.exists()) dir.mkdirs()
        val dbFile = File(dir, "speakmaster.db")
        val exists = dbFile.exists()
        val driver = JdbcSqliteDriver("jdbc:sqlite:${dbFile.absolutePath}")
        if (!exists) {
            SpeakMasterDatabase.Schema.create(driver)
        }
        return driver
    }
}
