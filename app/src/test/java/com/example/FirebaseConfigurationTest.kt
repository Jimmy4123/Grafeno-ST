package com.example

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import com.google.firebase.FirebaseApp
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FirebaseFirestore
import java.io.File
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class FirebaseConfigurationTest {

    @Test
    fun `google services plugin generates valid resources for provisioned firebase project`() {
        val context = ApplicationProvider.getApplicationContext<Context>()

        val projectId = context.getString(R.string.project_id)
        val googleAppId = context.getString(R.string.google_app_id)
        val googleApiKey = context.getString(R.string.google_api_key)
        val senderId = context.getString(R.string.gcm_defaultSenderId)
        val webClientId = context.getString(R.string.default_web_client_id)
        val firestoreDatabaseId = context.getString(R.string.firestore_database_id)

        assertEquals("gen-lang-client-0750337466", projectId)
        assertEquals("86192717338", senderId)
        assertEquals("ai-studio-android-platiun-459bfb1f-0675-4c61-a3b8-65f4533ae615", firestoreDatabaseId)

        assertTrue("google_app_id debe pertenecer al proyecto 86192717338", googleAppId.startsWith("1:86192717338:android:"))
        assertTrue("google_api_key debe estar presente y no ser placeholder", googleApiKey.startsWith("AIza") && googleApiKey.length > 20)
        assertTrue(
            "default_web_client_id debe pertenecer al proyecto para Google Sign-In",
            webClientId.startsWith("86192717338-") && webClientId.endsWith(".apps.googleusercontent.com"),
        )
        assertFalse(projectId.contains("remixed-project-id"))
        assertFalse(webClientId.contains("examplewebclientid"))
    }

    @Test
    fun `firebase app auth and named firestore initialize cleanly`() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val app = FirebaseApp.getApps(context).firstOrNull() ?: FirebaseApp.initializeApp(context)
        assertNotNull("FirebaseApp debe inicializarse correctamente", app)

        val options = app!!.options
        assertEquals("gen-lang-client-0750337466", options.projectId)
        assertEquals(context.getString(R.string.google_app_id), options.applicationId)
        assertEquals(context.getString(R.string.google_api_key), options.apiKey)

        val databaseId = context.getString(R.string.firestore_database_id)
        val firestore = FirebaseFirestore.getInstance(app, databaseId)
        assertNotNull("FirebaseFirestore debe inicializarse con el databaseId configurado", firestore)
        assertEquals("gen-lang-client-0750337466", firestore.app.options.projectId)

        val auth = FirebaseAuth.getInstance(app)
        assertNotNull("FirebaseAuth debe inicializarse", auth)
        assertEquals(app.name, auth.app.name)
    }

    @Test
    fun `application container wires firebase repositories without crashing`() {
        val app = ApplicationProvider.getApplicationContext<Context>().applicationContext as? KoriAnimeApp
        assertNotNull("Application debe ser KoriAnimeApp", app)
        assertNotNull(app!!.container.communityProfileRepository)
        assertNotNull(app.container.adminControlRepository)
        assertNotNull(app.container.firestoreSyncCoordinator)
    }

    @Test
    fun `google-services json file exists in source tree and matches BuildConfig applicationId`() {
        val gsFile = listOf(File("google-services.json"), File("app/google-services.json"))
            .firstOrNull { it.exists() && it.isFile }
        assertNotNull("app/google-services.json debe existir en el código fuente", gsFile)

        val root = Json.parseToJsonElement(gsFile!!.readText(Charsets.UTF_8)).jsonObject
        val projectInfo = root["project_info"]!!.jsonObject
        assertEquals("gen-lang-client-0750337466", projectInfo["project_id"]!!.jsonPrimitive.content)
        assertEquals("86192717338", projectInfo["project_number"]!!.jsonPrimitive.content)

        val clients = root["client"]!!.jsonArray
        assertTrue("Debe haber al menos un cliente configurado", clients.isNotEmpty())

        val matchingClient = clients.firstOrNull { element ->
            val pkg = element.jsonObject["client_info"]
                ?.jsonObject?.get("android_client_info")
                ?.jsonObject?.get("package_name")
                ?.jsonPrimitive?.content
            pkg == BuildConfig.APPLICATION_ID
        }
        assertNotNull(
            "google-services.json debe contener el package_name ${BuildConfig.APPLICATION_ID}",
            matchingClient,
        )

        val oauthClients = matchingClient!!.jsonObject["oauth_client"]!!.jsonArray
        val hasWebClient = oauthClients.any {
            it.jsonObject["client_type"]?.jsonPrimitive?.content == "3"
        }
        assertTrue("Debe existir un cliente OAuth web (client_type = 3) para Credential Manager", hasWebClient)
    }
}
