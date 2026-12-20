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
  collect {
    configPath.set(layout.projectDirectory.dir("../config/aboutlibraries"))
  }
  export {
    prettyPrint.set(true)
  }
}

// The watch has its own versionCode base 1,000,000 above the phone's: Google Play needs a unique versionCode for every
// uploaded file of the package (phone and watch share it), and phone and watch are released together.
val WEAR_VERSION_CODE_OFFSET = 1_000_000

// Same package name as the phone app (the Data Layer only connects apps with the same package and key).
val evtfApplicationId = "de.juliandigitalproducts.evtriggerflows"

val versionProps = Properties().apply {
  load(rootProject.file("version.properties").inputStream())
}

// versionCode scheme (release 0.1.8, docs/BUILD.md), like the phone but on the watch base (1,000,000 + base):
// armeabi-v7a APK = wearBase*10+1, arm64-v8a APK = wearBase*10+2, App Bundle (and every non-split build) = wearBase*10+3.
// Example base 9: phone 91/92/93, watch 10000091/10000092/10000093 (above the old 1000008 of 1.0.7).
val wearVersionBase = WEAR_VERSION_CODE_OFFSET + versionProps.getProperty("versionCode").toInt()
val abiDigit = mapOf("armeabi-v7a" to 1, "arm64-v8a" to 2)
// Google Play build (-PevtfPlay): bundle with both ARM ABIs, no APK splits.
val playBuild = project.hasProperty("evtfPlay")
// -PevtfAllAbis keeps every ABI in one APK: for x86_64 emulators (tools/wear-shots.sh).
val allAbis = project.hasProperty("evtfAllAbis")
// APKs: one per ABI. 64-bit and 32-bit ARM: e.g. Galaxy Watch 4–6 run a 32-bit (armeabi-v7a) system.
val abiSplits = !allAbis && !playBuild

android {
  namespace = "de.juliandigitalproducts.evtriggerflows.wear"
  compileSdk = 37

  defaultConfig {
    applicationId = evtfApplicationId
    testInstrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"
    minSdk = 30
    targetSdk = 37
    versionCode = wearVersionBase * 10 + 3
    versionName = versionProps.getProperty("versionName")
    if (playBuild && !allAbis) ndk { abiFilters += abiDigit.keys }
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
}

kotlin {
  compilerOptions { jvmTarget.set(JvmTarget.JVM_17) }
}

// One versionCode per ABI APK (scheme above); the bundle and non-split builds keep wearBase*10+3 from defaultConfig.
androidComponents {
  onVariants { variant ->
    variant.outputs.forEach { output ->
      val abi = output.filters.firstOrNull { it.filterType == FilterConfiguration.FilterType.ABI }?.identifier
      abiDigit[abi]?.let { output.versionCode.set(wearVersionBase * 10 + it) }
    }
  }
}

dependencies {
  androidTestImplementation(platform(libs.androidx.compose.bom))
  androidTestImplementation(libs.androidx.ui.test.junit4)
  androidTestImplementation(libs.androidx.test.runner)
  androidTestImplementation(libs.androidx.test.ext.junit)
  debugImplementation(libs.androidx.ui.test.manifest)

  implementation(project(":core"))
  implementation(libs.androidx.work.runtime.ktx)

  implementation(libs.androidx.core.ktx)
  implementation(libs.androidx.activity.compose)
  implementation(platform(libs.androidx.compose.bom))
  implementation(libs.androidx.ui)
  implementation(libs.androidx.ui.graphics)
  implementation(libs.androidx.material.icons.extended)
  implementation(libs.androidx.compose.foundation)
  implementation(libs.wear.compose.material)
  implementation(libs.wear.compose.foundation)
  implementation(libs.wear.compose.navigation)
  implementation(libs.wear.tiles)
  implementation(libs.wear.protolayout)
  implementation(libs.wear.protolayout.material)
  implementation(libs.wear.protolayout.expression)
  implementation(libs.watchface.complications.data.source.ktx)
  implementation(libs.play.services.wearable)
  implementation(libs.wear.remote.interactions)
  implementation(libs.kotlinx.coroutines.play.services)
  implementation(libs.concurrent.futures)
  implementation(libs.kotlinx.coroutines.android)
  implementation(libs.kotlinx.serialization.json)
  implementation(libs.aboutlibraries.core)

  debugImplementation(libs.androidx.ui.tooling)
}
