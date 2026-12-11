import java.io.StringReader
import java.util.Properties

plugins {
    alias(libs.plugins.android.application)
    alias(libs.plugins.kotlin.compose)
    alias(libs.plugins.kotlin.serialization)
}

// ---------------------------------------------------------------------------------------------
// Chave da API do Perenual (SEGREDO: nunca vai para o Git).
// Ordem de busca: variável de ambiente PERENUAL_API_KEY -> arquivo local.properties.
// Sem chave o app compila e abre normalmente; só a busca online mostra um aviso.
// providers.* é compatível com o Configuration Cache (o Gradle rastreia mudanças nesses valores).
// ---------------------------------------------------------------------------------------------
val propriedadesLocais = Properties().apply {
    val conteudo = providers
        .fileContents(rootProject.layout.projectDirectory.file("local.properties"))
        .asText
        .orElse("")
        .get()
    load(StringReader(conteudo))
}

val perenualApiKey: String =
    providers.environmentVariable("PERENUAL_API_KEY")
        .orElse(propriedadesLocais.getProperty("PERENUAL_API_KEY", ""))
        .get()
        .trim()

android {
    namespace = "com.bafigueiredo.greenly"
    compileSdk {
        version = release(37)
    }

    defaultConfig {
        applicationId = "com.bafigueiredo.greenly"
        minSdk = 31
        targetSdk = 37
        versionCode = 2
        versionName = "2.0"

        testInstrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"

        val chaveEscapada = perenualApiKey.replace("\\", "\\\\").replace("\"", "\\\"")
        buildConfigField("String", "PERENUAL_API_KEY", "\"$chaveEscapada\"")
    }

    buildTypes {
        release {
            optimization {
                enable = false
            }
        }
    }
    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_11
        targetCompatibility = JavaVersion.VERSION_11
    }
    buildFeatures {
        compose = true
        buildConfig = true
    }
}

dependencies {
    // Compose
    implementation(platform(libs.androidx.compose.bom))
    implementation(libs.androidx.activity.compose)
    implementation(libs.androidx.core.ktx)
    implementation(libs.androidx.compose.ui)
    implementation(libs.androidx.compose.ui.graphics)
    implementation(libs.androidx.compose.ui.tooling.preview)
    implementation(libs.androidx.compose.material3)

    // Ciclo de vida, ViewModel e Navigation 3
    implementation(libs.androidx.lifecycle.runtime.compose)
    implementation(libs.androidx.lifecycle.viewmodel.compose)
    implementation(libs.androidx.lifecycle.viewmodel.navigation3)
    implementation(libs.androidx.navigation3.runtime)
    implementation(libs.androidx.navigation3.ui)

    // Persistência local, coroutines e JSON
    implementation(libs.androidx.datastore.preferences)
    implementation(libs.kotlinx.coroutines.android)
    implementation(libs.kotlinx.serialization.json)

    // API remota e imagens
    implementation(libs.retrofit)
    implementation(libs.retrofit.kotlinx.serialization)
    implementation(libs.okhttp)
    implementation(libs.coil.compose)
    implementation(libs.coil.network.okhttp)

    // Testes unitários (JVM)
    testImplementation(libs.junit)
    testImplementation(libs.kotlinx.coroutines.test)

    // Testes de interface (instrumentados)
    androidTestImplementation(platform(libs.androidx.compose.bom))
    androidTestImplementation(libs.androidx.compose.ui.test.junit4)
    androidTestImplementation(libs.androidx.junit)
    debugImplementation(libs.androidx.compose.ui.tooling)
    debugImplementation(libs.androidx.compose.ui.test.manifest)
}
