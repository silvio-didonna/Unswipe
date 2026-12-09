import java.util.Properties

plugins {
  alias(libs.plugins.android.application)
  alias(libs.plugins.compose.compiler)
  alias(libs.plugins.kotlin.serialization)
  alias(libs.plugins.ksp)
  alias(libs.plugins.hilt)
  alias(libs.plugins.roborazzi)
}

// Single source of truth for the version; versionCode = major*10000 + minor*100 + patch (deterministic).
val appVersion: String = providers.gradleProperty("unswipe.versionName").get()
require(Regex("""\d+\.\d+\.\d+""").matches(appVersion)) { "unswipe.versionName must be MAJOR.MINOR.PATCH, got '$appVersion'" }
val appVersionCode: Int = appVersion.split(".").map { it.toInt() }.let { (ma, mi, pa) ->
  require(mi in 0..99 && pa in 0..99) { "unswipe.versionName minor and patch must be 0..99 (versionCode packing), got '$appVersion'" }
  ma * 10000 + mi * 100 + pa
}

// Release signing from env vars or a git-ignored keystore.properties; absent means an unsigned release APK.
val keystoreProps = Properties().apply {
  val f = providers.fileContents(rootProject.layout.projectDirectory.file("keystore.properties")) // tracked by the configuration cache
  if (f.asBytes.isPresent) load(f.asBytes.get().inputStream())
}
fun signingValue(envName: String, propName: String): String? =
  System.getenv(envName)?.takeIf { it.isNotBlank() } ?: keystoreProps.getProperty(propName)
val releaseKeystore = signingValue("UNSWIPE_KEYSTORE_FILE", "storeFile")

android {
  namespace = "io.github.silviodidonna.unswipe"
  compileSdk {
    version = release(37) { minorApiLevel = 2 }
  }
  defaultConfig {
    applicationId = "io.github.silviodidonna.unswipe"
    minSdk = 26
    targetSdk = 37
    versionCode = appVersionCode
    versionName = appVersion
    testInstrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"
  }
  // No dependency metadata blob (it is signed into the APK/AAB). Builds are NOT bit-reproducible because of R8 (DECISIONS #28).
  dependenciesInfo {
    includeInApk = false
    includeInBundle = false
  }
  signingConfigs {
    if (releaseKeystore != null) {
      // AGP only says "Keystore file not set" when a password or alias is missing, so name the missing one.
      listOf("storePassword" to "UNSWIPE_KEYSTORE_PASSWORD", "keyAlias" to "UNSWIPE_KEY_ALIAS", "keyPassword" to "UNSWIPE_KEY_PASSWORD").forEach { (prop, env) ->
        require(signingValue(env, prop) != null) { "Signing: '$prop' is missing in keystore.properties (or env $env)" }
      }
      create("release") {
        storeFile = rootProject.file(releaseKeystore)
        storePassword = signingValue("UNSWIPE_KEYSTORE_PASSWORD", "storePassword")
        keyAlias = signingValue("UNSWIPE_KEY_ALIAS", "keyAlias")
        keyPassword = signingValue("UNSWIPE_KEY_PASSWORD", "keyPassword")
      }
    }
  }
  buildTypes {
    release {
      isMinifyEnabled = true
      isShrinkResources = true
      proguardFiles(getDefaultProguardFile("proguard-android-optimize.txt"), "proguard-rules.pro")
      // Never the debug key: without a keystore the APK stays unsigned (CI builds it unsigned; releases are signed locally with the developer key).
      signingConfig = signingConfigs.findByName("release")
      // Do not embed the git commit hash (META-INF/version-control-info.textproto) in the APK.
      vcsInfo.include = false
    }
  }
  compileOptions {
    sourceCompatibility = JavaVersion.VERSION_17
    targetCompatibility = JavaVersion.VERSION_17
  }
  buildFeatures {
    compose = true
  }
  testOptions {
    // Robolectric needs the merged resources and manifest to run Compose tests on the JVM.
    unitTests.isIncludeAndroidResources = true
  }
  lint {
    warningsAsErrors = true
    abortOnError = true
    // Version bumps come from Dependabot; these checks depend on the network and would make CI flaky.
    disable += setOf("NewerVersionAvailable", "GradleDependency", "AndroidGradlePluginVersion")
  }
}

ksp {
  arg("room.schemaLocation", "$projectDir/schemas")
}

dependencies {
  implementation(platform(libs.androidx.compose.bom))
  implementation(libs.androidx.core.ktx)
  implementation(libs.androidx.core.splashscreen)
  implementation(libs.androidx.lifecycle.runtime.ktx)
  implementation(libs.androidx.lifecycle.runtime.compose)
  implementation(libs.androidx.activity.compose)
  implementation(libs.androidx.compose.ui)
  implementation(libs.androidx.compose.material3)
  implementation(libs.androidx.compose.material.icons.core)

  implementation(libs.androidx.navigation3.runtime)
  implementation(libs.androidx.navigation3.ui)
  implementation(libs.androidx.lifecycle.viewmodel.navigation3)
  implementation(libs.androidx.hilt.lifecycle.viewmodel.compose)
  implementation(libs.androidx.biometric)
  implementation(libs.hilt.android)
  ksp(libs.hilt.compiler)

  implementation(libs.room.runtime)
  implementation(libs.room.ktx)
  implementation(libs.room.paging)
  implementation(libs.androidx.paging.runtime)
  implementation(libs.androidx.paging.compose)
  ksp(libs.room.compiler)
  implementation(libs.androidx.sqlite)
  implementation(libs.sqlcipher.android)
  implementation(libs.kotlinx.serialization.json)

  testImplementation(libs.junit)
  testImplementation(libs.kotlinx.coroutines.test)
  testImplementation(libs.androidx.paging.testing)

  testImplementation(libs.robolectric)
  testImplementation(libs.androidx.test.ext.junit)
  testImplementation(platform(libs.androidx.compose.bom))
  testImplementation(libs.androidx.compose.ui.test.junit4)
  testImplementation(libs.roborazzi)
  testImplementation(libs.roborazzi.compose)
  debugImplementation(libs.androidx.compose.ui.test.manifest)

  androidTestImplementation(libs.androidx.test.runner)
  androidTestImplementation(libs.androidx.test.ext.junit)
}
