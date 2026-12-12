import com.google.gms.googleservices.GoogleServicesPlugin.MissingGoogleServicesStrategy

plugins {
  alias(libs.plugins.android.application)
  alias(libs.plugins.kotlin.compose)
  alias(libs.plugins.google.devtools.ksp)
  alias(libs.plugins.roborazzi)
  alias(libs.plugins.google.services)
}

fun loadRootEnv(): Map<String, String> {
  val values = mutableMapOf<String, String>()
  for (envFile in listOf(rootProject.file("../.env.example"), rootProject.file("../.env"))) {
    if (envFile.exists()) {
      envFile.readLines().forEach { rawLine ->
        val line = rawLine.trim()
        if (line.isNotEmpty() && !line.startsWith("#") && line.contains("=")) {
          val idx = line.indexOf('=')
          val key = line.substring(0, idx).trim()
          val value = line.substring(idx + 1).trim().removeSurrounding("\"").removeSurrounding("'")
          if (key.isNotEmpty()) values[key] = value
        }
      }
    }
  }
  return values
}

val rootEnv = loadRootEnv()
fun envOrDefault(key: String, default: String = ""): String =
  System.getenv(key)?.takeIf { it.isNotBlank() } ?: rootEnv[key] ?: default
fun String.asBuildConfigString(): String =
  "\"${this.replace("\\", "\\\\").replace("\"", "\\\"")}\""

android {
  namespace = "com.example"
  compileSdk { version = release(36) { minorApiLevel = 1 } }

  defaultConfig {
    applicationId = "com.aistudio.foodhubadmin.v2"
    minSdk = 24
    targetSdk = 36
    versionCode = 1
    versionName = "1.0"

    testInstrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"

    buildConfigField("String", "GEMINI_API_KEY", envOrDefault("GEMINI_API_KEY").asBuildConfigString())
    buildConfigField("String", "ADMIN_DEFAULT_EMAIL", envOrDefault("ADMIN_DEFAULT_EMAIL").asBuildConfigString())
    buildConfigField("String", "ADMIN_DEFAULT_PASSWORD", envOrDefault("ADMIN_DEFAULT_PASSWORD").asBuildConfigString())
    buildConfigField("String", "ADMIN_PARTNER_DEMO_PASSWORD", envOrDefault("ADMIN_PARTNER_DEMO_PASSWORD").asBuildConfigString())
    buildConfigField("String", "ADMIN_SECURITY_PIN", envOrDefault("ADMIN_SECURITY_PIN").asBuildConfigString())
    buildConfigField("String", "ADMIN_MFA_PIN", envOrDefault("ADMIN_MFA_PIN").asBuildConfigString())
  }

  signingConfigs {
    create("release") {
      val keystorePath = envOrDefault("KEYSTORE_PATH").ifBlank { "${rootDir}/my-upload-key.jks" }
      storeFile = file(keystorePath)
      storePassword = envOrDefault("STORE_PASSWORD").ifBlank { null }
      keyAlias = envOrDefault("KEY_ALIAS", "upload")
      keyPassword = envOrDefault("KEY_PASSWORD").ifBlank { null }
    }

  }

  buildTypes {
    release {
      isCrunchPngs = false
      isMinifyEnabled = false
      proguardFiles(getDefaultProguardFile("proguard-android-optimize.txt"), "proguard-rules.pro")
      signingConfig = signingConfigs.getByName("release")
    }
    debug {  }
  }
  compileOptions {
    sourceCompatibility = JavaVersion.VERSION_11
    targetCompatibility = JavaVersion.VERSION_11
  }
  buildFeatures {
    compose = true
    buildConfig = true
  }
  testOptions { unitTests { isIncludeAndroidResources = true } }
}

// Environment variables are loaded from the single root ../.env file above.

googleServices { missingGoogleServicesStrategy = MissingGoogleServicesStrategy.WARN }

// Some unused dependencies are commented out below instead of being removed.
// This makes it easy to add them back in the future if needed.
dependencies {
  implementation(platform(libs.androidx.compose.bom))
  implementation(platform(libs.firebase.bom))
  // implementation(libs.accompanist.permissions)
  implementation(libs.androidx.activity.compose)
  // implementation(libs.androidx.camera.camera2)
  // implementation(libs.androidx.camera.core)
  // implementation(libs.androidx.camera.lifecycle)
  // implementation(libs.androidx.camera.view)
  implementation(libs.androidx.compose.material.icons.core)
  implementation(libs.androidx.compose.material.icons.extended)
  implementation(libs.androidx.compose.material3)
  implementation(libs.androidx.compose.ui)
  implementation(libs.androidx.compose.ui.graphics)
  implementation(libs.androidx.compose.ui.tooling.preview)
  implementation(libs.androidx.core.ktx)
  // implementation(libs.androidx.datastore.preferences)
  implementation(libs.androidx.lifecycle.runtime.compose)
  implementation(libs.androidx.lifecycle.runtime.ktx)
  implementation(libs.androidx.lifecycle.viewmodel.compose)
  implementation(libs.androidx.navigation.compose)
  implementation(libs.androidx.room.ktx)
  implementation(libs.androidx.room.runtime)
  implementation(libs.coil.compose)
  implementation(libs.converter.moshi)
  implementation(libs.firebase.ai)
  // Uncomment to use Firestore:
  implementation(libs.firebase.firestore)

  // Firebase Auth with Google Sign-In requires all of the following to be uncommented together.
  // If you are using Firebase Auth with other providers (e.g. Email/Password), you may only need
  // firebase-auth.
  implementation(libs.firebase.auth)
  // implementation(libs.androidx.credentials)
  // implementation(libs.androidx.credentials.play.services)
  // implementation(libs.googleid)
  implementation(libs.firebase.appcheck.recaptcha)
  implementation(libs.kotlinx.coroutines.android)
  implementation(libs.kotlinx.coroutines.core)
  implementation(libs.logging.interceptor)
  implementation(libs.moshi.kotlin)
  implementation(libs.okhttp)
  implementation(libs.play.services.location)
  implementation(libs.retrofit)
  testImplementation(libs.androidx.compose.ui.test.junit4)
  testImplementation(libs.androidx.core)
  testImplementation(libs.androidx.junit)
  testImplementation(libs.junit)
  testImplementation(libs.kotlinx.coroutines.test)
  testImplementation(libs.robolectric)
  testImplementation(libs.roborazzi)
  testImplementation(libs.roborazzi.compose)
  testImplementation(libs.roborazzi.junit.rule)
  androidTestImplementation(platform(libs.androidx.compose.bom))
  androidTestImplementation(libs.androidx.compose.ui.test.junit4)
  androidTestImplementation(libs.androidx.espresso.core)
  androidTestImplementation(libs.androidx.junit)
  androidTestImplementation(libs.androidx.runner)
  debugImplementation(libs.androidx.compose.ui.test.manifest)
  debugImplementation(libs.androidx.compose.ui.tooling)
  "ksp"(libs.androidx.room.compiler)
  "ksp"(libs.moshi.kotlin.codegen)
}
