plugins {
    id("com.android.application")
}

android {
    namespace = "com.lynkco.npatch.cred"
    compileSdk = 37

    defaultConfig {
        applicationId = "com.lynkco.npatch.cred"
        minSdk = 28
        targetSdk = 34
        versionCode = 1
        versionName = "1.0.0"
    }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }

    buildTypes {
        release {
            isMinifyEnabled = false
        }
    }
}

dependencies {
    compileOnly(files("libs/xposed-api-stub.jar"))
}
