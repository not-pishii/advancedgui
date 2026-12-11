dependencies {
    api(project(":advancedgui-api"))
    api(libs.guava)
    api(libs.adventure.api)

    testImplementation("com.google.code.gson:gson:2.11.0")
}
