apply(plugin = "com.android.application")

configure<com.android.build.api.dsl.ApplicationExtension> {
    namespace = "com.anasxon.win11launcher"
    compileSdk = 35

    defaultConfig {
        applicationId = "com.anasxon.win11launcher"
        minSdk = 29
        targetSdk = 35
        versionCode = 1
        versionName = "1.0.0"
    }

    buildTypes {
        release {
            isMinifyEnabled = true
            isShrinkResources = true
            proguardFiles(
                getDefaultProguardFile("proguard-android-optimize.txt"),
                "proguard-rules.pro"
            )
        }
        debug {
            isMinifyEnabled = false
        }
    }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }

    buildFeatures {
        viewBinding = true
    }
}

dependencies {
    add("implementation", "androidx.core:core-ktx:1.15.0")
    add("implementation", "androidx.appcompat:appcompat:1.7.0")
    add("implementation", "com.google.android.material:material:1.12.0")
    add("implementation", "androidx.constraintlayout:constraintlayout:2.1.4")
    add("implementation", "androidx.recyclerview:recyclerview:1.1.0")
    add("implementation", "androidx.cardview:cardview:1.0.0")
    add("implementation", "androidx.lifecycle:lifecycle-runtime-ktx:2.6.2")
    add("implementation", "org.jetbrains.kotlinx:kotlinx-coroutines-android:1.6.4")
}
