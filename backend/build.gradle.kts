// 1. PLUGIN YANG DIGUNAKAN
plugins {
    // Plugin utama untuk menjalankan program berbasis Kotlin JVM (non-Android)
    kotlin("jvm")
    // Plugin untuk menandakan bahwa ini adalah aplikasi server mandiri yang memiliki fungsi main()
    application
}

group = "com.aplikasikp.backend"
version = "1.0.0"

// 2. KELAS UTAMA UNTUK DIJALANKAN (Main Class Entrypoint)
application {
    // Menunjuk ke file Application.kt sebagai program yang dijalankan pertama kali
    mainClass.set("com.aplikasikp.backend.ApplicationKt")
}

// 3. DAFTAR LIBRARY YANG DIBUTUHKAN (Dependencies)
dependencies {
    // Core Engine dari Ktor Server
    implementation("io.ktor:ktor-server-core-jvm:2.3.12")
    
    // Netty: Web server engine ringan (seperti Tomcat) untuk menjalankan Ktor secara lokal
    implementation("io.ktor:ktor-server-netty-jvm:2.3.12")
    
    // Modul Ktor untuk mengubah data objek Kotlin menjadi format JSON (Content Negotiation)
    implementation("io.ktor:ktor-server-content-negotiation-jvm:2.3.12")
    implementation("io.ktor:ktor-serialization-kotlinx-json-jvm:2.3.12")
    
    // Firebase Admin SDK: Library resmi Google untuk menghubungkan server kita ke Firebase
    implementation("com.google.firebase:firebase-admin:9.2.0")
    
    // Library untuk memproses data penanggalan waktu (tanggal pendaftaran/revisi)
    implementation("org.jetbrains.kotlinx:kotlinx-datetime:0.6.1")

    // Logback: Library pencetak logs/catatan server di tab Run Android Studio
    implementation("ch.qos.logback:logback-classic:1.4.14")
}

// 4. VERSI JAVA YANG DIGUNAKAN
kotlin {
    // Memastikan program dicompile dan dijalankan menggunakan Java JDK 17
    jvmToolchain(17)
}
