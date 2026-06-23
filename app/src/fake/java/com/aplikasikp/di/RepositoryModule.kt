package com.aplikasikp.di

import com.aplikasikp.data.fake.*
import com.aplikasikp.domain.repository.*
import org.koin.dsl.module

val repositoryModule = module {

    single { InMemoryUserRepository() }
    single { InMemoryPermohonanRepository() }
    single { InMemoryBerkasRepository() }


    single<UserRepository> { get<InMemoryUserRepository>() }
    single<PermohonanRepository> { get<InMemoryPermohonanRepository>() }
    single<BerkasRepository> { get<InMemoryBerkasRepository>() }
    single<StorageRepository> { InMemoryStorageRepository() }
    single<NotifikasiRepository> { InMemoryNotifikasiRepository() }

    single<DosenRepository> {
        InMemoryDosenRepository(
            userRepository = get(),
            permohonanRepository = get()
        )
    }

    single<AuthRepository> {
        val authRepo = InMemoryAuthRepository(get(), get())
        SeedData.seedInMemoryRepositories(
            userRepo = get(),
            permohonanRepo = get(),
            berkasRepo = get(),
            authRepo = authRepo
        )
        authRepo
    }
}
