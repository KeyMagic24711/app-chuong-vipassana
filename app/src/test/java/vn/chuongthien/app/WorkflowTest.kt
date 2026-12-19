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
        // Nằm trong build.yml: GitHub chỉ cho chạy tay workflow đã có trên main (file riêng Lần 30 không chạy được).
        val f = yml
        assertTrue(f.contains("      doi_ten_tu:"))
        assertTrue(f.contains("TU: \${{ inputs.doi_ten_tu }}"))
        // Đổi tên thì không dựng APK
        assertTrue(f.contains("  build:\n    if: \${{ inputs.doi_ten_tu == ''"))
        assertTrue(f.contains("isPrerelease -q .isPrerelease)\" = \"true\" ]"))
        assertTrue(f.contains("gh release edit \"\$TU\" --tag \"\$SANG\""))
        assertTrue(f.contains("git/refs/tags/\$TU"))
        // Không xóa bản phát hành, không ghép thẳng ô nhập vào lệnh
        assertFalse(f.contains("gh release delete"))
        assertFalse(Regex("run:[^\\n]*\\$\\{\\{ inputs").containsMatchIn(f))
    }

    /**
     * Rà soát 17/12/2026, mục 1 (anh chốt): bản chính thức đưa APK và latest.json lên cả kênh chính thức (apk/) và kênh thử
     * (apk/test/), để máy đang chạy bản thử (chỉ hỏi kênh thử) cũng được báo; bản thử chỉ vào kênh thử.
     */
    @Test fun releaseGoesToBothUpdateChannels() {
        assertTrue(yml.contains("if [ \"\$BAN_THU\" = \"true\" ]; then CHS=\"test\"; else CHS=\"release test\"; fi"))
        val loop = yml.substringAfter("for CH in \$CHS; do")
        assertTrue(loop.contains("api=https://api.nguyenanhviet.ap.vn/v1/apk/\$CH"))
        // Mỗi kênh nhận cả file APK lẫn latest.json (app tải APK từ đúng kênh của nó).
        assertTrue(loop.contains("--data-binary @\"\$FILE\" \"\$api/\$FILE\""))
        assertTrue(loop.contains("--data-binary @latest.json \"\$api/latest.json\""))
        assertTrue(loop.contains("if [ \"\$CH\" = \"test\" ]; then P=apk/test; else P=apk; fi"))
    }

    /**
     * Rà soát 17/12/2026, mức 3: GitHub báo các bước chạy Node 20 sắp ngừng. Hai workflow dùng bản chạy Node 24:
     * checkout v6, setup-java v5, setup-gradle v5, upload-artifact v6, setup-node v6; không còn bản cũ nào.
     */
    @Test fun workflowsUseNode24Actions() {
        val kiem = listOf(File("../.github/workflows/kiem-thu.yml"), File(".github/workflows/kiem-thu.yml")).first { it.exists() }.readText()
        for (f in listOf(yml, kiem)) {
            assertFalse(Regex("actions/(checkout|setup-java|upload-artifact|setup-node)@v[1-4]\\b|setup-gradle@v[1-4]\\b").containsMatchIn(f))
            assertTrue(f.contains("actions/checkout@v6"))
            assertTrue(f.contains("actions/setup-java@v5"))
            assertTrue(f.contains("gradle/actions/setup-gradle@v5"))
            assertTrue(f.contains("actions/upload-artifact@v6"))
        }
        assertTrue(kiem.contains("actions/setup-node@v6"))
    }

    /**
     * Bản 1.4: một mã ra hai APK (app chuông và Bell Remote), ký cùng khóa, release kèm cả hai.
     * Bell Remote có kênh cập nhật riêng (apk/remote/, apk/remote/test/), không đè latest.json của app chuông.
     */
    @Test fun buildMakesTwoApksWithSeparateRemoteChannels() {
        assertTrue(yml.contains("gradle --no-daemon assembleChuongRelease assembleRemoteRelease"))
        assertTrue(yml.contains("app/build/outputs/apk/chuong/release/app-chuong-release.apk \"VipassanaBell-\$V.apk\""))
        assertTrue(yml.contains("app/build/outputs/apk/remote/release/app-remote-release.apk \"BellRemote-\$V.apk\""))
        assertTrue(yml.contains("[ -n \"\$c1\" ] && [ \"\$c1\" = \"\$c2\" ]"))
        assertTrue(yml.contains("\"\${{ steps.name.outputs.file }}\" \"\${{ steps.name.outputs.rfile }}\""))
        // Firebase: file từ secret, ở thư mục tạm, phải có đủ 2 mã gói
        assertTrue(yml.contains("GOOGLE_SERVICES_JSON: \${{ secrets.GOOGLE_SERVICES_JSON }}"))
        assertTrue(yml.contains("for pkg in vn.chuongthien.app vn.vipassanabell.remote; do"))
        assertTrue(yml.contains("GOOGLE_SERVICES_JSON_PATH=\$RUNNER_TEMP/google-services.json"))
        // Kênh riêng của Bell Remote
        assertTrue(yml.contains("if [ \"\$BAN_THU\" = \"true\" ]; then RCHS=\"remote-test\"; else RCHS=\"remote remote-test\"; fi"))
        val loop = yml.substringAfter("for RCH in \$RCHS; do")
        assertTrue(loop.contains("api=https://api.nguyenanhviet.ap.vn/v1/apk/\$RCH"))
        assertTrue(loop.contains("--data-binary @\"\$RFILE\" \"\$api/\$RFILE\""))
        assertTrue(loop.contains("--data-binary @remote-latest.json \"\$api/latest.json\""))
        assertTrue(loop.contains("if [ \"\$RCH\" = \"remote-test\" ]; then P=apk/remote/test; else P=apk/remote; fi"))
        // Vòng của app chuông không đưa nhầm file Bell Remote
        val bellLoop = yml.substringAfter("for CH in \$CHS; do").substringBefore("- name: Đưa Bell Remote lên kênh")
        assertFalse(bellLoop.contains("RFILE"))
        assertFalse(bellLoop.contains("remote-latest.json"))
    }

    /** Bản 1.4: Kiểm thử dựng, test cả hai app; máy ảo chạy app chuông. */
    @Test fun kiemThuCoversBothFlavors() {
        val kiem = listOf(File("../.github/workflows/kiem-thu.yml"), File(".github/workflows/kiem-thu.yml")).first { it.exists() }.readText()
        assertTrue(kiem.contains("assembleChuongDebug assembleRemoteDebug lintChuongDebug testChuongDebugUnitTest testRemoteDebugUnitTest"))
        assertTrue(kiem.contains("connectedChuongDebugAndroidTest"))
        assertTrue(kiem.contains("app/build/outputs/apk/remote/debug/app-remote-debug.apk"))
    }
}
