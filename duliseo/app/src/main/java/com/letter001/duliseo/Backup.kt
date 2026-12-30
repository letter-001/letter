package com.letter001.duliseo

import android.content.ContentValues
import android.content.Context
import android.net.Uri
import android.os.Environment
import android.provider.MediaStore
import android.webkit.MimeTypeMap
import java.io.File
import java.io.IOException
import java.io.InputStream
import java.io.OutputStream
import java.util.zip.Deflater
import java.util.zip.ZipEntry
import java.util.zip.ZipInputStream
import java.util.zip.ZipOutputStream

/** 백업 파일(zip) = data.json + photos/ 원본 사진 */
object Backup {
    private val PHOTO = Regex("photos/([A-Za-z0-9-]+\\.[A-Za-z0-9]+)")

    data class Result(val entries: Int, val photos: Int)

    fun write(store: Store, out: OutputStream, progress: (Int, Int) -> Unit = { _, _ -> }) {
        val data = store.data.value
        val photos = data.liveEntries.flatMap { it.photos }.distinct().filter { store.photo(it).exists() }
        ZipOutputStream(out.buffered()).use { zip ->
            zip.setLevel(Deflater.NO_COMPRESSION)
            zip.putNextEntry(ZipEntry("data.json"))
            zip.write(AppJson.encodeToString(AppData.serializer(), data).encodeToByteArray())
            zip.closeEntry()
            photos.forEachIndexed { i, name ->
                progress(i + 1, photos.size)
                zip.putNextEntry(ZipEntry("photos/$name"))
                store.photo(name).inputStream().use { it.copyTo(zip) }
                zip.closeEntry()
            }
        }
    }

    /** 끝까지 읽은 뒤에만 합친다. 중간에 실패하면 지금 기록은 그대로다. */
    fun read(context: Context, store: Store, input: InputStream): Result {
        val tmp = File(context.cacheDir, "restore").apply { deleteRecursively(); mkdirs() }
        try {
            var incoming: AppData? = null
            ZipInputStream(input.buffered()).use { zip ->
                while (true) {
                    val e = zip.nextEntry ?: break
                    val photo = PHOTO.matchEntire(e.name)?.groupValues?.get(1)
                    if (e.name == "data.json") {
                        incoming = AppJson.decodeFromString(zip.readBytes().decodeToString())
                    } else if (photo != null) {
                        File(tmp, photo).outputStream().use { zip.copyTo(it) }
                    }
                }
            }
            val other = incoming ?: throw IOException("not a backup file")
            var copied = 0
            tmp.listFiles().orEmpty().forEach { f ->
                val dest = store.photo(f.name)
                if (!dest.exists()) {
                    if (!f.renameTo(dest)) throw IOException("rename failed")
                    copied++
                }
            }
            val before = store.data.value.liveEntries.associateBy { it.id }
            store.update { merge(it, other) }
            val used = store.data.value.liveEntries.flatMap { it.photos }.toSet()
            store.photoDir.list().orEmpty().filter { it !in used }.let(store::deletePhotos)
            return Result(store.data.value.liveEntries.count { before[it.id] != it }, copied)
        } finally {
            tmp.deleteRecursively()
        }
    }

    /** 휴대폰 갤러리의 Pictures/둘이서 에 사본을 만든다. */
    fun saveToGallery(context: Context, file: File) {
        val resolver = context.contentResolver
        val values = ContentValues().apply {
            put(MediaStore.Images.Media.DISPLAY_NAME, file.name)
            put(MediaStore.Images.Media.MIME_TYPE,
                MimeTypeMap.getSingleton().getMimeTypeFromExtension(file.extension) ?: "image/jpeg")
            put(MediaStore.Images.Media.RELATIVE_PATH, "${Environment.DIRECTORY_PICTURES}/둘이서")
            put(MediaStore.Images.Media.IS_PENDING, 1)
        }
        val uri: Uri = resolver.insert(MediaStore.Images.Media.EXTERNAL_CONTENT_URI, values)
            ?: throw IOException("insert failed")
        try {
            (resolver.openOutputStream(uri) ?: throw IOException("open failed")).use { o ->
                file.inputStream().use { it.copyTo(o) }
            }
            resolver.update(uri, ContentValues().apply { put(MediaStore.Images.Media.IS_PENDING, 0) }, null, null)
        } catch (e: IOException) {
            resolver.delete(uri, null, null)
            throw e
        }
    }
}
