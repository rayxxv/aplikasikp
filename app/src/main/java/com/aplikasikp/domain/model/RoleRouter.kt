package com.aplikasikp.domain.model

sealed class RoleDestination {
    object DashboardMahasiswa : RoleDestination()
    object DashboardTendik : RoleDestination()
    object DashboardKoordinator : RoleDestination()
    object DashboardAdmin : RoleDestination()
    object AccessDenied : RoleDestination()
}

object RoleRouter {
    fun route(user: User): RoleDestination = when (user) {
        is Mahasiswa -> RoleDestination.DashboardMahasiswa
        is Tendik    -> RoleDestination.DashboardTendik
        is Dosen     -> if (user.isKoordinator) {
            RoleDestination.DashboardKoordinator
        } else {
            RoleDestination.AccessDenied
        }
        is Admin     -> RoleDestination.DashboardAdmin
    }
}
