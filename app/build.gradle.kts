import org.jetbrains.kotlin.gradle.dsl.JvmTarget
import org.w3c.dom.Element
import javax.xml.parsers.DocumentBuilderFactory

plugins {
    alias(libs.plugins.android.application)
    alias(libs.plugins.kotlin.android)
    alias(libs.plugins.kotlin.compose)
    alias(libs.plugins.aboutLibraries)
}

android {
    namespace = "com.nihelametra.cursorchik"
    compileSdk = 37

    defaultConfig {
        applicationId = "com.nihelametra.cursorchik"
        minSdk = 30
        targetSdk = 37
        versionCode = 46
        versionName = "1.13.0"
        setProperty("archivesBaseName", applicationId + "_v" + versionName)
    }

    buildTypes {
        release {
            isDebuggable = false
            isMinifyEnabled = true
            isShrinkResources = true
            proguardFiles(getDefaultProguardFile("proguard-android-optimize.txt"), "proguard-rules.pro")
        }
        debug {
            applicationIdSuffix = ".debug"
        }

    }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_11
        targetCompatibility = JavaVersion.VERSION_11
    }
    buildFeatures {
        buildConfig = true
        compose = true
    }

}

kotlin {
    compilerOptions {
        jvmTarget.set(JvmTarget.JVM_11)
    }
}

@CacheableTask
abstract class GenerateTranslationCatalog : DefaultTask() {
    @get:InputFiles
    @get:PathSensitive(PathSensitivity.RELATIVE)
    abstract val resourceFiles: ConfigurableFileCollection

    @get:OutputDirectory
    abstract val outputDirectory: DirectoryProperty

    @TaskAction
    fun generate() {
        val factory = DocumentBuilderFactory.newInstance()
        factory.setFeature("http://apache.org/xml/features/disallow-doctype-decl", true)
        val parser = factory.newDocumentBuilder()
        val names = resourceFiles.files.flatMap { file ->
            val resources = parser.parse(file).documentElement.childNodes
            (0 until resources.length)
                .mapNotNull { resources.item(it) as? Element }
                .filter {
                    it.tagName == "string" || (it.tagName == "item" && it.getAttribute("type") == "string")
                }
                .filterNot { it.getAttribute("translatable") == "false" }
                .map { it.getAttribute("name") }
        }.sorted()

        val output = outputDirectory.file("values/translation_catalog.xml").get().asFile
        output.parentFile.mkdirs()
        output.writeText(buildString {
            appendLine("<resources>")
            appendLine("""    <array name="translation_catalog" translatable="false">""")
            names.forEach { appendLine("        <item>@string/$it</item>") }
            appendLine("    </array>")
            appendLine("</resources>")
        })
    }
}

androidComponents.onVariants { variant ->
    val variantName = variant.name.replaceFirstChar(Char::uppercaseChar)
    val catalog = tasks.register<GenerateTranslationCatalog>("generate${variantName}TranslationCatalog") {
        description = "Generates the translation catalog for the ${variant.name} variant."
        resourceFiles.from(fileTree("src/main/res/values") { include("*.xml") })
    }
    variant.sources.res?.addGeneratedSourceDirectory(catalog, GenerateTranslationCatalog::outputDirectory)
}

dependencies {

    implementation(libs.androidx.compose.material.icons.extended)
    implementation(libs.androidx.compose.ui.geometry)
    implementation(libs.androidx.core.ktx)
    implementation(libs.androidx.lifecycle.runtime.ktx)
    implementation(libs.androidx.activity.compose)
    implementation(platform(libs.androidx.compose.bom))
    implementation(libs.androidx.ui)
    implementation(libs.androidx.ui.graphics)
    implementation(libs.androidx.ui.tooling.preview)
    implementation(libs.androidx.datastore.preferences)
    implementation(libs.aboutlibraries.core)
    implementation(libs.aboutlibraries.compose.m3)
    implementation(libs.androidx.animation)
    implementation(libs.material)
    implementation(libs.androidx.core.animation)
    implementation(libs.androidx.core.splashscreen)
    implementation(libs.androidx.compose.material3)
    implementation(libs.androidx.compose.material3.window.size.class1)
    implementation(libs.androidx.compose.ui.graphics)
    implementation(libs.androidx.datastore.preferences.core)
    implementation(libs.material3)
    implementation(libs.androidx.compose.foundation.layout)

    testImplementation(libs.junit)
    debugImplementation(libs.androidx.ui.tooling)
}
