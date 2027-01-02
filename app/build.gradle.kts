import java.net.URI

plugins {
    id("com.android.application")
    id("org.jetbrains.kotlin.plugin.compose")
}

val releaseKeystoreFile = file("release-keystore.jks")

val releaseStorePassword: String? = System.getenv("ANDROID_KEYSTORE_PASSWORD")
val releaseKeyAlias: String? = System.getenv("ANDROID_KEY_ALIAS")
val releaseKeyPassword: String? = System.getenv("ANDROID_KEY_PASSWORD")

val releaseSigningEnabled =
    releaseKeystoreFile.isFile &&
        !releaseStorePassword.isNullOrBlank() &&
        !releaseKeyAlias.isNullOrBlank() &&
        !releaseKeyPassword.isNullOrBlank()

android {
    namespace = "nitis.kuvi.agent"
    compileSdk = 36

    defaultConfig {
        applicationId = "nitis.kuvi.agent"
        minSdk = 26
        targetSdk = 35
        versionCode = 1
        versionName = "0.1"
    }

    signingConfigs {
        create("release") {
            storeFile = releaseKeystoreFile
            storePassword = releaseStorePassword
            keyAlias = releaseKeyAlias
            keyPassword = releaseKeyPassword
        }
    }

    buildTypes {
        release {
            isMinifyEnabled = false

            if (releaseSigningEnabled) {
                signingConfig = signingConfigs.getByName("release")
            }
        }
    }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }

    buildFeatures {
        compose = true
    }
}

kotlin {
    compilerOptions {
        jvmTarget = org.jetbrains.kotlin.gradle.dsl.JvmTarget.JVM_17
    }
}

val wakeWordModelFile = layout.projectDirectory.file("src/main/assets/wakeword/kuvi.onnx").asFile
val wakeWordTaskRequestedManually = gradle.startParameter.taskNames.any {
    it == "downloadWakeWordModel" || it.endsWith(":downloadWakeWordModel")
}

val downloadWakeWordModel = tasks.register("downloadWakeWordModel") {
    group = "kuvi"
    description = "Downloads the bundled wake-word ONNX model if missing, or when invoked directly."

    val modelFile = wakeWordModelFile
    val modelUrl = providers.gradleProperty("kuviWakeWordModelUrl")
        .orElse("https://github.com/NiTiSon/kuvi-onnx/releases/download/1/kuvi.onnx")
    val forceDownload = providers.gradleProperty("forceWakeWordDownload")
        .map(String::toBoolean)
        .orElse(wakeWordTaskRequestedManually)

    outputs.file(modelFile)
    outputs.upToDateWhen { !forceDownload.get() }

    doLast {
        if (modelFile.isFile && !forceDownload.get()) {
            logger.lifecycle("Wake-word model already present: ${modelFile.relativeTo(project.projectDir)}")
            return@doLast
        }

        modelFile.parentFile.mkdirs()
        val tempFile = File(modelFile.parentFile, "${modelFile.name}.part")
        val url = modelUrl.get()
        logger.lifecycle("Downloading wake-word model from $url")

        try {
            val connection = URI(url).toURL().openConnection()
            connection.connectTimeout = 30_000
            connection.readTimeout = 120_000
            connection.setRequestProperty("User-Agent", "kuvi-agent-gradle")
            connection.getInputStream().use { input ->
                tempFile.outputStream().use { output -> input.copyTo(output) }
            }
            check(tempFile.length() > 1_000_000L) {
                "Downloaded wake-word model is too small: ${tempFile.length()} bytes"
            }
            if (modelFile.exists()) {
                modelFile.delete()
            }
            if (!tempFile.renameTo(modelFile)) {
                tempFile.copyTo(modelFile, overwrite = true)
                tempFile.delete()
            }
            logger.lifecycle("Wake-word model saved to ${modelFile.relativeTo(project.projectDir)}")
        } catch (e: Exception) {
            tempFile.delete()
            throw GradleException("Failed to download wake-word model from $url", e)
        }
    }
}

tasks.named("preBuild") {
    dependsOn(downloadWakeWordModel)
}

dependencies {
    implementation(platform("androidx.compose:compose-bom:2026.03.01"))
    implementation("androidx.compose.ui:ui")
    implementation("androidx.compose.ui:ui-graphics")
    implementation("androidx.compose.ui:ui-tooling-preview")
    implementation("androidx.compose.foundation:foundation")
    implementation("androidx.compose.material3:material3")
    implementation("androidx.compose.material:material-icons-extended")

    implementation("androidx.activity:activity-compose:1.11.0")
    implementation("androidx.appcompat:appcompat:1.7.1")
    implementation("androidx.core:core-ktx:1.17.0")
    implementation("androidx.lifecycle:lifecycle-runtime-compose:2.9.4")
    implementation("androidx.lifecycle:lifecycle-viewmodel-compose:2.9.4")

    implementation("dev.chrisbanes.haze:haze:1.7.2")
    implementation("com.microsoft.onnxruntime:onnxruntime-android:1.32.0")

    debugImplementation("androidx.compose.ui:ui-tooling")
    debugImplementation("androidx.compose.ui:ui-test-manifest")
}
