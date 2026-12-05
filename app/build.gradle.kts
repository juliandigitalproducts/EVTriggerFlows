import com.android.build.api.variant.FilterConfiguration
import org.jetbrains.kotlin.gradle.dsl.JvmTarget
import java.util.Properties

plugins {
  alias(libs.plugins.android.application)
  alias(libs.plugins.kotlin.compose)
  alias(libs.plugins.kotlin.serialization)
  alias(libs.plugins.aboutlibraries.android)
}

aboutLibraries {
  // Shared license overrides (play-services-wearable is proprietary). Path is not the module parent.
  collect {
    configPath.set(layout.projectDirectory.dir("../config/aboutlibraries"))
  }
  export {
    prettyPrint.set(true)
  }
}

// Google Play build (-PevtfPlay, set for the App Bundles that are built locally, see README): no PayPal/APK links. Same package name as the APKs.
val playBuild = project.hasProperty("evtfPlay")
val evtfApplicationId = "de.juliandigitalproducts.evtriggerflows"

val versionProps = Properties().apply {
  load(rootProject.file("version.properties").inputStream())
}

// versionCode scheme (release 0.1.8, docs/BUILD.md): version.properties holds the base; every file adds one digit.
// armeabi-v7a APK = base*10+1, arm64-v8a APK = base*10+2, App Bundle (and every non-split build) = base*10+3.
// The watch uses its own base (1,000,000 + base, see wear/build.gradle.kts), so phone and watch never collide.
val versionBase = versionProps.getProperty("versionCode").toInt()
val abiDigit = mapOf("armeabi-v7a" to 1, "arm64-v8a" to 2)
// -PevtfAllAbis keeps every ABI in one APK: for x86_64 emulators (tools/smoke.sh, tools/ui-shots.sh).
val allAbis = project.hasProperty("evtfAllAbis")
// APKs: one per ABI (arm64-v8a + armeabi-v7a, no universal APK, no x86). The Play bundle needs no APK splits
// (Play splits by itself), it keeps the same two ABIs through ndk.abiFilters (AGP forbids both at once).
val abiSplits = !allAbis && !playBuild

android {
  namespace = "de.juliandigitalproducts.evtriggerflows"
  compileSdk = 37

  defaultConfig {
    applicationId = evtfApplicationId
    minSdk = 31
    targetSdk = 37
    // Single source for local and CI builds (code review A5): version.properties (scheme above).
    versionCode = versionBase * 10 + 3
    versionName = versionProps.getProperty("versionName")
    if (playBuild && !allAbis) ndk { abiFilters += abiDigit.keys }
    vectorDrawables.useSupportLibrary = true
    // E2E tests (app/src/androidTest), run on a device or emulator: see README → Tests.
    testInstrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"
    // Google Play build: no APK download links (Play's device-abuse policy), the watch app comes from Play.
    buildConfigField("boolean", "PLAY_STORE", playBuild.toString())
  }

  // Google Play build: drops ACCESS_BACKGROUND_LOCATION and the proximity boot receiver (src/play/AndroidManifest.xml).
  if (playBuild) {
    sourceSets.getByName("debug").manifest.srcFile("src/play/AndroidManifest.xml")
    sourceSets.getByName("release").manifest.srcFile("src/play/AndroidManifest.xml")
  }

  val releaseStoreFile = System.getenv("EVTF_KEYSTORE_FILE")

  // Release builds are signed only with the real key (CI secrets). Without it the APK stays unsigned —
  // never fall back to a debug key, so nobody can ship an update that inherits EV Trigger Flows's vehicle key.
  signingConfigs {
    if (!releaseStoreFile.isNullOrBlank()) {
      create("release") {
        storeFile = file(releaseStoreFile)
        storePassword = System.getenv("EVTF_KEYSTORE_PASSWORD")
        keyAlias = System.getenv("EVTF_KEY_ALIAS")
        keyPassword = System.getenv("EVTF_KEY_PASSWORD")
      }
    }
  }

  splits {
    abi {
      isEnable = abiSplits
      reset()
      include(*abiDigit.keys.toTypedArray())
      isUniversalApk = false
    }
  }

  buildFeatures {
    compose = true
    buildConfig = true
  }

  buildTypes {
    release {
      if (!releaseStoreFile.isNullOrBlank()) signingConfig = signingConfigs.getByName("release")
      isMinifyEnabled = true
      isShrinkResources = true
      proguardFiles(
        getDefaultProguardFile("proguard-android-optimize.txt"),
        "proguard-rules.pro",
      )
    }
  }

  compileOptions {
    sourceCompatibility = JavaVersion.VERSION_17
    targetCompatibility = JavaVersion.VERSION_17
  }
  lint { abortOnError = true }
  // E2E tests: window/transition animations off while instrumented tests run (the tests also set the animator scale).
  testOptions { animationsDisabled = true }
}

kotlin {
  compilerOptions { jvmTarget.set(JvmTarget.JVM_17) }
}

// One versionCode per ABI APK (scheme above); the bundle and non-split builds keep base*10+3 from defaultConfig.
androidComponents {
  onVariants { variant ->
    variant.outputs.forEach { output ->
      val abi = output.filters.firstOrNull { it.filterType == FilterConfiguration.FilterType.ABI }?.identifier
      abiDigit[abi]?.let { output.versionCode.set(versionBase * 10 + it) }
    }
  }
}

dependencies {
  implementation(project(":core"))

  implementation(libs.androidx.core.ktx)
  implementation(libs.androidx.lifecycle.runtime.ktx)
  implementation(libs.androidx.lifecycle.viewmodel.compose)
  implementation(libs.androidx.lifecycle.runtime.compose)
  implementation(libs.androidx.activity.compose)
  implementation(platform(libs.androidx.compose.bom))
  implementation(libs.androidx.ui)
  implementation(libs.androidx.ui.graphics)
  implementation(libs.androidx.ui.tooling.preview)
  implementation(libs.androidx.material3)
  implementation(libs.androidx.material.icons.extended)
  implementation(libs.androidx.navigation.compose)
  implementation(libs.androidx.datastore.preferences)
  implementation(libs.androidx.glance.appwidget)
  implementation(libs.androidx.work.runtime.ktx)
  implementation(libs.androidx.splashscreen)
  implementation(libs.androidx.biometric)
  implementation(libs.androidx.fragment.ktx)
  implementation(libs.kotlinx.serialization.json)
  implementation(libs.kotlinx.coroutines.android)
  implementation(libs.play.services.wearable)
  implementation(libs.aboutlibraries.compose.m3)

  debugImplementation(libs.androidx.ui.tooling)
  testImplementation(libs.junit)

  androidTestImplementation(platform(libs.androidx.compose.bom))
  androidTestImplementation(libs.androidx.ui.test.junit4)
  androidTestImplementation(libs.androidx.test.runner)
  androidTestImplementation(libs.androidx.test.core)
  androidTestImplementation(libs.androidx.test.rules)
  androidTestImplementation(libs.androidx.test.ext.junit)
  androidTestImplementation(libs.androidx.test.uiautomator)
  debugImplementation(libs.androidx.ui.test.manifest)
}

tasks.matching { it.name == "testDebugUnitTest" }.configureEach {
  dependsOn("prepareLibraryDefinitionsDebug")
}
