pluginManagement {
    repositories {
        google()
        // Espejo oficial de Maven Central (Google): el central directo a
        // veces responde 429 a las IP compartidas de los runners.
        maven { url = uri("https://maven-central.storage-download.googleapis.com/maven2") }
        mavenCentral()
        gradlePluginPortal()
    }
}
dependencyResolutionManagement {
    repositoriesMode.set(RepositoriesMode.FAIL_ON_PROJECT_REPOS)
    repositories {
        google()
        maven { url = uri("https://maven-central.storage-download.googleapis.com/maven2") }
        mavenCentral()
    }
}
rootProject.name = "SoundDSFireTV"
include(":app")
