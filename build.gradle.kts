import java.net.URI
plugins { id("com.android.application"); id("org.jetbrains.kotlin.android") }

android {
    namespace = "com.junglemonkeys.game"
    compileSdk = 35
    defaultConfig {
        applicationId = "com.junglemonkeys.game"
        minSdk = 26
        targetSdk = 35
        versionCode = 1
        versionName = "0.1"
        ndk { abiFilters += listOf("arm64-v8a", "armeabi-v7a") }
    }
    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }
    kotlinOptions { jvmTarget = "17" }
    androidResources { noCompress += "task" }
}

dependencies {
    val camerax = "1.4.1"
    implementation("androidx.activity:activity-ktx:1.9.3")
    implementation("androidx.camera:camera-camera2:$camerax")
    implementation("androidx.camera:camera-lifecycle:$camerax")
    implementation("androidx.camera:camera-view:$camerax")
    implementation("com.google.mediapipe:tasks-vision:0.10.14")
}

// Fetches the MediaPipe hand model once, before the first build
val downloadModel by tasks.registering {
    val out = file("src/main/assets/hand_landmarker.task")
    outputs.file(out)
    doLast {
        if (!out.exists()) {
            out.parentFile.mkdirs()
            val tmp = File(out.path + ".part")
            URI("https://storage.googleapis.com/mediapipe-models/hand_landmarker/hand_landmarker/float16/1/hand_landmarker.task")
                .toURL().openStream().use { i -> tmp.outputStream().use { i.copyTo(it) } }
            check(tmp.renameTo(out)) { "Could not save hand model" }
        }
    }
}
tasks.named("preBuild") { dependsOn(downloadModel) }
