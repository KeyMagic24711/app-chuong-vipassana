package vn.chuongthien.app

import androidx.test.core.app.ApplicationProvider
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import vn.chuongthien.app.data.AppDb
import vn.chuongthien.app.data.Courses
import java.time.LocalDate

/** Khóa đã qua chỉ tự xóa khi đã qua quá 6 tháng (bản 1.2, thay cho 60 ngày). */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34], application = android.app.Application::class)
class PastCourseCleanupTest {
    private val ctx get() = ApplicationProvider.getApplicationContext<android.content.Context>()
    private val db get() = AppDb.get(ctx)

    @After fun clean() = runBlocking { db.runs().all().forEach { db.runs().delete(it) } }

    @Test fun pastCourseKeptForSixMonthsThenDeleted() = runBlocking {
        val today = LocalDate.now()
        val recent = Courses.add(ctx, 2, today.minusDays(120).toEpochDay(), false)
        val old = Courses.add(ctx, 2, today.minusMonths(8).toEpochDay(), false)
        Courses.housekeeping(ctx)
        val ids = db.runs().all().map { it.id }
        assertTrue("Khóa xong khoảng 110 ngày trước phải còn (quá 60 ngày nhưng chưa quá 6 tháng)", recent in ids)
        assertFalse("Khóa xong gần 8 tháng trước phải bị xóa", old in ids)
    }
}
