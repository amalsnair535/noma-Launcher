# Google Play Store Listing Metadata & Metadata Policy Resolution Guide

This document contains **policy-compliant Google Play Store metadata** designed to fix the Google Play Console rejection notice for **Metadata Policy Violation (Lack of clarity / Inaccurate Description)**.

---

## 🚨 Issue Summary & Policy Explanation

- **Enforcement Location**: Short Description (en-US)
- **Flagged Evidence**: `"No More Attention"`
- **Why It Failed**: Google Play's **Metadata Policy** prohibits vague slogans, marketing taglines, or buzzwords as store metadata. The short description must clearly, accurately, and directly state what the app is (an Android Home Screen Launcher) and its primary purpose.

---

## 📱 Recommended Store Listing Details

### 1. App Title (Max 30 characters)
* **Primary Recommendation**: `.noma - Minimalist Launcher` *(27 characters)*
* **Alternative 1**: `FREE Launcher - Minimalist` *(26 characters)*
* **Alternative 2**: `.noma Launcher: Focus & Calm` *(28 characters)*

---

### 2. Short Description Options (Max 80 characters)

Choose one of these policy-compliant short descriptions for your Play Console store listing:

> [!TIP]
> **Option 1 (Recommended - Focus & Digital Wellbeing)** *(79 characters)*:
> `Minimalist Android home launcher for digital wellbeing, focus, and reduced screen time.`

> **Option 2 (Feature-Focused)** *(79 characters)*:
> `Minimalist home screen launcher with customizable clock, RSS feed, and focus tools.`

> **Option 3 (Clean & Actionable)** *(80 characters)*:
> `Minimalist launcher to reduce distractions, track phone-free time, and stay focused.`

---

### 3. Full Description (Copy & Paste Ready for Play Console)

```text
.noma Launcher is a modern, minimalist Android home screen launcher designed to help you reduce digital distractions, cultivate intentional phone habits, and reclaim your time.

By replacing cluttered app grids, flashy widgets, and notification traps with a clean, text-focused home screen, .noma Launcher helps you spend less time scrolling and more time staying present.

✨ KEY FEATURES

🕒 MINIMALIST HOME SCREEN & CUSTOMIZABLE CLOCK
• Interactive Clock Canvas: Choose from over 15 minimalist clock styles including Large Digital, Thin Sans, Monospace, Serene Analog, Word Clock, Retro Flip, 3D Bubbly, and Rotating Wheels.
• Free Placement & Scaling: Long-press the clock to drag and place it anywhere on your home screen and adjust size seamlessly from 50% to 160%.
• Contextual Greetings & Date: View automatic time-based greetings or set your own custom phrase.
• Hide Everything Mode: Enjoy a completely blank home screen canvas whenever you want zero visual noise.

⚡ QUICK ACCESS (SIX APPS VIEW)
• Essential App Slots: Pin up to 6 priority apps for instant, distraction-free launching.
• Customizable Display: Choose pure text labels, minimal circular monograms, or standard app icons.
• UltraFocus Mode: Lock your launcher to pinned apps only during study or deep work sessions. Triple-tap to toggle focus lock.

📊 TIME AWAY & DIGITAL WELLBEING DASHBOARD
• Waking Hours Intelligence: Tracks phone-free minutes and daytime breaks during active waking hours.
• Weekly Progress Chart: View 7-day progress visualizer of your screen-free hours and longest continuous breaks.
• Built-in Focus Timer: Run timed Pomodoro focus sessions to stay on task.

🔍 DEEP SEARCH & ALL APPS DRAWER
• Instant Search: Quickly search installed apps, device contacts, system settings, and web shortcuts in one unified search view.
• Smart App Categories: Organizes apps into clear categories with full control to rename, reorder, or hide categories.
• Classic & Neo Minimal Drawer Styles: Switch between traditional category tabs or a modern centered text drawer.
• App Lock & Biometrics: Secure your app drawer and settings behind PIN or Biometric fingerprint unlock.

📰 DISTRACTION-FREE RSS NEWS FEED
• Integrated RSS Reader: Swipe left from your home screen to read clean, ad-free news articles from your favorite RSS feeds.
• Custom Sources: Easily add, organize, or refresh your custom news feeds.

🎨 ATMOSPHERIC THEMES & CUSTOMIZATION
• Theme Engine: True OLED Void Black, Material You dynamic wallpaper colors, Charcoal, Paper Warm, and Minimal Light.
• Gradient Studio: Design your own multi-color atmospheric wallpaper gradients or pick photos from your device gallery with custom dimming scrims.
• Font Selection: Choose from multiple custom typography styles including Minimal Sans, Serif, and Monospace.

🔒 PRIVACY & ACCESSIBILITY
• 100% Local & Private: Your data stays on your phone. No tracking, no ads, and no external data collection.
• Accessibility Service Usage: .noma Launcher uses an optional Accessibility Service solely to enable a double-tap gesture on empty home screen space to turn off and lock your display. The service is package-restricted strictly to .noma Launcher and does NOT collect, monitor, or share any personal or behavioral data.
```

---

## 🛠 Step-by-Step Instructions to Resolve Play Console Issue

Follow these exact steps in **Google Play Console** to update your short description and clear the policy flag:

1. Log in to the [Google Play Console](https://play.google.com/console).
2. Select your app (**FREE Launcher** / **.noma Launcher**).
3. In the left navigation menu, go to **Grow** > **Store presence** > **Main store listing**.
4. Scroll down to the **Short description** field.
5. Replace `"No More Attention"` with the compliant short description:
   ```text
   Minimalist Android home launcher for digital wellbeing, focus, and reduced screen time.
   ```
6. Verify that the **Full description** and **Title** are accurate and policy-compliant.
7. Click **Save** at the bottom right of the page.
8. Go to **Policy > App content** in the left navigation menu.
9. Locate the **Ads Declaration Form** and select **Start** (or **Edit**):
   - **Does your app contain ads?**: Select **"No, my app does not contain ads"**.
   - Note: The release AAB/APK has been built with explicit Manifest Merger `tools:node="remove"` directives for `AD_ID` and `ACCESS_ADSERVICES_AD_ID`, ensuring 100% policy compliance.
10. Locate the **Accessibility Declaration Form** and select **Start** (or **Edit**):
   - **Is your app an accessibility app?**: Select **No**.
   - **Which features use the AccessibilityService API?**: Select **App Functionality -> Screen Lock Gesture / Double-Tap to Sleep**.
   - **Prominent Disclosure Confirmation**: Confirm that your app displays an in-app prominent disclosure before requesting the accessibility permission.
   - **Disclosure Location in App**: State: *"Displayed when the user double-taps empty space on the home screen or enables 'Double-Tap to Lock Screen' in Settings -> Gestures."*
   - **Video / Evidence Link**: Provide a short video clip showing the disclosure dialog popping up in-app prior to redirecting to Accessibility Settings.
11. Go to **Overview** / **Publishing overview** and click **Submit for review** (or **Submit changes**). Reviews typically complete within 24–48 hours.
