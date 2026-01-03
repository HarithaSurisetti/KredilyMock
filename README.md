# KredilyMock
Offline-first Android location tracker ensuring zero data loss. Continuously collects coordinates via FusedLocationProvider and caches them in Room DB during outages. Automatically syncs pending logs in FIFO order upon reconnection using WorkManager. Built with Kotlin and MVVM.
