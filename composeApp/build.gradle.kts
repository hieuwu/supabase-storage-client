import com.codingfeline.buildkonfig.compiler.FieldSpec
import io.github.frankois944.spmForKmp.swiftPackageConfig
import java.util.Properties
import org.jetbrains.compose.desktop.application.dsl.TargetFormat
import org.jetbrains.kotlin.gradle.ExperimentalWasmDsl
import org.jetbrains.kotlin.gradle.dsl.JvmTarget

plugins {
    alias(libs.plugins.kotlinMultiplatform)
    alias(libs.plugins.androidApplication)
    alias(libs.plugins.composeMultiplatform)
    alias(libs.plugins.composeCompiler)
    alias(libs.plugins.composeHotReload)
    alias(libs.plugins.kotlinxSerialization)
    alias(libs.plugins.sqldelight)
    alias(libs.plugins.buildkonfig)
    alias(libs.plugins.googleServices)
    alias(libs.plugins.crashlytics)
    alias(libs.plugins.spmForKmp)
}

// Shared source folder for the integration tests - see `composeApp/src/integrationTest`.
val integrationTestSourceDir = "src/integrationTest/kotlin"


kotlin {
    androidTarget {
        compilerOptions {
            jvmTarget.set(JvmTarget.JVM_21)
        }
    }

    listOf(
        iosArm64(),
        iosSimulatorArm64()
    ).forEach { iosTarget ->
        iosTarget.binaries.framework {
            baseName = "ComposeApp"
            isStatic = true
            linkerOpts("-lsqlite3")
        }

        // Firebase for iOS via Swift Package Manager (spmForKmp).
        // Produces a cinterop named `firebaseKmp` -> `import firebaseKmp.FIRCrashlytics` in iosMain.
        iosTarget.swiftPackageConfig("firebaseKmp") {
            minIos = "15.0"
            // The KMP framework is static, so the Xcode app target has to link Firebase itself.
            // This emits composeApp/exportedFirebaseKmp, a local Swift package added to iosApp.xcodeproj.
            exportedPackageSettings {
                isStatic = true
                includeProduct = listOf("FirebaseCore", "FirebaseCrashlytics", "FirebaseAnalytics")
            }
            dependency {
                remotePackageVersion(
                    url = uri("https://github.com/firebase/firebase-ios-sdk.git"),
                    packageName = "firebase-ios-sdk",
                    version = libs.versions.firebaseIosSdk.get(),
                    products = {
                        add(
                            "FirebaseCore",
                            "FirebaseCrashlytics",
                            "FirebaseAnalytics",
                            exportToKotlin = true,
                        )
                    },
                )
            }
        }

        // The app's own framework is static and leaves Firebase to be linked by the Xcode app
        // target (see `exportedPackageSettings` above). A test binary has no Xcode target to do
        // that for it, so without this the iOS test link fails on the `APM*` symbols that
        // FirebaseAnalytics references but does not itself contain - they live in the
        // GoogleAppMeasurement binary framework that SPM resolved alongside it.
        val spmTriple = if (iosTarget.name == "iosSimulatorArm64") {
            "arm64-apple-ios-simulator"
        } else {
            "arm64-apple-ios"
        }
        val spmProducts = layout.buildDirectory
            .dir("spmKmpPlugin/firebaseKmp/scratch/$spmTriple/release")
            .get().asFile
        iosTarget.binaries.configureEach {
            if (this !is org.jetbrains.kotlin.gradle.plugin.mpp.TestExecutable) return@configureEach
            linkerOpts(
                "-F", spmProducts.absolutePath,
                "-framework", "GoogleAppMeasurement",
                "-framework", "GoogleAppMeasurementIdentitySupport",
                // GoogleAppMeasurement's own transitive system dependencies.
                "-lsqlite3",
                "-lz",
                "-lc++",
                "-framework", "StoreKit",
                "-framework", "SystemConfiguration",
            )
        }
    }


    jvm()

    js {
        browser()
        binaries.executable()
    }

    @OptIn(ExperimentalWasmDsl::class)
    wasmJs {
        browser()
        binaries.executable()
    }

    sourceSets {
        androidMain.dependencies {
            implementation(libs.compose.uiToolingPreview)
            implementation(libs.androidx.activity.compose)
            implementation(libs.koin.android)
            implementation(libs.androidx.security.crypto)
            implementation(libs.ktor.client.android)   // or latest stable 3.x version
            implementation(libs.sqldelight.android)
            implementation(libs.androidx.core.splashscreen)
            implementation(libs.coil.gif)

            // Firebase Crashlytics + Analytics
            implementation(project.dependencies.platform(libs.firebase.bom))
            implementation(libs.firebase.crashlytics)
            implementation(libs.firebase.analytics)
        }
        commonMain.dependencies {
            implementation(libs.kotlinx.datetime) // or latest version
            implementation(libs.compose.runtime)
            implementation(libs.compose.foundation)
            implementation(libs.compose.material3)
            implementation(libs.compose.material.icons.extended)
            implementation(libs.compose.ui)
            implementation(libs.compose.components.resources)
            implementation(libs.compose.uiToolingPreview)
            implementation(libs.androidx.lifecycle.viewmodelCompose)
            implementation(libs.androidx.lifecycle.runtimeCompose)
            implementation(libs.koin.core)
            implementation(libs.koin.compose)
            implementation(libs.koin.compose.viewmodel)

            // Supabase
            implementation(project.dependencies.platform(libs.supabase.bom))
            implementation(libs.supabase.postgrest)
            implementation(libs.supabase.storage)
            implementation(libs.supabase.auth)
            implementation(libs.ktor.client.core)

            // Multiplatform Settings
            implementation(libs.multiplatform.settings)

            // Kotlinx
            implementation(libs.kotlinx.serialization.json)
            implementation(libs.kotlinx.datetime)
            implementation(libs.androidx.navigation.compose)
            implementation(libs.coil.compose)
            implementation(libs.coil.network.ktor)
            implementation(libs.kermit)
            implementation(libs.sqldelight.coroutines)


            implementation(libs.revenuecat.purchases)
            implementation(libs.revenuecat.purchases.ui)


            // FileKit
            implementation(libs.filekit.core)
            implementation(libs.filekit.dialogs.compose)
        }
        commonTest.dependencies {
            implementation(libs.kotlin.test)
            implementation(libs.kotlinx.coroutines.test) // Use the latest version
        }
        // The integration tests live in one shared folder compiled into the Android and iOS test
        // targets. The web and desktop targets are left out: they have no HTTP engine or SQLDelight
        // driver wired up, so the same tests could not run there.
        //
        // On Android both suites are instrumented. The integration tests need a real android
        // Context, which the Supabase Auth plugin uses to build its session store, and the UI
        // end-to-end flows need a real activity to host the app's Compose UI.
        androidInstrumentedTest {
            kotlin.srcDir(integrationTestSourceDir)
            dependencies {
                implementation(libs.kotlin.testJunit)
                implementation(libs.kotlinx.coroutines.test)
                implementation(libs.androidx.testExt.junit)
                implementation(libs.androidx.test.runner)
                // Drives the app's real Compose UI in the end-to-end flows.
                implementation(libs.androidx.compose.ui.test.junit4)
            }
        }
        iosTest {
            // Only the shared integration suite runs here. The iOS UI flows are XCUITest, driving
            // the real app bundle from iosApp/iosAppUITests - see scripts/run-ios-ui-tests.sh.
            kotlin.srcDir(integrationTestSourceDir)
        }
        jvmMain.dependencies {
            implementation(compose.desktop.currentOs)
            implementation(libs.kotlinx.coroutinesSwing)
            implementation(libs.sqldelight.sqlite)
        }
        iosMain.dependencies {
            implementation(libs.ktor.client.darwin)
            implementation(libs.sqldelight.native)
        }
    }
}

android {
    namespace = "com.hieuwu.supabasestorageclient"
    compileSdk = libs.versions.android.compileSdk.get().toInt()

    signingConfigs {
        create("release") {
            storeFile = System.getenv("ANDROID_KEYSTORE_FILE")?.let { file(it) }
            storePassword = System.getenv("ANDROID_KEYSTORE_PASSWORD")
            keyAlias = System.getenv("ANDROID_KEY_ALIAS")
            keyPassword = System.getenv("ANDROID_KEY_PASSWORD")
        }
    }

    defaultConfig {
        applicationId = "com.hieuwu.supabasestorageclient"
        minSdk = libs.versions.android.minSdk.get().toInt()
        targetSdk = libs.versions.android.targetSdk.get().toInt()
        testInstrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"
        versionCode = 13
        versionName = "1.2.2"
    }
    packaging {
        resources {
            excludes += "/META-INF/{AL2.0,LGPL2.1}"
        }
    }
    buildTypes {
        getByName("release") {
            isMinifyEnabled = true
            isShrinkResources = true
            signingConfig = signingConfigs.getByName("release")
            proguardFiles(
                getDefaultProguardFile("proguard-android-optimize.txt"),
                "proguard-rules.pro"
            )
        }
    }
    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_21
        targetCompatibility = JavaVersion.VERSION_21
    }
}

dependencies {
    debugImplementation(libs.compose.uiTooling)
}

// Main code is compiled for Java 21, so the unit tests need a Java 21 runtime even when Gradle
// itself is started on an older JDK.
val testJavaLauncher = extensions.getByType<JavaToolchainService>().launcherFor {
    languageVersion.set(JavaLanguageVersion.of(21))
}
tasks.withType<Test>().configureEach {
    javaLauncher.set(testJavaLauncher)
}

compose.desktop {
    application {
        mainClass = "com.hieuwu.supabasestorageclient.MainKt"

        nativeDistributions {
            targetFormats(TargetFormat.Dmg, TargetFormat.Msi, TargetFormat.Deb)
            packageName = "com.hieuwu.supabasestorageclient"
            packageVersion = "1.0.0"
        }
    }
}

sqldelight {
    databases {
        create("AppDatabase") {
            packageName.set("com.hieuwu.supabasestorageclient.database")
        }
    }
}

val localProperties = Properties()
val localPropertiesFile = rootProject.file("local.properties")
if (localPropertiesFile.exists()) {
    localProperties.load(localPropertiesFile.inputStream())
}

val revenueCatApiKeyAndroid: String = localProperties.getProperty("revenuecat.api.key.android") ?: ""
val revenueCatApiKeyIos: String = localProperties.getProperty("revenuecat.api.key.ios") ?: ""

/**
 * Supabase project the tests run against. Read from `local.properties` first so a developer can
 * point the tests at their own project, then from the environment so the test scripts and CI can
 * inject the local stack's values. When these are blank every test that needs a project skips
 * itself instead of failing - see
 * `composeApp/src/integrationTest/.../SupabaseTestProject.kt`.
 *
 * Kotlin/Native cannot read `local.properties` or the process environment at test time, so the
 * values have to be baked in at build time to let the same tests run on iOS.
 */
fun supabaseTestProperty(propertyKey: String, envKey: String): String =
    (localProperties.getProperty(propertyKey) ?: System.getenv(envKey) ?: "").trim()

val supabaseTestUrl: String = supabaseTestProperty("supabase.test.url", "SUPABASE_TEST_URL")
val supabaseTestKey: String = supabaseTestProperty("supabase.test.key", "SUPABASE_TEST_KEY")

buildkonfig {
    packageName = "com.hieuwu.supabasestorageclient"
    objectName = "BuildKonfig"

    defaultConfigs {
        buildConfigField(FieldSpec.Type.STRING, "REVENUECAT_API_KEY", "")
        buildConfigField(FieldSpec.Type.STRING, "SUPABASE_TEST_URL", supabaseTestUrl)
        buildConfigField(FieldSpec.Type.STRING, "SUPABASE_TEST_KEY", supabaseTestKey)
    }

    targetConfigs {
        create("android") {
            buildConfigField(FieldSpec.Type.STRING, "REVENUECAT_API_KEY", revenueCatApiKeyAndroid)
        }
        create("iosArm64") {
            buildConfigField(FieldSpec.Type.STRING, "REVENUECAT_API_KEY", revenueCatApiKeyIos)
        }
        create("iosSimulatorArm64") {
            buildConfigField(FieldSpec.Type.STRING, "REVENUECAT_API_KEY", revenueCatApiKeyIos)
        }
    }
}
afterEvaluate {
    configurations.matching {
        it.name.contains("jvm", ignoreCase = true) ||
                it.name.contains("macos", ignoreCase = true) ||
                it.name.contains("tvos", ignoreCase = true) ||
                it.name.contains("watchos", ignoreCase = true) ||
                it.name.contains("js", ignoreCase = true)
    }.configureEach {
        exclude(group = "com.revenuecat.purchases", module = "purchases-kmp-core")
        exclude(group = "com.revenuecat.purchases", module = "purchases-kmp-either")
        exclude(group = "com.revenuecat.purchases", module = "purchases-kmp-result")
        exclude(group = "com.revenuecat.purchases", module = "purchases-kmp-ui")
    }

    configurations.matching {
        it.name.contains("tvos", ignoreCase = true) ||
                it.name.contains("watchos", ignoreCase = true)
    }.configureEach {
        exclude(group = "org.jetbrains.compose.ui", module = "ui")
    }

    // Exclude Amazon Appstore SDK globally - we only use Google Play
    configurations.configureEach {
        exclude(group = "com.revenuecat.purchases", module = "purchases-store-amazon")
        exclude(group = "com.amazon.device", module = "amazon-appstore-sdk")
    }
}