package com.letter001.duliseo

import android.app.Application
import android.content.Context
import android.net.Uri
import android.util.AtomicFile
import android.webkit.MimeTypeMap
import com.letter001.duliseo.widget.refreshWidgets
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.serialization.json.Json
import java.io.File
import java.time.LocalDate
import java.util.UUID

class App : Application() {
    val scope = CoroutineScope(SupervisorJob() + Dispatchers.Default)
    val store by lazy { Store(this) { refreshWidgets(this, scope) } }
}

val Context.store get() = (applicationContext as App).store

val AppJson = Json { ignoreUnknownKeys = true; encodeDefaults = true }

/** 글은 files/data.json 하나, 사진은 files/photos/ 에 원본 그대로 둔다. */
class Store(private val context: Context, private val onChange: () -> Unit = {}) {
    private val file = File(context.filesDir, "data.json")
    val photoDir = File(context.filesDir, "photos").apply { mkdirs() }
    private val _data = MutableStateFlow(load())
    val data: StateFlow<AppData> = _data

    private fun load(): AppData {
        val atomic = AtomicFile(file)
        val text = try {
            atomic.readFully().decodeToString()
        } catch (_: java.io.FileNotFoundException) {
            return seed()
        }
        return try {
            AppJson.decodeFromString(text)
        } catch (_: IllegalArgumentException) {
            // 읽지 못한 파일을 덮어쓰면 기록이 사라지므로 따로 남겨 둔다.
            file.copyTo(File(context.filesDir, "data-broken-${System.currentTimeMillis()}.json"))
            AppData()
        }
    }

    private fun seed(): AppData = try {
        AppJson.decodeFromString(context.assets.open("seed.json").use { it.readBytes().decodeToString() })
    } catch (_: java.io.IOException) {
        AppData()
    }

    @Synchronized
    fun update(change: (AppData) -> AppData) {
        val next = change(_data.value)
        val atomic = AtomicFile(file)
        val out = atomic.startWrite()
        try {
            out.write(AppJson.encodeToString(AppData.serializer(), next).encodeToByteArray())
            atomic.finishWrite(out)
        } catch (e: java.io.IOException) {
            atomic.failWrite(out)
            throw e
        }
        _data.value = next
        onChange()
    }

    fun save(entry: Entry) {
        val now = System.currentTimeMillis()
        val old = _data.value.entries.find { it.id == entry.id }
        val new = entry.copy(updatedAt = now, createdAt = if (entry.createdAt == 0L) now else entry.createdAt)
        update { d ->
            d.copy(entries = if (old == null) d.entries + new else d.entries.map { if (it.id == new.id) new else it })
        }
        old?.let { deletePhotos(it.photos - new.photos.toSet()) }
    }

    fun delete(entry: Entry) {
        save(entry.copy(title = "", memo = "", photos = emptyList(), deleted = true))
    }

    fun toggle(id: String, today: LocalDate = LocalDate.now()) {
        val e = _data.value.liveEntries.find { it.id == id } ?: return
        save(e.copy(done = !e.done, date = if (e.done) null else today.toString()))
    }

    fun save(dday: Dday) {
        val new = dday.copy(updatedAt = System.currentTimeMillis())
        update { d ->
            val others = d.ddays.filter { it.id != new.id }
                .map { if (new.main && it.main) it.copy(main = false, updatedAt = new.updatedAt) else it }
            d.copy(ddays = others + new)
        }
    }

    fun delete(dday: Dday) = save(dday.copy(title = "", main = false, deleted = true))

    fun photo(name: String) = File(photoDir, name)

    /** 고른 사진을 원본 화질 그대로 앱 안으로 복사한다. 읽지 못하면 null. */
    fun addPhoto(uri: Uri): String? {
        val ext = MimeTypeMap.getSingleton()
            .getExtensionFromMimeType(context.contentResolver.getType(uri)) ?: "jpg"
        val name = "${UUID.randomUUID()}.$ext"
        return try {
            context.contentResolver.openInputStream(uri)?.use { i -> photo(name).outputStream().use { i.copyTo(it) } }
                ?: return null
            name
        } catch (_: Exception) {
            photo(name).delete()
            null
        }
    }

    fun deletePhotos(names: Collection<String>) = names.forEach { photo(it).delete() }
}
