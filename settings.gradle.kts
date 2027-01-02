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
        // SignalKit SDK 는 Maven Central 의 공개 배포본(io.github.codebywoochan:signalkit)을 쓴다
        google()
        mavenCentral()
    }
}
rootProject.name = "SignalKit"
// SDK 모듈(core·rules·collector·storage·signalkit·testing)은 signalkit-sdk 저장소에 있다. 이 저장소는 앱만 포함한다
include(":app")
