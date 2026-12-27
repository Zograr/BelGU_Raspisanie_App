plugins {
    id("com.android.application")
}

android {
    namespace = "ru.zograr.belguschedule"
    compileSdk = 35

    defaultConfig {
        applicationId = "ru.zograr.belguschedule"
        minSdk = 23
        targetSdk = 35
        versionCode = 123
        versionName = "1.22.1"
        testInstrumentationRunner = "ru.zograr.belguschedule.StudyProbe"
    }
}

dependencies {
    testImplementation("junit:junit:4.13.2")
}
