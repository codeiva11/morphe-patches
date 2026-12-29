import com.android.build.api.dsl.ApplicationExtension

extension {
    name = "extensions/jiohotstar-tv.mpe"
}

configure<ApplicationExtension> {
    namespace = "app.aapam.extension.jiohotstar"
    compileSdk = 37

    defaultConfig {
        minSdk = 21
    }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }
}
