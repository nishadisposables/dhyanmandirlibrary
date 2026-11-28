package com.dhyanmandir.library

import android.app.Application

/**
 * Single [Application] host for the library app.
 * Wires the Room database, repository, backup manager and ViewModels.
 */
class DhyanMandirApp : Application() {
    val serviceLocator by lazy { ServiceLocator(this) }
}