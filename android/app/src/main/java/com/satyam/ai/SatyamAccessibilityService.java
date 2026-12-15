package com.satyam.ai;

import android.accessibilityservice.AccessibilityService;
import android.view.accessibility.AccessibilityEvent;

public class SatyamAccessibilityService extends AccessibilityService {

    @Override
    public void onAccessibilityEvent(AccessibilityEvent event) {
        // Navigation events are intentionally not inspected.
    }

    @Override
    public void onInterrupt() {
        // No ongoing action to interrupt.
    }
}
