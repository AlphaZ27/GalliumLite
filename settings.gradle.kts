pluginManagement {
    repositories {
        google {
            content {
                includeGroupByRegex("com\\.android.*")
                includeGroupByRegex("com\\.google.*")
                includeGroupByRegex("androidx.*")
            }
        }
        mavenCentral()
        gradlePluginPortal()
    }
}
dependencyResolutionManagement {
    repositoriesMode.set(RepositoriesMode.FAIL_ON_PROJECT_REPOS)
    repositories {
        google()
        mavenCentral()
        maven { url = uri("https://raw.githubusercontent.com/psiegman/mvn-repo/master/releases") }
        maven { url = uri("https://jitpack.io") }
        maven { url = uri("https://repository.liferay.com/nexus/content/repositories/public")  }
        //maven { url = uri("http://jcenter.bintray.com") }
    }
}

rootProject.name = "GalliumLite"
include(":app")
 