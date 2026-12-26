package com.repforge.core.health

import android.content.Context
import android.os.RemoteException
import androidx.health.connect.client.HealthConnectClient
import androidx.health.connect.client.permission.HealthPermission
import androidx.health.connect.client.records.ExerciseSessionRecord
import com.repforge.core.model.Workout
import java.io.IOException
import java.time.ZoneId
import kotlin.coroutines.cancellation.CancellationException

class ConnectHealthLink(context: Context) : HealthLink {
    private val context = context.applicationContext

    override val isAvailable: Boolean
        get() = HealthConnectClient.getSdkStatus(context) == HealthConnectClient.SDK_AVAILABLE

    override val writeWorkoutPermissions: Set<String> = setOf(
        HealthPermission.getWritePermission(ExerciseSessionRecord::class),
    )

    override val permissions: Set<String> = writeWorkoutPermissions

    override suspend fun isAllowed(): Boolean = isAllowed(HealthScope.WriteWorkouts)

    override suspend fun isAllowed(scope: HealthScope): Boolean = attempt { client ->
        client.isGranted(permissionsFor(scope))
    }

    override suspend fun write(workout: Workout): Boolean {
        // The clock as version, so that a later write of the same workout wins.
        val record = sessionRecord(workout, ZoneId.systemDefault(), System.currentTimeMillis()) ?: return false
        return attempt { client ->
            if (!client.isGranted(writeWorkoutPermissions)) return@attempt false
            client.insertRecords(listOf(record))
            true
        }
    }

    override suspend fun delete(workoutId: String): Boolean = attempt { client ->
        client.deleteRecords(ExerciseSessionRecord::class, emptyList(), listOf(workoutId))
        true
    }

    private fun permissionsFor(scope: HealthScope): Set<String> = when (scope) {
        HealthScope.WriteWorkouts -> writeWorkoutPermissions
    }

    private suspend fun HealthConnectClient.isGranted(required: Set<String>): Boolean =
        permissionController.getGrantedPermissions().containsAll(required)

    private suspend fun attempt(block: suspend (HealthConnectClient) -> Boolean): Boolean {
        if (!isAvailable) return false
        return try {
            block(HealthConnectClient.getOrCreate(context))
        } catch (e: CancellationException) {
            // It is an IllegalStateException too, so it has to be caught first.
            throw e
        } catch (e: IOException) {
            false
        } catch (e: RemoteException) {
            false
        } catch (e: SecurityException) {
            false
        } catch (e: IllegalStateException) {
            // What Android 14 and later throw for the rate limit and other service errors.
            false
        }
    }
}
