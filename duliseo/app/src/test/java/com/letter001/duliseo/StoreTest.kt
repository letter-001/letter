package com.letter001.duliseo

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertThrows
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config
import java.io.ByteArrayInputStream
import java.io.ByteArrayOutputStream
import java.io.File
import java.io.IOException
import java.time.LocalDate
import java.util.zip.ZipEntry
import java.util.zip.ZipOutputStream

@RunWith(AndroidJUnit4::class)
@Config(sdk = [35], application = android.app.Application::class)
class StoreTest {
    private val context: Context = ApplicationProvider.getApplicationContext()

    @Before fun empty() {
        context.filesDir.deleteRecursively()
        context.filesDir.mkdirs()
        File(context.filesDir, "data.json").writeText("{}")
    }

    private fun Store.putPhoto(name: String, bytes: ByteArray) = name.also { photo(it).writeBytes(bytes) }

    @Test fun savedDataSurvivesRestart() {
        Store(context).save(Entry(id = "1", title = "등산"))
        Store(context).toggle("1", LocalDate.parse("2026-12-31"))
        val e = Store(context).data.value.liveEntries.single()
        assertTrue(e.done)
        assertEquals("2026-12-31", e.date)
    }

    @Test fun backupRestoresTextAndOriginalPhotos() {
        val bytes = ByteArray(200_000) { it.toByte() }
        val out = ByteArrayOutputStream()
        Store(context).run {
            save(Entry(id = "1", title = "바다", memo = "좋았다", photos = listOf(putPhoto("aa-1.jpg", bytes))))
            save(Dday(id = "d", title = "우리", date = "2025-01-01", type = DdayType.SINCE, main = true))
            Backup.write(this, out)
        }
        empty()
        val fresh = Store(context)
        fresh.save(Entry(id = "2", title = "원래 있던 것"))
        val r = Backup.read(context, fresh, ByteArrayInputStream(out.toByteArray()))
        assertEquals(Backup.Result(1, 1), r)
        assertEquals(setOf("바다", "원래 있던 것"), fresh.data.value.liveEntries.map { it.title }.toSet())
        assertEquals("우리", fresh.data.value.mainDday?.title)
        assertArrayEquals(bytes, fresh.photo("aa-1.jpg").readBytes())
    }

    @Test fun badFilesLeaveDataAlone() {
        val store = Store(context)
        store.save(Entry(id = "1", title = "그대로"))
        assertThrows(IOException::class.java) { Backup.read(context, store, ByteArrayInputStream("nope".toByteArray())) }

        val out = ByteArrayOutputStream()
        ZipOutputStream(out).use {
            it.putNextEntry(ZipEntry("photos/../../evil.jpg")); it.write(1); it.closeEntry()
            it.putNextEntry(ZipEntry("data.json")); it.write("{\"entries\":[".toByteArray()); it.closeEntry()
        }
        assertThrows(IllegalArgumentException::class.java) { Backup.read(context, store, ByteArrayInputStream(out.toByteArray())) }
        assertFalse(File(context.filesDir, "evil.jpg").exists())
        assertEquals("그대로", store.data.value.liveEntries.single().title)
    }

    @Test fun deletingEntryDeletesItsPhotos() {
        val store = Store(context)
        store.save(Entry(id = "1", title = "x", photos = listOf(store.putPhoto("a.jpg", byteArrayOf(1)))))
        store.delete(store.data.value.liveEntries.single())
        assertFalse(store.photo("a.jpg").exists())
        assertTrue(store.data.value.liveEntries.isEmpty())
    }

    @Test fun brokenFileIsKeptAside() {
        File(context.filesDir, "data.json").writeText("{oops")
        assertTrue(Store(context).data.value.entries.isEmpty())
        assertTrue(context.filesDir.list()!!.any { it.startsWith("data-broken-") })
    }

    @Test fun onlyOneMainDday() {
        val store = Store(context)
        store.save(Dday(id = "a", title = "a", date = "2025-01-01", main = true))
        store.save(Dday(id = "b", title = "b", date = "2025-01-01", main = true))
        assertEquals(listOf("b"), store.data.value.liveDdays.filter { it.main }.map { it.id })
    }
}
