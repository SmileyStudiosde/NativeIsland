pluginManagement {
    repositories {
        google()
        mavenCentral()
        gradlePluginPortal()
    }
}
dependencyResolutionManagement {
    repositoriesMode.set(RepositoriesMode.FAIL_ON_PROJECT_REPOS)
    repositories {
        exclusiveContent {
            forRepository {
                maven {
                    name = "XposedApi"
                    url = uri("https://api.xposed.info/")
                    metadataSources { artifact() }
                }
            }
            filter { includeModule("de.robv.android.xposed", "api") }
        }
        google()
        mavenCentral()
    }
}
rootProject.name = "NativeIsland"
include(":app", ":diag")
