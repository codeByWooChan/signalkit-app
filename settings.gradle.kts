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
        // SignalKit SDK(github.com/codeByWooChan/signalkit-sdk)는 Maven Central 배포 전이라 Maven Local 에서만 받는다(이 그룹만)
        exclusiveContent {
            forRepository { mavenLocal() }
            filter { includeGroup("io.github.codebywoochan") }
        }
        google()
        mavenCentral()
    }
}
rootProject.name = "SignalKit"
// SDK 모듈(core·rules·collector·storage·signalkit·testing)은 signalkit-sdk 저장소에 있다. 이 저장소는 앱만 포함한다
include(":app")
