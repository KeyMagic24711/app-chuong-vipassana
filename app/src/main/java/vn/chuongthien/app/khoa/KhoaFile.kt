package vn.chuongthien.app.khoa

import android.content.Context
import android.media.MediaDataSource
import android.security.keystore.KeyGenParameterSpec
import android.security.keystore.KeyProperties
import android.util.Base64
import androidx.work.Constraints
import androidx.work.CoroutineWorker
import androidx.work.ExistingWorkPolicy
import androidx.work.NetworkType
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.WorkerParameters
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.io.File
import java.io.FileOutputStream
import java.io.RandomAccessFile
import java.math.BigInteger
import java.security.KeyStore
import java.security.SecureRandom
import javax.crypto.Cipher
import javax.crypto.KeyGenerator
import javax.crypto.SecretKey
import javax.crypto.spec.GCMParameterSpec
import javax.crypto.spec.IvParameterSpec
import javax.crypto.spec.SecretKeySpec
import kotlin.coroutines.coroutineContext

/** Cất khóa của từng file; máy thật dùng Android Keystore, test thay bằng bản giả (Robolectric không có Keystore). */
interface Vault {
    fun wrap(b: ByteArray): String
    fun unwrap(s: String): ByteArray
}

object KeystoreVault : Vault {
    private const val ALIAS = "vipassana_kh"
    private fun key(): SecretKey {
        val ks = KeyStore.getInstance("AndroidKeyStore").apply { load(null) }
        (ks.getKey(ALIAS, null) as? SecretKey)?.let { return it }
        return KeyGenerator.getInstance(KeyProperties.KEY_ALGORITHM_AES, "AndroidKeyStore").apply {
            init(KeyGenParameterSpec.Builder(ALIAS, KeyProperties.PURPOSE_ENCRYPT or KeyProperties.PURPOSE_DECRYPT)
                .setBlockModes(KeyProperties.BLOCK_MODE_GCM).setEncryptionPaddings(KeyProperties.ENCRYPTION_PADDING_NONE).build())
        }.generateKey()
    }
    override fun wrap(b: ByteArray): String {
        val c = Cipher.getInstance("AES/GCM/NoPadding").apply { init(Cipher.ENCRYPT_MODE, key()) }
        return Base64.encodeToString(c.iv + c.doFinal(b), Base64.NO_WRAP)
    }
    override fun unwrap(s: String): ByteArray {
        val a = Base64.decode(s, Base64.NO_WRAP)
        val c = Cipher.getInstance("AES/GCM/NoPadding").apply { init(Cipher.DECRYPT_MODE, key(), GCMParameterSpec(128, a, 0, 12)) }
        return c.doFinal(a, 12, a.size - 12)
    }
}

/**
 * Bài đã tải: mã hóa ngay khi ghi xuống máy bằng AES-CTR với khóa riêng từng file (tua được tới chỗ bất kỳ), khóa đó cất bằng [Vault].
 * Không bao giờ ghi bản gốc ra bộ nhớ. Mỗi bài có hai file: `<mã>.d` (dữ liệu) và `<mã>.k` (khóa, bản, cỡ).
 */
object KhoaFile {
    @Volatile var vault: Vault = KeystoreVault

    private fun dir(ctx: Context) = File(ctx.applicationContext.noBackupFilesDir, "kh").apply { mkdirs() }
    private fun data(ctx: Context, id: String) = File(dir(ctx), "$id.d")
    private fun part(ctx: Context, id: String) = File(dir(ctx), "$id.p")
    private fun meta(ctx: Context, id: String) = File(dir(ctx), "$id.k")

    private fun info(ctx: Context, id: String): JSONObject? = runCatching { JSONObject(meta(ctx, id).readText()) }.getOrNull()

    /** Bài đã đủ và đúng bản mới nhất. */
    fun has(ctx: Context, b: Bai): Boolean = data(ctx, b.id).let { it.exists() && it.length() == b.size } && info(ctx, b.id)?.optInt("ver") == b.ver
    /** Có bản phát được, kể cả bản cũ khi bài vừa được thay. */
    fun playable(ctx: Context, id: String): Boolean = data(ctx, id).exists() && meta(ctx, id).exists()

    /** Dòng khóa AES-CTR đặt đúng tại byte [at]. */
    internal fun cipher(key: ByteArray, iv: ByteArray, at: Long): Cipher {
        val n = BigInteger(1, iv).add(BigInteger.valueOf(at / 16)).and(BigInteger.ONE.shiftLeft(128) - BigInteger.ONE).toByteArray()
        val ctr = ByteArray(16)
        val s = n.takeLast(16)
        s.forEachIndexed { i, b -> ctr[16 - s.size + i] = b }
        return Cipher.getInstance("AES/CTR/NoPadding").apply {
            init(Cipher.ENCRYPT_MODE, SecretKeySpec(key, "AES"), IvParameterSpec(ctr))
            val skip = (at % 16).toInt()
            if (skip > 0) update(ByteArray(skip))
        }
    }

    /** Đang tải: số bài đã xong, tổng số bài cần, và bài đang tải; null là không tải gì. */
    data class Loading(val done: Int, val total: Int, val now: String, val pct: Int = 0)
    private val _loading = MutableStateFlow<Loading?>(null)
    val loading: StateFlow<Loading?> = _loading
    private val one = Mutex()
    /** Lần tải vừa rồi đứt giữa chừng (mất mạng, máy chủ bận); về false khi tải lại. */
    private val _failed = MutableStateFlow(false)
    val failed: StateFlow<Boolean> = _failed

    // ───────── Hỏi trước khi tải (bản 2.0, Mẫu 119) ─────────

    const val ASK = ""
    const val LATER = "sau"
    const val AUTO = "tai"

    /** Người dùng đã chọn gì cho khóa [id]: [AUTO] cho tự tải khi có Wi-Fi, [LATER] để sau, [ASK] chưa hỏi. */
    fun choice(ctx: Context, id: String): String = Khoa.sp(ctx).getString("tai-$id", ASK) ?: ASK
    fun choose(ctx: Context, id: String, c: String) { Khoa.sp(ctx).edit().putString("tai-$id", c).commit(); Khoa.changed() }

    /** Được tự tải ngầm bài của [k] không. Máy lên từ bản cũ đã tải sẵn đủ bài thì vẫn tự tải bài được thay, như trước. */
    fun auto(ctx: Context, k: KhoaHoc): Boolean = when (choice(ctx, k.id)) { AUTO -> true; LATER -> false; else -> k.bai.any { playable(ctx, it.id) } }

    /** Bắt đầu tải ngay với mạng đang có, không dừng khi rời màn; đứt giữa chừng thì tự tải nốt khi có Wi-Fi. */
    fun start(ctx: Context, k: KhoaHoc) {
        val app = ctx.applicationContext
        choose(app, k.id, AUTO)
        vn.chuongthien.app.alarm.Scheduler.scope.launch(Dispatchers.IO) { if (!fetch(app, k)) wifi(app) }
    }

    /** Tự tải khi có Wi-Fi. */
    fun wait(ctx: Context, k: KhoaHoc) { choose(ctx, k.id, AUTO); wifi(ctx) }

    private fun wifi(ctx: Context) {
        runCatching {
            WorkManager.getInstance(ctx.applicationContext).enqueueUniqueWork("kh-wifi", ExistingWorkPolicy.REPLACE,
                OneTimeWorkRequestBuilder<KhoaWorker>().setConstraints(Constraints.Builder().setRequiredNetworkType(NetworkType.UNMETERED).build()).build())
        }
    }

    /** Bài có trong các thời khóa biểu mà chưa có trên máy. */
    fun missing(ctx: Context, k: KhoaHoc): List<Bai> = k.tkb.flatMap { it.use }.flatten().map { it.b }.distinct().mapNotNull { k.find(it) }.filter { !has(ctx, it) }

    /** Tải đủ bài của [k]. true: đã đủ. Bài tải dở được tải tiếp ở lần sau. */
    suspend fun fetch(ctx: Context, k: KhoaHoc): Boolean = fetch(ctx) { missing(ctx, k) }

    /** Tải đúng một bài (nút Tải về). */
    suspend fun fetch(ctx: Context, b: Bai): Boolean = fetch(ctx) { listOf(b).filter { !has(ctx, it) } }

    private suspend fun fetch(ctx: Context, what: () -> List<Bai>): Boolean = one.withLock {
        val need = what()
        if (need.isEmpty()) return@withLock true
        _failed.value = false
        try {
            need.forEachIndexed { i, b ->
                _loading.value = Loading(i, need.size, b.id)
                if (!download(ctx, b) { p -> _loading.value = Loading(i, need.size, b.id, p) }) { _failed.value = true; return@withLock false }
            }
            true
        } finally { _loading.value = null; Khoa.changed() }
    }

    private suspend fun download(ctx: Context, b: Bai, onPct: (Int) -> Unit): Boolean = withContext(Dispatchers.IO) {
        try {
            val p = part(ctx, b.id)
            val km = File(dir(ctx), "${b.id}.pk")
            var o = runCatching { JSONObject(km.readText()) }.getOrNull()?.takeIf { it.optInt("ver") == b.ver }
            if (o == null || !p.exists() || p.length() > b.size) {
                p.delete()
                val key = ByteArray(32).also { SecureRandom().nextBytes(it) }
                val iv = ByteArray(16).also { SecureRandom().nextBytes(it) }
                o = JSONObject().put("ver", b.ver).put("k", vault.wrap(key + iv))
                km.writeText(o.toString())
            }
            val s = vault.unwrap(o!!.getString("k"))
            var at = if (p.exists()) p.length() else 0L
            if (at < b.size) {
                val c = Khoa.open("bai/${b.id}", "Khoa " + Khoa.key(ctx), Khoa.device(ctx)).apply { if (at > 0) setRequestProperty("Range", "bytes=$at-") }
                try {
                    val code = c.responseCode
                    if (code != 200 && code != 206) return@withContext false
                    if (code == 200 && at > 0) { p.delete(); at = 0 }
                    val x = cipher(s.copyOf(32), s.copyOfRange(32, 48), at)
                    c.inputStream.use { i ->
                        FileOutputStream(p, true).use { f ->
                            val buf = ByteArray(64 * 1024)
                            var last = -1
                            while (true) {
                                coroutineContext.ensureActive()
                                val n = i.read(buf)
                                if (n < 0) break
                                f.write(x.update(buf, 0, n))
                                at += n
                                val pct = (at * 100 / b.size.coerceAtLeast(1)).toInt()
                                if (pct != last) { last = pct; onPct(pct) }
                            }
                        }
                    }
                } finally { c.disconnect() }
            }
            if (p.length() != b.size) return@withContext false
            // Khóa cũ và dữ liệu mới không bao giờ đi với nhau: bỏ khóa cũ trước, đổi dữ liệu, rồi mới đặt khóa mới.
            meta(ctx, b.id).delete()
            data(ctx, b.id).delete()
            p.renameTo(data(ctx, b.id)) && km.renameTo(meta(ctx, b.id))
        } catch (e: java.io.IOException) { false } catch (e: java.security.GeneralSecurityException) {
            // Khóa của máy đã mất (khôi phục máy): bỏ bản dở, lần sau tải lại từ đầu.
            part(ctx, b.id).delete(); File(dir(ctx), "${b.id}.pk").delete(); false
        }
    }

    /** Nguồn phát giải mã tại chỗ khi đọc; tua là nhảy thẳng tới byte đó. null: chưa có bài hoặc khóa hỏng. */
    fun source(ctx: Context, id: String): Source? {
        val o = info(ctx, id) ?: return null
        val f = data(ctx, id).takeIf { it.exists() } ?: return null
        val s = try { vault.unwrap(o.getString("k")) } catch (e: Exception) { f.delete(); meta(ctx, id).delete(); return null }
        return Source(f, s.copyOf(32), s.copyOfRange(32, 48))
    }

    /** [skip]: số byte đầu file không thuộc bài (phần đầu chứa khóa của [vn.chuongthien.app.data.Sealed]). */
    class Source(f: File, private val key: ByteArray, private val iv: ByteArray, private val skip: Int = 0) : MediaDataSource() {
        private val r = RandomAccessFile(f, "r")
        private val len = (r.length() - skip).coerceAtLeast(0)
        @Synchronized override fun readAt(position: Long, buffer: ByteArray, offset: Int, size: Int): Int {
            if (position >= len) return -1
            if (size == 0) return 0
            r.seek(position + skip)
            val n = r.read(buffer, offset, minOf(size.toLong(), len - position).toInt())
            if (n > 0) cipher(key, iv, position).update(buffer, offset, n, buffer, offset)
            return n
        }
        override fun getSize(): Long = len
        @Synchronized override fun close() = r.close()
    }

    /** Xóa bài không còn thuộc khóa nào app được dùng (trừ bài đang phát). */
    fun sweep(ctx: Context) {
        val keep = Khoa.list(ctx).flatMap { it.bai }.map { it.id }.toMutableSet()
        KhoaRun.playing()?.let { keep += it }
        dir(ctx).listFiles()?.forEach { if (it.name.substringBefore('.') !in keep) it.delete() }
    }

    /** App đã được cấp quyền thì mỗi ngày hỏi lại một lần, phòng khi tin gõ cửa không tới. */
    fun daily(ctx: Context) {
        runCatching {
            WorkManager.getInstance(ctx.applicationContext).enqueueUniquePeriodicWork("kh-ngay", androidx.work.ExistingPeriodicWorkPolicy.KEEP,
                androidx.work.PeriodicWorkRequestBuilder<KhoaWorker>(1, java.util.concurrent.TimeUnit.DAYS).setInitialDelay(1, java.util.concurrent.TimeUnit.DAYS)
                    .setConstraints(Constraints.Builder().setRequiredNetworkType(NetworkType.CONNECTED).build()).build())
        }
    }

    /** Có tin gõ cửa hay vừa mở app: hỏi lại quyền, tải bài còn thiếu khi có Wi-Fi. */
    fun work(ctx: Context) {
        runCatching {
            WorkManager.getInstance(ctx.applicationContext).enqueueUniqueWork("kh", ExistingWorkPolicy.REPLACE,
                OneTimeWorkRequestBuilder<KhoaWorker>().setConstraints(Constraints.Builder().setRequiredNetworkType(NetworkType.CONNECTED).build()).build())
        }
    }
}

class KhoaWorker(ctx: Context, p: WorkerParameters) : CoroutineWorker(ctx, p) {
    override suspend fun doWork(): Result {
        try {
            if (!Khoa.hello(applicationContext)) return if (runAttemptCount < 3) Result.retry() else Result.success()
            if (Khoa.state(applicationContext) == Khoa.ON) KhoaFile.daily(applicationContext)
            if (!vn.chuongthien.app.data.Library.metered(applicationContext)) Khoa.list(applicationContext).filter { KhoaFile.auto(applicationContext, it) }.forEach { KhoaFile.fetch(applicationContext, it) }
        } catch (_: java.io.IOException) {}
        return Result.success()
    }
}
