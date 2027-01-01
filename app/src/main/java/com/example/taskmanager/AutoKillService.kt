package com.example.taskmanager

import android.accessibilityservice.AccessibilityService
import android.view.accessibility.AccessibilityEvent
import android.view.accessibility.AccessibilityNodeInfo

import android.util.Log

class AutoKillService : AccessibilityService() {

    override fun onAccessibilityEvent(event: AccessibilityEvent) {
        if (event.eventType == AccessibilityEvent.TYPE_WINDOW_STATE_CHANGED || 
            event.eventType == AccessibilityEvent.TYPE_WINDOW_CONTENT_CHANGED) {
            val rootNode = rootInActiveWindow ?: return

            // 1. Look for and tap the "Force stop" trigger action
            val targetButtons = rootNode.findAccessibilityNodeInfosByText("Force stop")
            for (node in targetButtons) {
                var clickableNode: AccessibilityNodeInfo? = node
                while (clickableNode != null && !clickableNode.isClickable) {
                    clickableNode = clickableNode.parent
                }
                if (clickableNode?.isEnabled == true) {
                    Log.d("AutoKillService", "Clicking Force stop")
                    clickableNode.performAction(AccessibilityNodeInfo.ACTION_CLICK)
                }
            }

            // 2. Clear out the subsequent confirmation dialog safely
            var clickedConfirm = false
            val confirmationButtons = rootNode.findAccessibilityNodeInfosByText("OK")
            for (node in confirmationButtons) {
                var clickableNode: AccessibilityNodeInfo? = node
                while (clickableNode != null && !clickableNode.isClickable) {
                    clickableNode = clickableNode.parent
                }
                if (clickableNode?.isEnabled == true) {
                    Log.d("AutoKillService", "Clicking OK")
                    clickableNode.performAction(AccessibilityNodeInfo.ACTION_CLICK)
                    clickedConfirm = true
                }
            }

            if (clickedConfirm) {
                Log.d("AutoKillService", "Returning back")
                // Return to the app seamlessly
                performGlobalAction(GLOBAL_ACTION_BACK)
            }
        }
    }

    override fun onInterrupt() {}
}