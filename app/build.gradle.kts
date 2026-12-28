plugins { id("com.android.application") }
android { namespace = "com.obsidian.omega"; compileSdk = 35
 defaultConfig { applicationId = "com.obsidian.omega"; minSdk = 23; targetSdk = 35; versionCode = 1; versionName = "0.1.0" }
 compileOptions { sourceCompatibility = JavaVersion.VERSION_17; targetCompatibility = JavaVersion.VERSION_17 }
}
dependencies { implementation("com.alphacephei:vosk-android:0.3.75"); implementation("androidx.media3:media3-exoplayer:1.5.1"); implementation("androidx.media3:media3-ui:1.5.1"); implementation("androidx.media3:media3-exoplayer-hls:1.5.1"); implementation("androidx.media3:media3-exoplayer-dash:1.5.1") }
