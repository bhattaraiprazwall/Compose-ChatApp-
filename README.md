# ComposeChatApp

A modern Android chatting application built with **Kotlin**, **Jetpack Compose**, **Material 3**, **Compose Navigation**, and **StateFlow (MVVM)**.

## Features
- **Conversations List**: Live search by contact or message text, filter chips (*All*, *Unread*, *Online*), pinned chats, unread badges, and online status indicators.
- **Real-Time Chat Experience**: Interactive chat screen with message bubbles, delivery/read checkmarks, long-press emoji reactions, reply-to quoting, and animated typing indicators.
- **Simulated Two-Way Messaging**: Built-in coroutine-powered reply simulator so you can test sending and receiving messages immediately without configuring a backend.
- **New Chat Dialog**: Create new conversations directly from the floating action button.
- **Material 3 & Adaptive Theming**: Full Light, Dark, and Android 12+ Dynamic Color support, plus edge-to-edge keyboard (`imePadding`) handling.

## Build on Your Phone (GitHub Actions Cloud Build)
1. Create a new repository on [GitHub](https://github.com) from your phone's browser.
2. Unzip `ComposeChatApp.zip` and upload all files inside the `ComposeChatApp/` folder (including `.github/workflows/build.yml`) to the root of your repository.
3. Open the **Actions** tab in your repository and wait for **Build Debug APK** to finish (you can also trigger it manually via **Run workflow**).
4. Tap the completed workflow run, scroll to **Artifacts**, and download **ComposeChatApp-debug-apk**.
5. Unzip the downloaded artifact on your phone and tap `app-debug.apk` to install it (enable **Install unknown apps** for your file manager/browser if prompted).

## Build in Android Studio
1. Unzip `ComposeChatApp.zip` and open the `ComposeChatApp` folder in **Android Studio** (Ladybug / 2024.2 or newer).
2. Let Gradle sync download dependencies (requires JDK 17).
3. Run the `app` configuration on an Android emulator or physical device (API 26+).

## Connecting a Real Backend
`ChatRepository` implements the `ChatDataSource` interface. To connect Firebase Firestore, Supabase Realtime, or a WebSocket + Room backend, provide a new `ChatDataSource` implementation and inject it into `ConversationListViewModel` and `ChatViewModel`.
