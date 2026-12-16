import org.jetbrains.kotlin.gradle.dsl.JvmTarget

plugins {
    alias(libs.plugins.kotlinMultiplatform)
    alias(libs.plugins.kotlinSerialization)
    alias(libs.plugins.androidMultiplatformLibrary)
    alias(libs.plugins.ksp)
    alias(libs.plugins.room)
    alias(libs.plugins.metro)
}

kotlin {
    iosArm64()
    iosSimulatorArm64()
    jvm()
    wasmJs {
        browser {
            // Tests run in Node.js instead, so they need no browser installed.
            testTask { enabled = false }
        }
        nodejs()
    }
    android {
        namespace = "com.kanake10.dartscore.sharedLogic"
        compileSdk {
            version = release(libs.versions.android.compileSdk.get().toInt()) {
                minorApiLevel = libs.versions.android.compileSdkMinor.get().toInt()
            }
        }
        minSdk = libs.versions.android.minSdk.get().toInt()
        compilerOptions {
            jvmTarget = JvmTarget.JVM_11
        }
        androidResources {
            enable = true
        }
        withHostTest {
            isIncludeAndroidResources = true
        }
    }
    compilerOptions {
        // Room generates the actual for DartDatabaseConstructor on each platform.
        freeCompilerArgs.add("-Xexpect-actual-classes")
    }
    sourceSets {
        commonMain.dependencies {
            api(libs.room.runtime)
            api(libs.kotlinx.coroutines.core)
            // Match state is serializable so an unfinished match survives process death.
            api(libs.kotlinx.serialization.json)
        }
        // The native SQLite build, for every platform but the browser.
        androidMain.dependencies { implementation(libs.sqlite.bundled) }
        iosMain.dependencies { implementation(libs.sqlite.bundled) }
        jvmMain.dependencies { implementation(libs.sqlite.bundled) }
        wasmJsMain.dependencies {
            // In the browser, SQLite runs as WebAssembly in a web worker (web-worker/worker.js)
            // and stores the database in the Origin Private File System.
            implementation(libs.sqlite.web)
            implementation(libs.kotlinx.browser)
            npm("dartscore-sqlite-worker", file("web-worker"))
        }
        commonTest.dependencies {
            implementation(libs.kotlin.test)
        }
    }
}

extensions.configure<androidx.room3.gradle.RoomExtension> {
    schemaDirectory("$projectDir/schemas")
}

dependencies {
    // Room's code generator, for each target.
    listOf("kspAndroid", "kspIosArm64", "kspIosSimulatorArm64", "kspJvm", "kspWasmJs").forEach { add(it, libs.room.compiler) }
}
