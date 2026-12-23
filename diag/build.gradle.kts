import java.security.MessageDigest
plugins {
    id("com.android.application")
    id("org.jetbrains.kotlin.android")
    id("org.jetbrains.kotlin.plugin.compose")
}


android {
    namespace = "de.nativeisland.diag"
    compileSdk = 36
    defaultConfig {
        applicationId = "de.nativeisland.diag"
        minSdk = 34
        targetSdk = 36
        versionCode = 16
        versionName = "0.9.1-beta"
    }
    buildTypes {
        create("beta") {
            initWith(getByName("release"))
            // Local upgrade test only. Keep the public release signing configuration separate.
            signingConfig = signingConfigs.getByName("debug")
            isDebuggable = false
            matchingFallbacks += "release"
        }
    }
    bundle { language { enableSplit = false } }
    buildFeatures { compose = true }
    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }
    testOptions.unitTests.isIncludeAndroidResources = true
}

kotlin { compilerOptions { jvmTarget.set(org.jetbrains.kotlin.gradle.dsl.JvmTarget.JVM_17) } }

dependencies {
    implementation(platform("androidx.compose:compose-bom:2025.10.01"))
    implementation("androidx.activity:activity-compose:1.11.0")
    implementation("androidx.profileinstaller:profileinstaller:1.4.1")
    implementation("androidx.compose.material3:material3")
    implementation("androidx.compose.ui:ui")
    implementation("androidx.compose.foundation:foundation")

    compileOnly("de.robv.android.xposed:api:82")
    testImplementation("junit:junit:4.13.2")
    testImplementation("org.robolectric:robolectric:4.18.1")
}
tasks.withType<Test>().configureEach {
    // Robolectric 4.18 uses SharedSecrets to close SharedMemory descriptors on JDK 21.
    jvmArgs("--add-exports=java.base/jdk.internal.access=ALL-UNNAMED")
    systemProperty("user.home", gradle.gradleUserHomeDir.resolve("robolectric").absolutePath)
    systemProperty("robolectric.dependency.repo.url", "https://repo.maven.apache.org/maven2")
    systemProperty("nativeisland.previewDir", layout.buildDirectory.dir("previews").get().asFile)
}

val verifyApi by tasks.registering {
    val cp = configurations.named("debugCompileClasspath")
    doLast {
        val api = cp.get().files.single { it.name == "api-82.jar" }
        val sum = MessageDigest.getInstance("SHA-256").digest(api.readBytes())
        check(sum.joinToString("") { "%02x".format(it) } ==
            "f48c635f1c7469fdec0e00ad2ea0b7a6b2f5b55065784a35b7ca3a84615e8e25")
    }
}
tasks.withType<JavaCompile>().configureEach { dependsOn(verifyApi) }
