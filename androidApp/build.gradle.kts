import java.util.Properties
import java.util.Base64
import org.jetbrains.kotlin.gradle.dsl.JvmTarget

plugins {
    alias(libs.plugins.androidApplication)
    alias(libs.plugins.composeCompiler)
}

kotlin {
    compilerOptions {
        jvmTarget = JvmTarget.JVM_11
    }
}
dependencies {
    implementation("androidx.biometric:biometric:1.4.0")
    androidTestImplementation("androidx.test:runner:1.7.0")
    androidTestImplementation("androidx.test.ext:junit:1.3.0")
    implementation("com.google.crypto.tink:tink-android:1.21.0")
    implementation("io.livekit:livekit-android:2.29.2")
    implementation(project(":shared"))
    implementation("com.google.ar:core:1.56.0")
    implementation("com.google.android.gms:play-services-location:21.3.0")
    implementation("com.google.android.gms:play-services-auth:21.3.0")
    implementation("androidx.core:core:1.17.0")

    implementation(libs.androidx.activity.compose)

    implementation(libs.compose.uiToolingPreview)
    debugImplementation(libs.compose.uiTooling)
}

val cloudSettings = Properties().apply {
    val file = rootProject.file("admin/.env.local")
    if (file.exists()) file.inputStream().use { load(it) }
}
fun publicSetting(name: String): String = providers.environmentVariable(name).orNull
    ?: providers.gradleProperty(name).orNull ?: cloudSettings.getProperty(name, "").trim().trim('"', '\'')
val arcoreSettings = Properties().apply {
    val file = rootProject.file("arcore.local.properties")
    if (file.exists()) file.inputStream().use { load(it) }
}
fun arcoreSetting(name: String): String = providers.environmentVariable(name).orNull
    ?: providers.gradleProperty(name).orNull
    ?: arcoreSettings.getProperty(name)?.trim()
    ?: publicSetting(name)
val arcoreAuthMode = arcoreSetting("ARCORE_AUTH_MODE").ifBlank { "api_key" }
require(arcoreAuthMode in setOf("keyless", "api_key")) { "ARCORE_AUTH_MODE must be keyless or api_key" }
val arcoreKeyless = arcoreAuthMode == "keyless"
fun quoted(value: String) = "\"" + value.replace("\\", "\\\\").replace("\"", "\\\"") + "\""
val publicCloudKey = publicSetting("VITE_SUPABASE_ANON_KEY")
val publicMapboxToken = publicSetting("MAPBOX_PUBLIC_TOKEN")
val configuredBasemap = publicSetting("MAP_BASEMAP_PROVIDER").ifBlank { "OPENSTREETMAP" }.uppercase()
require(configuredBasemap in setOf("OPENSTREETMAP", "MAPBOX")) { "Unsupported configured basemap" }
require(configuredBasemap != "MAPBOX" || publicMapboxToken.isNotBlank()) { "Mapbox basemap requires a public token" }
require(publicMapboxToken.isBlank() || publicMapboxToken.startsWith("pk.")) { "Only a public Mapbox token may be embedded" }
require(!publicCloudKey.startsWith("sb_secret_")) { "Only a public Supabase key may be embedded" }
if (publicCloudKey.startsWith("eyJ")) {
    val payload = String(Base64.getUrlDecoder().decode(publicCloudKey.split('.')[1]))
    require(!payload.contains("service_role")) { "Never embed a service role key" }
}
val isPreviewApp = providers.gradleProperty("previewApp").orNull == "true"
val isLiveQaApp = providers.gradleProperty("liveQaApp").orNull == "true"
require(!(isPreviewApp && isLiveQaApp)) { "Choose either offline preview or live QA" }
val appVersion = Properties().apply {
    rootProject.file("android-version.properties").inputStream().use { load(it) }
}
val trackedVersionCode = appVersion.getProperty("versionCode").toInt()
val trackedVersionName = appVersion.getProperty("versionName")
// Release credentials belong to the operator/CI secret store, never to source control.
val releaseStore = providers.environmentVariable("HIVE_RELEASE_STORE_FILE").orNull
val releaseStorePassword = providers.environmentVariable("HIVE_RELEASE_STORE_PASSWORD").orNull
val releaseAlias = providers.environmentVariable("HIVE_RELEASE_KEY_ALIAS").orNull
val releaseKeyPassword = providers.environmentVariable("HIVE_RELEASE_KEY_PASSWORD").orNull
val releaseSigningReady = listOf(releaseStore, releaseStorePassword, releaseAlias, releaseKeyPassword).all { !it.isNullOrBlank() }
val validateHiveReleaseSigning = tasks.register("validateHiveReleaseSigning") {
    doLast {
        check(releaseSigningReady) { "Release signing requires HIVE_RELEASE_STORE_FILE, HIVE_RELEASE_STORE_PASSWORD, HIVE_RELEASE_KEY_ALIAS and HIVE_RELEASE_KEY_PASSWORD." }
        check(!isPreviewApp && !isLiveQaApp) { "Production release must use the live application identity." }
        check(rootProject.file(releaseStore!!).isFile && !releaseStore.endsWith("debug.keystore", ignoreCase = true)) { "Provide an operator-owned release keystore." }
        check(publicSetting("VITE_SUPABASE_URL").startsWith("https://") && publicCloudKey.isNotBlank()) { "Release requires public backend configuration." }
    }
}
tasks.configureEach { if (name == "preReleaseBuild") dependsOn(validateHiveReleaseSigning) }

android {
    namespace = "com.homeapp"
    compileSdk = libs.versions.android.compileSdk.get().toInt()

    defaultConfig {
        testInstrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"
        applicationId = when { isPreviewApp -> "com.homeapp.preview"; isLiveQaApp -> "com.homeapp.liveqa"; else -> "com.homeapp" }
        manifestPlaceholders["arrivalScheme"] = if(isPreviewApp) "hive-preview" else "hive"
        manifestPlaceholders["arcoreKey"] = if (arcoreKeyless) "keyless" else arcoreSetting("ARCORE_API_KEY")
        // Keyless sessions must not contain Google's API_KEY metadata.
        manifestPlaceholders["arcoreCredentialName"] = if (arcoreKeyless) "com.homeapp.ar.AUTHORIZATION" else "com.google.android.ar.API_KEY"
        buildConfigField("boolean", "ENABLE_ARRIVAL_OUTDOOR_AR", (arcoreSetting("ENABLE_ARRIVAL_OUTDOOR_AR")=="true" && (arcoreKeyless || arcoreSetting("ARCORE_API_KEY").isNotBlank())).toString())
        manifestPlaceholders["appLabel"] = if (isLiveQaApp) "Hive Live QA" else "Hive"
        minSdk = libs.versions.android.minSdk.get().toInt()
        targetSdk = libs.versions.android.targetSdk.get().toInt()
        buildConfigField("String", "SUPABASE_URL", quoted(publicSetting("VITE_SUPABASE_URL")))
        buildConfigField("String", "SUPABASE_KEY", quoted(publicCloudKey))
        buildConfigField("boolean", "IS_PREVIEW", isPreviewApp.toString())
        buildConfigField("String", "MAPBOX_PUBLIC_TOKEN", quoted(publicMapboxToken))
        buildConfigField("String", "MAP_BASEMAP_PROVIDER", quoted(configuredBasemap))
        buildConfigField("String", "MAPBOX_STYLE", quoted(publicSetting("MAPBOX_STYLE").ifBlank { "mapbox/streets-v12" }))
        buildConfigField("String", "VALHALLA_BASE_URL", quoted(publicSetting("VALHALLA_BASE_URL").ifBlank { "https://valhalla1.openstreetmap.de" }))
        versionCode = trackedVersionCode
        versionName = trackedVersionName
    }
    packaging {
        resources {
            excludes += "/META-INF/{AL2.0,LGPL2.1}"
        }
    }
    signingConfigs {
        if (releaseSigningReady) create("hiveRelease") {
            storeFile = rootProject.file(releaseStore!!)
            storePassword = releaseStorePassword
            keyAlias = releaseAlias
            keyPassword = releaseKeyPassword
        }
    }
    buildTypes {
        release {
            isDebuggable = false
            if (releaseSigningReady) signingConfig = signingConfigs.getByName("hiveRelease")
            isMinifyEnabled = false
            proguardFiles(
                getDefaultProguardFile("proguard-android-optimize.txt"),
                "proguard-rules.pro"
            )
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
}

// Name each variant's APK and export every produced APK into <project root>/apk
val projectApkDir = rootProject.layout.projectDirectory.dir("apk")
androidComponents {
    onVariants(selector().all()) { variant ->
        val upperVariant = variant.name.replaceFirstChar(Char::uppercase)
        val apkName = when { isPreviewApp -> "Hive-preview.apk"; isLiveQaApp -> "Hive-live-qa.apk"; else -> "Hive-v1.0.0-test-${variant.buildType}.apk" }
        val apkOutputs = layout.buildDirectory.dir("outputs/apk/${variant.name}")
        tasks.register<Copy>("exportApk$upperVariant") {
            dependsOn("assemble$upperVariant")
            from(apkOutputs)
            into(projectApkDir)
            include("*.apk")
            rename { _ -> apkName }
        }
        tasks.configureEach {
            if (name == "assemble$upperVariant") {
                finalizedBy("exportApk$upperVariant")
            }
        }
    }
}
