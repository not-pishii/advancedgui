plugins {
    `java-library`
    `maven-publish`
    alias(libs.plugins.lombok) apply false
}

allprojects {
    apply<JavaLibraryPlugin>()
    apply<io.freefair.gradle.plugins.lombok.LombokPlugin>()

    group = "me.supcheg.advancedgui"
    version = "1.0.1"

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
        withJavadocJar()
    }

    extensions.configure<PublishingExtension> {
        publications {
            create<MavenPublication>("mavenJava") {
                from(components["java"])

                pom {
                    name.set(project.name)
                    description.set("AdvancedGUI: declarative inventory GUIs for Paper plugins")
                    url.set("https://github.com/not-pishii/advancedgui")
                    licenses {
                        license {
                            name.set("MIT License")
                            url.set("https://opensource.org/licenses/MIT")
                        }
                    }
                    scm {
                        connection.set("scm:git:git://github.com/not-pishii/advancedgui.git")
                        developerConnection.set("scm:git:ssh://github.com/not-pishii/advancedgui.git")
                        url.set("https://github.com/not-pishii/advancedgui")
                    }
                }
            }
        }
        repositories {
            maven {
                name = "GitHubPackages"
                url = uri("https://maven.pkg.github.com/not-pishii/advancedgui")
                credentials {
                    username = System.getenv("GITHUB_ACTOR")
                    password = System.getenv("GITHUB_TOKEN")
                }
            }
        }
    }
}