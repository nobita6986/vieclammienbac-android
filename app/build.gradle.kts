import java.util.Properties

plugins {
  alias(libs.plugins.android.application)
  alias(libs.plugins.kotlin.compose)
}

android {
  namespace = "vn.com.vieclammienbac.app"
  compileSdk { version = release(36) { minorApiLevel = 1 } }

  val envProps = Properties().apply {
    val envFile = rootProject.file(".env")
    if (envFile.isFile) {
      envFile.inputStream().use { stream -> load(stream) }
    }
  }

  fun readConfigValue(key: String): String? =
    (project.findProperty(key) as? String)?.trim()?.takeIf { it.isNotEmpty() }
      ?: System.getenv(key)?.trim()?.takeIf { it.isNotEmpty() }
      ?: envProps.getProperty(key)?.trim()?.takeIf { it.isNotEmpty() }

  val publicJobsPortalUrl = readConfigValue("VLMB_PUBLIC_JOBS_URL") ?: "https://vieclammienbac.com.vn"
  val workerApiBaseUrl = readConfigValue("VLMB_WORKER_API_URL") ?: "https://bi.hrpartner.vn"
  val workerLoginEnabled = readConfigValue("VLMB_WORKER_LOGIN_ENABLED")?.toBooleanStrictOrNull() ?: false

  defaultConfig {
    applicationId = "vn.com.vieclammienbac.app"
    minSdk = 24
    targetSdk = 36
    versionCode = 1
    versionName = "1.0.1.30112026"

    testInstrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"

    buildConfigField("String", "PUBLIC_JOBS_PORTAL_URL", "\"$publicJobsPortalUrl\"")
    buildConfigField("String", "WORKER_API_BASE_URL", "\"$workerApiBaseUrl\"")
    buildConfigField("boolean", "WORKER_LOGIN_ENABLED", "$workerLoginEnabled")
  }

  signingConfigs {
    create("debugConfig") {
      storeFile = file("${rootDir}/debug.keystore")
      storePassword = "android"
      keyAlias = "androiddebugkey"
      keyPassword = "android"
    }
    val releaseKeystorePath = System.getenv("KEYSTORE_PATH")
    if (!releaseKeystorePath.isNullOrBlank()) {
      create("release") {
        storeFile = file(releaseKeystorePath)
        storePassword = System.getenv("STORE_PASSWORD")
        keyAlias = System.getenv("KEY_ALIAS") ?: "upload"
        keyPassword = System.getenv("KEY_PASSWORD")
      }
    }
  }

  buildTypes {
    release {
      isCrunchPngs = false
      isMinifyEnabled = true
      isShrinkResources = true
      proguardFiles(getDefaultProguardFile("proguard-android-optimize.txt"), "proguard-rules.pro")
      signingConfigs.findByName("release")?.let { signingConfig = it }
    }
    debug {
      signingConfig = signingConfigs.getByName("debugConfig")
    }
  }

  compileOptions {
    sourceCompatibility = JavaVersion.VERSION_11
    targetCompatibility = JavaVersion.VERSION_11
  }

  buildFeatures {
    compose = true
    buildConfig = true
  }

  testOptions {
    unitTests {
      isIncludeAndroidResources = true
      all { testTask ->
        testTask.systemProperty(
          "robolectric.dependency.repo.url",
          "https://maven-central.storage-download.googleapis.com/maven2"
        )
        testTask.testLogging {
          events("failed")
          exceptionFormat = org.gradle.api.tasks.testing.logging.TestExceptionFormat.FULL
          showExceptions = true
          showCauses = true
          showStackTraces = true
        }
      }
    }
  }

  dependenciesInfo {
    includeInApk = false
    includeInBundle = true
  }
}

dependencies {
  implementation(platform(libs.androidx.compose.bom))
  implementation(libs.androidx.activity.compose)
  implementation(libs.androidx.compose.material.icons.core)
  implementation(libs.androidx.compose.material.icons.extended)
  implementation(libs.androidx.compose.material3)
  implementation(libs.androidx.compose.ui)
  implementation(libs.androidx.compose.ui.graphics)
  implementation(libs.androidx.compose.ui.tooling.preview)
  implementation(libs.androidx.core.ktx)
  implementation(libs.androidx.datastore.preferences)
  implementation(libs.androidx.lifecycle.runtime.compose)
  implementation(libs.androidx.lifecycle.runtime.ktx)
  implementation(libs.androidx.lifecycle.viewmodel.compose)
  implementation(libs.coil.compose)
  implementation(libs.kotlinx.coroutines.android)
  implementation(libs.kotlinx.coroutines.core)
  implementation(libs.okhttp)

  testImplementation(libs.androidx.compose.ui.test.junit4)
  testImplementation(libs.androidx.core)
  testImplementation(libs.androidx.junit)
  testImplementation(libs.junit)
  testImplementation(libs.kotlinx.coroutines.test)
  testImplementation(libs.mockwebserver)
  testImplementation(libs.robolectric)

  androidTestImplementation(platform(libs.androidx.compose.bom))
  androidTestImplementation(libs.androidx.compose.ui.test.junit4)
  androidTestImplementation(libs.androidx.espresso.core)
  androidTestImplementation(libs.androidx.junit)
  androidTestImplementation(libs.androidx.runner)

  debugImplementation(libs.androidx.compose.ui.test.manifest)
  debugImplementation(libs.androidx.compose.ui.tooling)
}
