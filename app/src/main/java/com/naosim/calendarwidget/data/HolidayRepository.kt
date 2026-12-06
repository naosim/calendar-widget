package com.naosim.calendarwidget.data

import android.content.Context
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import kotlinx.serialization.builtins.ListSerializer
import kotlinx.serialization.json.Json
import java.io.File
import java.time.YearMonth

/**
 * 祝日データの読み書きを担当するリポジトリ。
 *
 * 日本の祝日: assets/holidays.json (アプリに同梱。年1回のアプリ更新で更新する)
 * オリジナル休日: filesDir/custom_holidays.json
 */
class HolidayRepository(private val context: Context) {

    private val json = Json {
        ignoreUnknownKeys = true
        isLenient = true
    }

    private val customFile = File(context.filesDir, CUSTOM_FILE_NAME)

    // ---- 日本の祝日 ----

    /** アプリに同梱された日本の祝日データを読み込む。 */
    suspend fun loadJapaneseHolidays(): JapaneseHolidayData = withContext(Dispatchers.IO) {
        val assetText = runCatching {
            context.assets.open(ASSET_FILE_NAME).bufferedReader().use { it.readText() }
        }.getOrNull() ?: return@withContext JapaneseHolidayData()

        runCatching { json.decodeFromString<JapaneseHolidayData>(assetText) }
            .getOrElse { JapaneseHolidayData() }
    }

    // ---- オリジナル休日 ----

    suspend fun loadCustomHolidays(): List<CustomHoliday> = withContext(Dispatchers.IO) {
        mutex.withLock {
            if (!customFile.exists()) return@withLock emptyList()
            runCatching {
                json.decodeFromString<List<CustomHoliday>>(customFile.readText())
            }.getOrElse { emptyList() }
        }
    }

    suspend fun addCustomHoliday(holiday: CustomHoliday): List<CustomHoliday> =
        withContext(Dispatchers.IO) {
            mutex.withLock {
                val updated = readCustomHolidays().filterNot { it.id == holiday.id } + holiday
                saveCustomHolidaysLocked(updated)
                updated
            }
        }

    suspend fun deleteCustomHoliday(id: String): List<CustomHoliday> =
        withContext(Dispatchers.IO) {
            mutex.withLock {
                val updated = readCustomHolidays().filterNot { it.id == id }
                saveCustomHolidaysLocked(updated)
                updated
            }
        }

    /** 対象年月の休日 (日本 + オリジナル) をマージして返す。 */
    suspend fun holidaysForMonth(yearMonth: YearMonth): Map<java.time.LocalDate, DayHoliday> {
        val japanese = loadJapaneseHolidays().toDateMap()
        val custom = loadCustomHolidays()
        return HolidayMerger.merge(yearMonth, japanese, custom)
    }

    private fun readCustomHolidays(): List<CustomHoliday> =
        if (!customFile.exists()) emptyList()
        else runCatching {
            json.decodeFromString<List<CustomHoliday>>(customFile.readText())
        }.getOrElse { emptyList() }

    private fun saveCustomHolidaysLocked(holidays: List<CustomHoliday>) {
        writeAtomically(customFile, json.encodeToString(ListSerializer(CustomHoliday.serializer()), holidays))
    }

    private fun writeAtomically(file: File, text: String) {
        val tmp = File(file.parentFile, "${file.name}.tmp")
        tmp.writeText(text)
        if (!tmp.renameTo(file)) {
            file.writeText(text)
            tmp.delete()
        }
    }

    companion object {
        const val CUSTOM_FILE_NAME = "custom_holidays.json"
        const val ASSET_FILE_NAME = "holidays.json"

        private val mutex = Mutex()
    }
}
