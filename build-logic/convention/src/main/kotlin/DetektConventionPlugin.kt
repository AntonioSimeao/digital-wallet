import dev.detekt.gradle.Detekt
import dev.detekt.gradle.extensions.DetektExtension
import org.gradle.api.Plugin
import org.gradle.api.Project
import org.gradle.kotlin.dsl.configure
import org.gradle.kotlin.dsl.dependencies
import org.gradle.kotlin.dsl.withType

class DetektConventionPlugin : Plugin<Project> {
    override fun apply(target: Project) = with(target) {
        pluginManager.apply("dev.detekt")

        extensions.configure<DetektExtension> {
            buildUponDefaultConfig.set(true)
            parallel.set(true)
            config.setFrom(rootProject.file("config/detekt/detekt.yml"))
            source.setFrom(rootProject.projectDir)
        }

        tasks.withType<Detekt>().configureEach {
            include("**/*.kt", "**/*.kts")
            exclude("**/build/**")
        }

        val libs = versionCatalog()

        dependencies {
            add("detektPlugins", libs.findLibrary("detekt-ktlint").get())
        }
    }
}
