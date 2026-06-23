package com.aplikasikp.di

import com.aplikasikp.data.firebase.*
import com.aplikasikp.domain.repository.*
import org.koin.core.module.dsl.bind
import org.koin.core.module.dsl.singleOf
import org.koin.dsl.module

val repositoryModule = module {
    singleOf(::FirebaseAuthRepositoryImpl) { bind<AuthRepository>() }
    singleOf(::FirestoreUserRepositoryImpl) { bind<UserRepository>() }
    singleOf(::FirestorePermohonanRepositoryImpl) { bind<PermohonanRepository>() }
    singleOf(::FirestoreBerkasRepositoryImpl) { bind<BerkasRepository>() }
    singleOf(::FirebaseStorageRepositoryImpl) { bind<StorageRepository>() }
    singleOf(::FirestoreNotifikasiRepositoryImpl) { bind<NotifikasiRepository>() }
    singleOf(::FirestoreDosenRepositoryImpl) { bind<DosenRepository>() }
}
