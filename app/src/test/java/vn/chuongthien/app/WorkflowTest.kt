package vn.chuongthien.app

import org.junit.Assert.*
import org.junit.Test
import java.io.File

/** Bản 1.2, việc 7: chạy tay "Dựng APK" có ô ghi chú phát hành và ô bản thử (pre-release). */
class WorkflowTest {
    private val yml = listOf(File("../.github/workflows/build.yml"), File(".github/workflows/build.yml")).first { it.exists() }.readText()

    @Test fun buildHasReleaseNotesAndPrereleaseInputs() {
        assertTrue(yml.contains("      ghi_chu:"))
        assertTrue(yml.contains("      ban_thu:"))
        assertTrue(yml.contains("GHI_CHU: \${{ inputs.ghi_chu }}"))
        assertTrue(yml.contains("--notes-file"))
        assertTrue(yml.contains("--prerelease --latest=false"))
        // Ghi chú không được ghép thẳng vào lệnh (tránh chèn lệnh)
        assertFalse(yml.contains("--notes \"\${{ inputs.ghi_chu"))
    }

    /** 16/12: bản thử thu4 lỡ mang tên v1.2. Workflow đổi tên chỉ đổi bản thử, giữ bản phát hành và APK, gỡ nhãn cũ. */
    @Test fun renamePrereleaseOnlyTouchesPrereleases() {
        val f = listOf(File("../.github/workflows/doi-ten-ban-thu.yml"), File(".github/workflows/doi-ten-ban-thu.yml")).first { it.exists() }.readText()
        assertTrue(f.contains("workflow_dispatch"))
        assertTrue(f.contains("isPrerelease -q .isPrerelease)\" = \"true\" ]"))
        assertTrue(f.contains("gh release edit \"\$TU\" --tag \"\$SANG\""))
        assertTrue(f.contains("git/refs/tags/\$TU"))
        // Không xóa bản phát hành, không ghép thẳng ô nhập vào lệnh
        assertFalse(f.contains("gh release delete"))
        assertFalse(f.contains("\${{ inputs.tu }}\" "))
        assertFalse(Regex("run:[^\\n]*\\$\\{\\{ inputs").containsMatchIn(f))
    }
}
