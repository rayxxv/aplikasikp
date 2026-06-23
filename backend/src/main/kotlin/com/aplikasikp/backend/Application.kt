package com.aplikasikp.backend

import com.google.auth.oauth2.GoogleCredentials
import com.google.firebase.FirebaseApp
import com.google.firebase.FirebaseOptions
import com.google.firebase.cloud.FirestoreClient

import com.google.cloud.firestore.Firestore
import io.ktor.server.application.*
import io.ktor.server.engine.*
import io.ktor.server.netty.*
import io.ktor.server.response.*
import io.ktor.server.routing.*
import java.io.InputStream
import org.slf4j.LoggerFactory

import com.aplikasikp.backend.handler.setupNewPermohonanListener
import com.aplikasikp.backend.handler.setupPermohonanStatusListener
import com.aplikasikp.backend.handler.setupBerkasStatusListener
import com.aplikasikp.backend.handler.setupUsersListener


private val log = LoggerFactory.getLogger("com.aplikasikp.backend.Application")


fun main() {

    embeddedServer(Netty, port = 8082, host = "0.0.0.0", module = Application::module)
        .start(wait = true)
}

fun Application.module() {

    val isConnectionSuccess = initFirebase()
    if (!isConnectionSuccess) {
        log.error("Koneksi Firebase gagal! Server tidak bisa berjalan.")
        return
    }

    val db = FirestoreClient.getFirestore()

    val listenerRegistrations = setupFirestoreListeners(db)

    Runtime.getRuntime().addShutdownHook(Thread {
        log.info("Aplikasi dihentikan, membersihkan Firestore listeners...")
        listenerRegistrations.forEach { it.remove() }
        log.info("Semua Firestore listeners berhasil dihapus.")
    })


    routing {
        get("/") {
            call.respondText("Server Ktor Notifikasi Skripsi sedang aktif!")
        }
        get("/health") {
            call.respond(mapOf("status" to "healthy", "timestamp" to System.currentTimeMillis()))
        }
    }
}


private fun initFirebase(): Boolean {
    return try {

        val serviceAccountStream: InputStream = Application::class.java.classLoader
            .getResourceAsStream("service-account.json")
            ?: throw IllegalStateException("File service-account.json tidak ditemukan!")

        val options = FirebaseOptions.builder()
            .setCredentials(GoogleCredentials.fromStream(serviceAccountStream))
            .build()

        FirebaseApp.initializeApp(options)
        log.info("Firebase Admin SDK Berhasil diinisialisasi")
        true
    } catch (e: Exception) {
        log.error("Gagal menginisialisasi Firebase Admin SDK", e)
        false
    }
}


private fun setupFirestoreListeners(db: Firestore): List<com.google.cloud.firestore.ListenerRegistration> {
    log.info("Memulai pemantauan database Firestore...")

    val listeners = listOf(
        setupNewPermohonanListener(db),
        setupPermohonanStatusListener(db),
        setupBerkasStatusListener(db),
        setupUsersListener(db)
    )

    return listeners
}

