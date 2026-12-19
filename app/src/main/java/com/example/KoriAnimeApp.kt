package com.example

import android.app.Application
import androidx.room.Room
import coil.ImageLoader
import coil.ImageLoaderFactory
import coil.disk.DiskCache
import coil.memory.MemoryCache
import com.example.core.concurrency.AppDispatchers
import com.example.core.network.AnimeAv1HttpClient
import com.example.data.local.KoriDatabase
import com.example.data.local.UserPreferencesRepository
import com.example.data.player.ServerPrewarmEngine
import com.example.data.remote.firebase.AdminControlRepository
import com.example.data.remote.firebase.AdminExtendedRepository
import com.example.data.remote.firebase.CommunityLoadState
import com.example.data.remote.firebase.CommunityProfileRepository
import com.example.data.remote.firebase.EpisodeCommentsRepository
import com.example.data.remote.firebase.FirestoreSyncCoordinator
import com.example.data.remote.firebase.FirestoreSyncRepository
import com.example.data.remote.firebase.ModerationReportsRepository
import com.example.data.repository.AnimeRepository
import com.example.data.scraper.AnimeAv1RemoteDataSource
import com.example.ui.components.AppNotificationHub
import com.google.firebase.Firebase
import com.google.firebase.FirebaseApp
import com.google.firebase.auth.auth
import com.google.firebase.firestore.FirebaseFirestore
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch

class AppContainer(application: Application) {
    init {
        if (FirebaseApp.getApps(application).isEmpty()) {
            FirebaseApp.initializeApp(application)
        }
    }

    private val appScope = CoroutineScope(SupervisorJob() + AppDispatchers.io)
    val notificationHub = AppNotificationHub()
    val httpClient = AnimeAv1HttpClient(application)
    private val remoteDataSource = AnimeAv1RemoteDataSource(httpClient)
    private val database = Room.databaseBuilder(
        application,
        KoriDatabase::class.java,
        "kori_anime.db",
    )
        .addMigrations(
            KoriDatabase.MIGRATION_1_2,
            KoriDatabase.MIGRATION_2_3,
            KoriDatabase.MIGRATION_3_4,
        )
        .build()
    private val prewarmEngine = ServerPrewarmEngine(remoteDataSource, database.koriDao())
    val preferencesRepository = UserPreferencesRepository(application)
    private val firestoreDb: FirebaseFirestore = FirebaseFirestore.getInstance(
        application.getString(R.string.firestore_database_id),
    )
    private val firestoreSyncRepository = FirestoreSyncRepository(firestoreDb)
    val communityProfileRepository = CommunityProfileRepository(firestoreDb)
    val episodeCommentsRepository = EpisodeCommentsRepository(firestoreDb)
    val adminControlRepository = AdminControlRepository(firestoreDb)
    val adminExtendedRepository = AdminExtendedRepository(firestoreDb)
    val moderationReportsRepository = ModerationReportsRepository(firestoreDb)
    val firestoreSyncCoordinator = FirestoreSyncCoordinator(
        firestoreRepo = firestoreSyncRepository,
        dao = database.koriDao(),
        preferences = preferencesRepository,
        communityRepo = communityProfileRepository,
    )
    val animeRepository = AnimeRepository(
        context = application,
        httpClient = httpClient,
        remote = remoteDataSource,
        dao = database.koriDao(),
        preferences = preferencesRepository,
        prewarmEngine = prewarmEngine,
        cloudSync = firestoreSyncCoordinator,
        notificationHub = notificationHub,
        activeScopeProvider = { Firebase.auth.currentUser?.uid?.takeIf { it.isNotBlank() } ?: "guest" },
    )

    init {
        appScope.launch {
            adminControlRepository.observeEconomyConfig().collect { state ->
                if (state is CommunityLoadState.Success) {
                    animeRepository.activeEconomyConfig = state.data
                }
            }
        }
    }
}

class KoriAnimeApp : Application(), ImageLoaderFactory {
    lateinit var container: AppContainer
        private set

    override fun onCreate() {
        super.onCreate()
        container = AppContainer(this)
    }

    override fun newImageLoader(): ImageLoader {
        return ImageLoader.Builder(this)
            .okHttpClient {
                container.httpClient.okHttpClient.newBuilder()
                    .addInterceptor { chain ->
                        val req = chain.request().newBuilder()
                            .header("User-Agent", container.httpClient.activeUserAgent)
                            .header("Referer", container.httpClient.activeReferer)
                            .build()
                        chain.proceed(req)
                    }
                    .build()
            }
            .allowRgb565(true)
            .fetcherDispatcher(AppDispatchers.io)
            .decoderDispatcher(AppDispatchers.compute)
            .transformationDispatcher(AppDispatchers.compute)
            .memoryCache {
                MemoryCache.Builder(this)
                    .maxSizePercent(0.12)
                    .build()
            }
            .diskCache {
                DiskCache.Builder()
                    .directory(cacheDir.resolve("coil_poster_cache"))
                    .maxSizeBytes(24L * 1024L * 1024L)
                    .build()
            }
            .components {
                if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.P) {
                    add(coil.decode.ImageDecoderDecoder.Factory())
                } else {
                    add(coil.decode.GifDecoder.Factory())
                }
            }
            .crossfade(true)
            .build()
    }
}
