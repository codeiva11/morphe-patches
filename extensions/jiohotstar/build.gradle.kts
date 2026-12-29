import com.android.build.api.dsl.ApplicationExtension

extension {
    name = "extensions/jiohotstar.mpe"
}

configure<ApplicationExtension> {
    namespace = "app.brokenn.extension.jiohotstar.settings"
    compileSdk = 37

    defaultConfig {
        minSdk = 21
        buildConfigField("String", "PATCHES_VERSION", "\"${project.version}\"")
    }

    buildFeatures {
        buildConfig = true
    }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }
}
