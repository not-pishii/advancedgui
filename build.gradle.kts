plugins {
    `java-library`
    `maven-publish`
    alias(libs.plugins.lombok) apply false
}

allprojects {
    apply<JavaLibraryPlugin>()
    apply<io.freefair.gradle.plugins.lombok.LombokPlugin>()

    group = "me.supcheg.advancedgui"
    version = "1.0.0"

    repositories {
        mavenCentral()
        maven("https://repo.papermc.io/repository/maven-public/")
    }

    dependencies {
        api(rootProject.libs.checkerframework.qual)
        api(rootProject.libs.jetbrains.annotations)

        testImplementation(rootProject.libs.junit.jupiter.api)
        testImplementation(rootProject.libs.junit.jupiter.params)
        testImplementation(rootProject.libs.mockito.junit.jupiter)
        testImplementation(rootProject.libs.assertj.core)

        testRuntimeOnly(rootProject.libs.junit.platform.launcher)
        testRuntimeOnly(rootProject.libs.junit.jupiter.engine)
        testRuntimeOnly(rootProject.libs.slf4j.simple)
    }

    tasks {
        test {
            useJUnitPlatform()
        }
    }

    java {
        toolchain {
            languageVersion = JavaLanguageVersion.of(21)
        }
    }
}

configure(listOf(
    project(":advancedgui-api"),
    project(":advancedgui-api-loader"),
    project(":advancedgui-resourcepack"),
    project(":advancedgui-platform-paper")
)) {
    apply(plugin = "maven-publish")

    java {
        withSourcesJar()
    }

    extensions.configure<PublishingExtension> {
        publications {
            create<MavenPublication>("mavenJava") {
                from(components["java"])
            }
        }
        repositories {
            maven {
                name = "GitHubPackages"
                url = uri("https://maven.pkg.github.com/Pupcheg/advancedgui")
                credentials {
                    username = System.getenv("GITHUB_ACTOR")
                    password = System.getenv("GITHUB_TOKEN")
                }
            }
        }
    }
}