plugins {
    id("com.android.application")
    id("org.jetbrains.kotlin.android")
    id("org.jetbrains.kotlin.plugin.compose")
}

val freeflixSupabaseUrl = providers.gradleProperty("FREEFLIX_SUPABASE_URL")
    .orElse(providers.environmentVariable("FREEFLIX_SUPABASE_URL"))
    .orElse("https://khgexshjnuwegpwfutvs.supabase.co").get()
val freeflixSupabaseKey = providers.gradleProperty("FREEFLIX_SUPABASE_PUBLISHABLE_KEY")
    .orElse(providers.environmentVariable("FREEFLIX_SUPABASE_PUBLISHABLE_KEY"))
    .orElse("sb_publishable_7NzL_3X9gPy2tt5v_5BNzw_8JkFHOR7").get()

android {
    namespace = "com.studio23webdezign.freeflix"
    compileSdk = 35
    defaultConfig {
        applicationId = "com.studio23webdezign.freeflix"
        minSdk = 26
        targetSdk = 35
        versionCode = 1
        versionName = "0.2.0"
        buildConfigField("String", "SUPABASE_URL", "${JSON.stringify(freeflixSupabaseUrl)}")
        buildConfigField("String", "SUPABASE_PUBLISHABLE_KEY", "${JSON.stringify(freeflixSupabaseKey)}")
    }
    buildFeatures {
        compose = true
        buildConfig = true
    }
    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }
    kotlinOptions { jvmTarget = "17" }
}
dependencies {
    implementation(platform("androidx.compose:compose-bom:2025.02.00"))
    implementation("androidx.activity:activity-compose:1.10.1")
    implementation("androidx.compose.ui:ui")
    implementation("androidx.compose.ui:ui-tooling-preview")
    implementation("androidx.compose.material3:material3")
    implementation("androidx.compose.material:material-icons-extended")
    implementation("androidx.lifecycle:lifecycle-runtime-ktx:2.8.7")
    implementation("androidx.media3:media3-exoplayer:1.5.1")
    implementation("androidx.media3:media3-ui:1.5.1")
    implementation("com.squareup.okhttp3:okhttp:4.12.0")
    testImplementation("junit:junit:4.13.2")
    debugImplementation("androidx.compose.ui:ui-tooling")
}
