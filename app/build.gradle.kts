import java.time.Duration as TestTimeout
import java.security.SecureRandom
import java.util.Base64
import javax.crypto.SecretKeyFactory
import javax.crypto.spec.PBEKeySpec

plugins {
    id("com.android.application")
    id("org.jetbrains.kotlin.android")
    id("org.jetbrains.kotlin.plugin.compose")
    id("com.google.devtools.ksp")
}

/**
 * versionCode luôn tăng để cài đè giữ dữ liệu: bản dựng trên GitHub = 100 + số lần dựng (bản cũ 0.1.19 là 19);
 * dựng tại máy = số commit (chỉ để thử, luôn nhỏ hơn bản GitHub).
 */
val buildNumber = System.getenv("GITHUB_RUN_NUMBER")?.toIntOrNull()?.let { 100 + it }
    ?: providers.exec { commandLine("git", "rev-list", "--count", "HEAD") }.standardOutput.asText.get().trim().toInt()

/**
 * Mật khẩu quản trị mặc định lấy từ secret ADMIN_DEFAULT_PASSWORD lúc dựng, chỉ cất vào app dạng băm một chiều
 * (PBKDF2, muối ngẫu nhiên). Không có secret thì để trống: app hỏi đặt mật khẩu lần đầu cần dùng.
 */
fun adminDefaultHash(): String {
    val pw = System.getenv("ADMIN_DEFAULT_PASSWORD")?.trimEnd('\r', '\n')
    if (pw.isNullOrEmpty()) return ""
    val salt = ByteArray(16).also { SecureRandom().nextBytes(it) }
    val iter = 20000
    val key = SecretKeyFactory.getInstance("PBKDF2WithHmacSHA256")
        .generateSecret(PBEKeySpec(pw.toCharArray(), salt, iter, 256)).encoded
    val b64 = Base64.getEncoder()
    return "pbkdf2:$iter:${b64.encodeToString(salt)}:${b64.encodeToString(key)}"
}

/**
 * Bản che của mật khẩu mặc định để màn Quản trị ẩn "Hiện" được mật khẩu đang dùng (Lucas chấp nhận ai biết mẹo
 * chạm 7 lần cũng xem được, 13/12/2026). Chỉ là XOR với khóa ngẫu nhiên lúc dựng, không phải mã hóa.
 */
fun adminDefaultMasked(): String = masked(System.getenv("ADMIN_DEFAULT_PASSWORD")?.trimEnd('\r', '\n'))

/** Khóa giải bài Mở đầu thiền chung (secret OPEN_GS_KEY, base64 của 32 byte). Sai dạng thì dừng dựng, không in giá trị. */
fun openGsMasked(): String {
    val k = System.getenv("OPEN_GS_KEY")?.trim()
    if (k.isNullOrEmpty()) return ""
    val ok = try { Base64.getDecoder().decode(k).size == 32 } catch (e: IllegalArgumentException) { false }
    if (!ok) throw GradleException("Secret OPEN_GS_KEY sai dạng: cần chuỗi base64 của 32 byte")
    return masked(k)
}

fun masked(pw: String?): String {
    if (pw.isNullOrEmpty()) return ""
    val data = pw.toByteArray(Charsets.UTF_8)
    val mask = ByteArray(data.size).also { SecureRandom().nextBytes(it) }
    val out = ByteArray(data.size) { (data[it].toInt() xor mask[it].toInt()).toByte() }
    val b64 = Base64.getEncoder()
    return "${b64.encodeToString(mask)}:${b64.encodeToString(out)}"
}

/**
 * Khóa đẩy sao lưu lên cloud (bản 1.3, Q5/Q11): secret DEFAULT_PROGRAM_UPLOAD_KEY, chỉ có ở workflow "Dựng APK".
 * Che bằng XOR với khóa ngẫu nhiên lúc dựng để không nằm nguyên văn trong APK (không phải mã hóa: ai bóc app vẫn lấy được;
 * lấy được cũng chỉ đẩy được bản sao lưu, không ghi được âm thanh kho hay APK). Trống: app báo không đẩy được.
 */
fun cloudKeyMasked(): String {
    val k = System.getenv("DEFAULT_PROGRAM_UPLOAD_KEY")?.trim()
    if (k.isNullOrEmpty()) return ""
    val data = k.toByteArray(Charsets.UTF_8)
    val mask = ByteArray(data.size).also { SecureRandom().nextBytes(it) }
    val out = ByteArray(data.size) { (data[it].toInt() xor mask[it].toInt()).toByte() }
    val b64 = Base64.getEncoder()
    return "${b64.encodeToString(mask)}:${b64.encodeToString(out)}"
}

/**
 * Bản 1.4 (KE-HOACH-v1.4.md mục 4.2): cấu hình Firebase không dùng plugin google-services. Workflow "Dựng APK" ghi
 * google-services.json từ secret GOOGLE_SERVICES_JSON ra ngoài kho (GOOGLE_SERVICES_JSON_PATH); không có file thì để trống:
 * app vẫn chạy, chỉ không nhận tin FCM (vẫn tự hỏi Worker định kỳ). Trả appId, apiKey, projectId, senderId của mã gói.
 */
@Suppress("UNCHECKED_CAST")
fun firebase(pkg: String): List<String> {
    val path = System.getenv("GOOGLE_SERVICES_JSON_PATH")?.takeIf { it.isNotBlank() } ?: "google-services.json"
    val f = file(path)
    val none = listOf("", "", "", "")
    if (!f.exists()) return none
    try {
        val root = groovy.json.JsonSlurper().parse(f) as Map<String, Any?>
        val info = root["project_info"] as Map<String, Any?>
        val client = (root["client"] as List<Map<String, Any?>>).firstOrNull {
            ((it["client_info"] as Map<String, Any?>)["android_client_info"] as Map<String, Any?>)["package_name"] == pkg
        } ?: return none
        val appId = (client["client_info"] as Map<String, Any?>)["mobilesdk_app_id"] as String
        val key = (client["api_key"] as List<Map<String, Any?>>).first()["current_key"] as String
        return listOf(appId, key, info["project_id"] as String, info["project_number"] as String)
    } catch (e: Exception) {
        throw GradleException("google-services.json hỏng: " + e.message)
    }
}

fun com.android.build.api.dsl.ApplicationProductFlavor.firebaseFields(pkg: String) {
    val (appId, key, project, sender) = firebase(pkg)
    buildConfigField("String", "FB_APP_ID", "\"$appId\"")
    buildConfigField("String", "FB_API_KEY", "\"$key\"")
    buildConfigField("String", "FB_PROJECT_ID", "\"$project\"")
    buildConfigField("String", "FB_SENDER_ID", "\"$sender\"")
}

android {
    namespace = "vn.chuongthien.app"
    compileSdk = 35

    defaultConfig {
        applicationId = "vn.chuongthien.app"
        minSdk = 26
        targetSdk = 35
        versionCode = buildNumber
        versionName = System.getenv("VERSION_NAME")?.takeIf { it.isNotBlank() } ?: "1.0"
        buildConfigField("String", "ADMIN_DEFAULT_HASH", "\"${adminDefaultHash()}\"")
        // Bản 1.6b: khóa giải bài mở đầu thiền chung chỉ có ở App chuông (đặt lại ở flavor chuong).
        buildConfigField("String", "OPEN_GS_MASKED", "\"\"")
        buildConfigField("String", "ADMIN_DEFAULT_MASKED", "\"${adminDefaultMasked()}\"")
        buildConfigField("String", "CLOUD_UPLOAD_MASKED", "\"${cloudKeyMasked()}\"")
    }

    // Bản 1.4: hai app từ cùng mã. "chuong" = app chuông Vipassana Bell (giữ nguyên mã gói), "remote" = app điều khiển Bell Remote.
    flavorDimensions += "app"
    productFlavors {
        create("chuong") {
            dimension = "app"
            applicationId = "vn.chuongthien.app"
            buildConfigField("boolean", "REMOTE", "false")
            buildConfigField("String", "OPEN_GS_MASKED", "\"${openGsMasked()}\"")
            firebaseFields("vn.chuongthien.app")
        }
        create("remote") {
            dimension = "app"
            applicationId = "vn.vipassanabell.remote"
            buildConfigField("boolean", "REMOTE", "true")
            firebaseFields("vn.vipassanabell.remote")
        }
    }

    signingConfigs {
        create("release") {
            val ks = System.getenv("KEYSTORE_PATH")
            if (ks != null && file(ks).exists()) {
                storeFile = file(ks)
                storePassword = System.getenv("KEYSTORE_PASSWORD")
                keyAlias = System.getenv("KEY_ALIAS")
                keyPassword = System.getenv("KEY_PASSWORD")
            }
        }
    }

    buildTypes {
        release {
            isMinifyEnabled = false
            val rel = signingConfigs.getByName("release")
            signingConfig = if (rel.storeFile != null) rel else signingConfigs.getByName("debug")
        }
    }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }
    kotlinOptions {
        jvmTarget = "17"
    }
    testOptions {
        unitTests {
            isIncludeAndroidResources = true
            all {
                // Lỗi thì in đủ nguyên nhân ra log của GitHub Actions (không tải được báo cáo test về).
                // Bản 1.3.1 (Lần 4c): in cả lúc bắt đầu từng test để biết test nào treo; quá 25 phút thì dừng hẳn task (job còn kịp in log).
                it.testLogging { events("started", "failed"); exceptionFormat = org.gradle.api.tasks.testing.logging.TestExceptionFormat.FULL; showCauses = true; showStackTraces = true }
                it.timeout.set(TestTimeout.ofMinutes(25))
                it.systemProperty("roborazzi.test.record", "true")
                it.systemProperty("shots.dir", System.getenv("SHOTS_DIR") ?: layout.buildDirectory.dir("shots").get().asFile.path)
                it.maxHeapSize = "2g"
                it.jvmArgs("--add-opens=java.base/java.net=ALL-UNNAMED") // FakeServer cho gọi PATCH
                // Bản 1.4: test của Bell Remote nằm trong gói vn.chuongthien.app.remote. App chuông chạy mọi test khác (như cũ),
                // Bell Remote chỉ chạy test của nó (không chạy đôi gần 400 test).
                if (it.name.startsWith("testRemote")) it.filter.includeTestsMatching("vn.chuongthien.app.remote.*")
                else it.filter.excludeTestsMatching("vn.chuongthien.app.remote.*")
                it.filter.isFailOnNoMatchingTests = false
            }
        }
    }
    defaultConfig {
        testInstrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"
    }
    buildFeatures {
        compose = true
        buildConfig = true
    }
}

ksp {
    arg("room.schemaLocation", "$projectDir/schemas")
}

dependencies {
    val composeBom = platform("androidx.compose:compose-bom:2024.12.01")
    implementation(composeBom)
    implementation("androidx.compose.ui:ui")
    implementation("androidx.compose.foundation:foundation")
    implementation("androidx.compose.material3:material3")
    implementation("androidx.core:core-ktx:1.15.0")
    implementation("androidx.activity:activity-compose:1.9.3")
    implementation("androidx.lifecycle:lifecycle-runtime-ktx:2.8.7")
    implementation("androidx.lifecycle:lifecycle-runtime-compose:2.8.7")
    implementation("androidx.documentfile:documentfile:1.0.1")
    // Bản 1.3 (rà soát 17/12/2026, mục 3): tải nhạc còn thiếu chạy nền, app bị tắt vẫn tải tiếp.
    implementation("androidx.work:work-runtime-ktx:2.9.1")
    // Bản 1.4: nhận tin "gõ cửa" của Firebase Cloud Messaging (không dùng phần thống kê).
    implementation(platform("com.google.firebase:firebase-bom:33.7.0"))
    implementation("com.google.firebase:firebase-messaging")
    // Bản 1.4: vẽ mã QR ghép máy (chỉ phần tạo mã, không dùng camera).
    implementation("com.google.zxing:core:3.5.3")
    // Bản 1.4, Lần 8: Bell Remote quét QR ghép máy bằng camera (chỉ flavor remote; app chuông không có quyền camera).
    "remoteImplementation"("com.journeyapps:zxing-android-embedded:4.3.0")
    implementation("androidx.room:room-runtime:2.6.1")
    implementation("androidx.room:room-ktx:2.6.1")
    ksp("androidx.room:room-compiler:2.6.1")

    testImplementation("junit:junit:4.13.2")
    testImplementation("org.robolectric:robolectric:4.14.1")
    testImplementation("androidx.test:core-ktx:1.6.1")
    testImplementation("androidx.work:work-testing:2.9.1")
    testImplementation("androidx.compose.ui:ui-test-junit4")
    testImplementation("io.github.takahirom.roborazzi:roborazzi:1.32.2")
    testImplementation("io.github.takahirom.roborazzi:roborazzi-compose:1.32.2")
    debugImplementation("androidx.compose.ui:ui-test-manifest")

    androidTestImplementation(composeBom)
    androidTestImplementation("androidx.test.ext:junit:1.2.1")
    androidTestImplementation("androidx.test:runner:1.6.2")
    androidTestImplementation("androidx.test:rules:1.6.1")
    androidTestImplementation("androidx.compose.ui:ui-test-junit4")
}
