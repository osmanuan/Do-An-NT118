plugins {
    alias(libs.plugins.android.application)

    //add the google services gradle plugin
    id("com.google.gms.google-services")
}

// Backend base URL. Override at build time with:
//   -PstudyyApiBaseUrl=http://10.0.2.2:8081/api/v1/
val studyyApiBaseUrl: String = (providers.gradleProperty("studyyApiBaseUrl").orNull
        ?: "https://studxy-api.finnvnoi.top/api/v1/")
    .let { if (it.endsWith("/")) it else "$it/" }

// Google Web Client ID. Override at build time with:
//   -PstudyyGoogleClientId=xxxx.apps.googleusercontent.com
//
// Day la Client ID dang "Web application" (khong phai Android client). Server
// dung chinh gia tri nay lam audience khi kiem tra ID token, va Credential
// Manager dung no lam serverClientId de xin ID token co audience dung.
//
// Khong phai secret: no nam trong APK va duoc gui kem moi request dang nhap
// Google duoi dang audience cua JWT.
//
// Mac dinh la Client ID dang "Web application" cua du an StudyY — cung gia tri
// backend VPS dung lam audience, nen build khong kem co gi van dang nhap Google
// duoc. Truyen -PstudyyGoogleClientId=... de doi khi can.
val studyyGoogleClientId: String =
    providers.gradleProperty("studyyGoogleClientId").orNull
        ?: "130966022738-n4g0crjj8fpv6q45ul6fflk97up9po5o.apps.googleusercontent.com"

val versionCodeOverride: Int? = providers.gradleProperty("versionCode").orNull?.toIntOrNull()
val versionNameOverride: String? = providers.gradleProperty("versionName").orNull
val studyyCompileSdk: Int = providers.gradleProperty("studyyCompileSdk").orNull?.toIntOrNull() ?: 37
val studyyTargetSdk: Int = providers.gradleProperty("studyyTargetSdk").orNull?.toIntOrNull() ?: studyyCompileSdk

val releaseKeystorePath = providers.environmentVariable("ANDROID_KEYSTORE_PATH").orNull
val releaseKeystorePassword = providers.environmentVariable("ANDROID_KEYSTORE_PASSWORD").orNull
val releaseKeyAlias = providers.environmentVariable("ANDROID_KEY_ALIAS").orNull
val releaseKeyPassword = providers.environmentVariable("ANDROID_KEY_PASSWORD").orNull
val releaseSigningConfigured = listOf(
    releaseKeystorePath,
    releaseKeystorePassword,
    releaseKeyAlias,
    releaseKeyPassword,
).all { !it.isNullOrBlank() }

android {
    namespace = "com.doan.studyy"
    compileSdk {
        version = release(studyyCompileSdk)
    }

    defaultConfig {
        applicationId = "com.doan.studyy"
        minSdk = 26
        targetSdk = studyyTargetSdk
        versionCode = versionCodeOverride ?: 1
        versionName = versionNameOverride ?: "1.0"

        testInstrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"

        buildConfigField("String", "API_BASE_URL", "\"$studyyApiBaseUrl\"")
        buildConfigField("String", "GOOGLE_WEB_CLIENT_ID", "\"$studyyGoogleClientId\"")
    }

    packaging {
        resources {
            excludes += setOf(
                "META-INF/DEPENDENCIES",
                "META-INF/LICENSE",
                "META-INF/LICENSE.txt",
                "META-INF/NOTICE",
                "META-INF/NOTICE.txt",
                "META-INF/*.kotlin_module"
            )
        }
    }

    buildFeatures {
        viewBinding = true
        buildConfig = true
    }

    buildTypes {
        release {
            if (releaseSigningConfigured) {
                signingConfig = signingConfigs.create("release") {
                    storeFile = rootProject.file(releaseKeystorePath!!)
                    storePassword = releaseKeystorePassword
                    keyAlias = releaseKeyAlias
                    keyPassword = releaseKeyPassword
                }
            }
            optimization {
                enable = false
            }
        }
    }
    compileOptions {
        isCoreLibraryDesugaringEnabled = true
        sourceCompatibility = JavaVersion.VERSION_11
        targetCompatibility = JavaVersion.VERSION_11
    }

    // MeetingClient.kt dung Kotlin 2.2 cua AGP, con thu vien Firebase (BoM 35) bien dich bang Kotlin 2.4:
    // bo kiem tra phien ban metadata de doc duoc ma van bien dich dung.
    tasks.withType<org.jetbrains.kotlin.gradle.tasks.KotlinCompile>().configureEach {
        compilerOptions.freeCompilerArgs.add("-Xskip-metadata-version-check")
    }

    testOptions {
        unitTests {
            // org.json comes from the JVM artifact on the unit test classpath;
            // everything else that is not stubbed out returns a default value
            // instead of throwing "not mocked".
            isReturnDefaultValues = true
        }
    }
    sourceSets {
        getByName("main") {
            java {
                srcDirs(
                    "src\\main\\java",
                    "src\\main\\java\\com\\doan\\studyy\\core\\network\\body\\test"
                )
            }
        }
    }

}

dependencies {
    implementation(libs.activity.ktx)
    implementation(libs.appcompat)
    implementation(libs.constraintlayout)
    implementation(libs.firebase.messaging)
    implementation(libs.material)
    implementation(libs.navigation.fragment)
    implementation(libs.navigation.ui)
    implementation(libs.recyclerview)
    implementation(libs.sdp)
    implementation(libs.ssp)
    implementation(libs.annotation)
    implementation(libs.lifecycle.livedata)
    implementation(libs.okhttp)
    implementation(libs.retrofit)
    implementation(libs.retrofit.gson)
    implementation(libs.gson)
    implementation(libs.credentials)
    implementation(libs.credentials.play.services.auth)
    implementation(libs.googleid)
    // Google Sign-In SDK cu: duong du phong khi provider Credential Manager
    // cua he dieu hanh bi kill (may vivo). Di thang qua GMS, khong qua OEM.
    implementation(libs.play.services.auth)
    implementation(libs.zxing)
    // Phong goi: WebRTC qua LiveKit (server tu host o lk.finnvnoi.top).
    implementation(libs.livekit)
    coreLibraryDesugaring(libs.desugar.jdk.libs)
    implementation("io.github.chaosleung:pinview:1.4.4")
    implementation("com.github.Philjay:MPAndroidChart:v3.1.0")
    implementation(libs.fragment)
    implementation("org.apache.poi:poi:4.0.1")
    implementation("org.apache.poi:poi-ooxml:6.0.0")
    implementation("javax.xml.stream:stax-api:1.0-2")
    implementation("com.fasterxml:aalto-xml:1.3.2")
    implementation("com.tom-roush:pdfbox-android:2.0.27.0")
    implementation(libs.room.runtime)
    annotationProcessor(libs.room.compiler)

    //import the firebase BoM
    implementation(platform("com.google.firebase:firebase-bom:35.2.0"))
    implementation("com.google.firebase:firebase-analytics")
    testImplementation(libs.junit)
    testImplementation(libs.json)
    testImplementation(libs.mockwebserver)
    androidTestImplementation(libs.espresso.core)
    androidTestImplementation(libs.ext.junit)
}
