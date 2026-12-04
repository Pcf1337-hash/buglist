package com.buglist.security

/** A permission dialog may send onUserLeaveHint even though the app remains visible. */
class PermissionLeaveGuard {
    private var requesting = false
    private var deferredLeave = false

    fun beginRequest() { requesting = true }
    fun endRequest() { requesting = false }
    fun onResumed() { deferredLeave = false }

    fun lockOnLeaveHint(): Boolean {
        if (!requesting) return true
        deferredLeave = true
        return false
    }

    // A real stop includes screen-off and system interruptions without a leave hint.
    // Permission overlays only pause the visible activity; configuration changes retain it.
    fun lockOnStop(changingConfiguration: Boolean): Boolean = !changingConfiguration
}
