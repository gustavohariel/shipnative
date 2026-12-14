plugins {
    alias(libs.plugins.kotlin.jvm)
    application
}

kotlin {
    jvmToolchain(17)
}

application {
    applicationName = "InventoryCLI"
    mainClass = "dev.shipnative.inventory.cli.MainKt"
}

dependencies {
    implementation(project(":core"))
}
