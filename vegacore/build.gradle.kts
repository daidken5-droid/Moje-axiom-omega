import org.jetbrains.kotlin.gradle.dsl.JvmTarget

// VEGA – čisté jádro (bez Androidu): síť, modely, web, výpočty, dokumenty, nástroje, postupy, paměť, router, pracovní prostor. Samostatné, bez AVIORu.
plugins {
    id("org.jetbrains.kotlin.jvm")
    id("org.jetbrains.kotlin.plugin.serialization")
}

java {
    sourceCompatibility = JavaVersion.VERSION_17
    targetCompatibility = JavaVersion.VERSION_17
}

kotlin {
    compilerOptions { jvmTarget.set(JvmTarget.JVM_17) }
}

dependencies {
    // VEGA má vlastní jádro (síť, modely, web, výpočty, dokumenty) – žádná závislost na jádru AVIORu
    api("org.jetbrains.kotlinx:kotlinx-serialization-json:1.7.3")
    // ověřovač opory ve zdroji: stejné Java API ai.onnxruntime – na Androidu dodá onnxruntime-android (aplikace), v testech JVM verze
    compileOnly("com.microsoft.onnxruntime:onnxruntime:1.20.0")
    testImplementation("com.microsoft.onnxruntime:onnxruntime:1.20.0")
    testImplementation(kotlin("test"))
    testImplementation("junit:junit:4.13.2")
}

tasks.test {
    useJUnit()
    testLogging { events("failed"); exceptionFormat = org.gradle.api.tasks.testing.logging.TestExceptionFormat.FULL }
    // průzkumné testy (probe/*) se zapínají jen ručně: ./gradlew :vegacore:test -Dprobe=1 -DprobeFile=…
    listOf("probe", "probeFile").forEach { k -> System.getProperty(k)?.let { systemProperty(k, it) } }
    if (System.getProperty("probe") != null) outputs.upToDateWhen { false }
    // DocsRealityTest čte dokumentaci a kód aplikace: změna jen v nich musí test spustit znovu (jinak „up-to-date“ zakryje rozpor)
    listOf("docs/vega", "vega/src/main", "vega/src/test").forEach { inputs.dir(rootProject.file(it)).withPropertyName("docsReality-$it").optional() }
    inputs.file(rootProject.file("vega/build.gradle.kts")).withPropertyName("docsReality-vegaBuild")
}
