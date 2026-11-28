# MindfulDays

MindfulDays is an Android mindfulness app built with Kotlin, Jetpack Compose, Material 3, and Jetpack Glance. It practices the nine mindfulness attitudes and provides a persistent meditation timer, Gemini reflections, a journal, progress statistics, reminders, and home-screen widgets.

## Features

- Daily attitude rotation, with an option to choose any of the nine attitudes.
- Meditation timer with 5, 10, 15, and 20 minute presets, a custom duration, breathing animation, and persistent timer state.
- Foreground timer service with pause and stop actions in its notification.
- MindfulDays Glance widget with a live countdown, timer controls, attitude, reflection, recent activity, and shortcuts.
- Simple widget with a direct meditation action and a Settings shortcut.
- Gemini reflection, short practice recommendation, and word of the day, with offline fallback content.
- Journal of completed sessions and reflections, reflection favorites, weekly activity chart, and streaks.
- Daily reminders, sound and vibration preferences, onboarding, and dark mode.

## Requirements

- Android Studio with the Android SDK configured.
- JDK version required by the Gradle wrapper.
- A Gemini API key for online reflections; local fallback content works without one.

Put the Gemini key in the ignored `local.properties` file alongside your SDK configuration:

```properties
GEMINI_API_KEY=your_key_here
```

The Gradle build reads this value into `BuildConfig.GEMINI_API_KEY`. Do not commit `local.properties` or signing credentials.

## Build

```bash
./gradlew assembleDebug
```

## Add a widget

Install the debug app on an emulator or device, long-press the home screen, open **Widgets**, and choose **MindfulDays**. Add either the meditation shortcut widget or the attitude and progress widget. Android may ask for notification permission when the app first opens.

The timer service declares Android's `specialUse` foreground-service type because the countdown is a user-visible, ongoing meditation session. Daily reminders use inexact repeating alarms so Android can batch them for battery efficiency.
