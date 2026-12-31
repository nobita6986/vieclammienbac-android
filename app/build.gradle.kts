import com.google.gms.googleservices.GoogleServicesPlugin.MissingGoogleServicesStrategy
import java.util.Properties

plugins {
  alias(libs.plugins.android.application)
  alias(libs.plugins.kotlin.compose)
  alias(libs.plugins.google.services)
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

  val explicitPortalUrl = readConfigValue("VLMB_PORTAL_URL") ?: readConfigValue("VLMB_PUBLIC_JOBS_URL")
  val prodPortalUrl = explicitPortalUrl ?: "https://hrpartner.vn"
  val uatPortalUrl = explicitPortalUrl ?: "https://x-ai.click"
  val workerLoginEnabled = readConfigValue("VLMB_WORKER_LOGIN_ENABLED")?.toBooleanStrictOrNull() ?: true

  defaultConfig {
    applicationId = "vn.com.vieclammienbac.app"
    minSdk = 24
    targetSdk = 36
    versionCode = 27
    versionName = "1.0.1.30122026"

    testInstrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"

    buildConfigField("String", "PUBLIC_JOBS_PORTAL_URL", "\"$prodPortalUrl\"")
    buildConfigField("String", "WORKER_API_BASE_URL", "\"$prodPortalUrl\"")
    buildConfigField("boolean", "WORKER_LOGIN_ENABLED", "$workerLoginEnabled")
  }

  signingConfigs {
    create("debugConfig") {
      storeFile = file("${rootDir}/debug.keystore")
      storePassword = "android"
      keyAlias = "androiddebugkey"
      keyPassword = "android"
    }
    val releaseKeystorePath = readConfigValue("KEYSTORE_PATH")
    val releaseKeystoreFile = releaseKeystorePath?.let { file(it) }
    if (releaseKeystoreFile != null && releaseKeystoreFile.isFile) {
      create("release") {
        storeFile = releaseKeystoreFile
        storePassword = readConfigValue("STORE_PASSWORD")
        keyAlias = readConfigValue("KEY_ALIAS") ?: "upload"
        keyPassword = readConfigValue("KEY_PASSWORD")
      }
    }
  }

  buildTypes {
    release {
      isCrunchPngs = false
      isMinifyEnabled = true
      isShrinkResources = true
      ndk {
        debugSymbolLevel = "FULL"
      }
      proguardFiles(getDefaultProguardFile("proguard-android-optimize.txt"), "proguard-rules.pro")
      signingConfigs.findByName("release")?.let { signingConfig = it }
    }
    debug {
      signingConfig = signingConfigs.getByName("debugConfig")
      buildConfigField("String", "PUBLIC_JOBS_PORTAL_URL", "\"$uatPortalUrl\"")
      buildConfigField("String", "WORKER_API_BASE_URL", "\"$uatPortalUrl\"")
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

val configuredSdkDirPath: String? = Properties().apply {
  val localProps = rootProject.file("local.properties")
  if (localProps.isFile) {
    localProps.inputStream().use { load(it) }
  }
}.getProperty("sdk.dir") ?: System.getenv("ANDROID_HOME") ?: System.getenv("ANDROID_SDK_ROOT")

tasks.matching { it.name == "extractReleaseNativeDebugMetadata" }.configureEach {
  val sdkDirSnapshot = configuredSdkDirPath
  val mergedNativeLibsDirProvider = layout.buildDirectory
    .dir("intermediates/merged_native_libs/release/mergeReleaseNativeLibs/out/lib")
  val metadataOutDirProvider = layout.buildDirectory
    .dir("intermediates/native_debug_metadata/release/extractReleaseNativeDebugMetadata/out")
  doLast {
    val mergedNativeLibsDir = mergedNativeLibsDirProvider.get().asFile
    val metadataOutDir = metadataOutDirProvider.get().asFile
    if (!mergedNativeLibsDir.isDirectory) return@doLast

    val ndkRoot = sdkDirSnapshot?.let { File(it, "ndk") }
    val objcopyExe = ndkRoot
      ?.listFiles()
      ?.filter { it.isDirectory }
      ?.sortedByDescending { it.name }
      ?.firstNotNullOfOrNull { ndkVerDir ->
        val prebuiltRoot = File(ndkVerDir, "toolchains/llvm/prebuilt")
        prebuiltRoot.listFiles()?.firstNotNullOfOrNull { hostDir ->
          listOf("llvm-objcopy.exe", "llvm-objcopy")
            .map { File(hostDir, "bin/$it") }
            .firstOrNull { it.isFile }
        }
      } ?: return@doLast

    mergedNativeLibsDir.walkTopDown()
      .filter { it.isFile && it.extension.equals("so", ignoreCase = true) }
      .forEach { soFile ->
        val abi = soFile.parentFile.name
        val outAbiDir = File(metadataOutDir, abi).apply { mkdirs() }
        val dbgFile = File(outAbiDir, "${soFile.name}.dbg")
        val symFile = File(outAbiDir, "${soFile.name}.sym")
        if (!dbgFile.exists() && !symFile.exists()) {
          val proc = ProcessBuilder(
            objcopyExe.absolutePath,
            "--only-keep-debug",
            soFile.absolutePath,
            dbgFile.absolutePath
          ).redirectErrorStream(true).start()
          proc.inputStream.bufferedReader().readText()
          if (proc.waitFor() != 0 || !dbgFile.isFile) {
            soFile.copyTo(dbgFile, overwrite = true)
          }
        }
      }
  }
}

googleServices { missingGoogleServicesStrategy = MissingGoogleServicesStrategy.WARN }

dependencies {
  constraints {
    implementation(libs.androidx.fragment) {
      because("Upgrade transitive androidx.fragment:1.1.0 from play-services-basement to satisfy Google Play SDK Index (1.2.1+)")
    }
  }
  implementation(platform(libs.androidx.compose.bom))
  implementation(platform(libs.firebase.bom))
  implementation(libs.firebase.messaging)
  implementation(libs.androidx.activity.compose)
  implementation(libs.androidx.browser)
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
  implementation(libs.play.services.location)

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
