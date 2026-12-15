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
}
