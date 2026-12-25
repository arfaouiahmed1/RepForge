package com.repforge.core.health

import androidx.activity.result.contract.ActivityResultContract
import androidx.health.connect.client.PermissionController

/** Opens Health Connect's own screen for [HealthLink.permissions] and returns the ones that were granted. */
fun healthPermissionRequest(): ActivityResultContract<Set<String>, Set<String>> =
    PermissionController.createRequestPermissionResultContract()
