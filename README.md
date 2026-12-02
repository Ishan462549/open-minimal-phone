# Open Minimal Phone (OMP)

Open Minimal Phone is a work-in-progress Android app for people who want to pick up their phone, do one thing, and put it down. I started sketching it after seeing the Light Phone III. Most days I reach for my phone to call someone, reply to a message, or listen to music. I wanted to see how those tasks would feel in a simple black-and-white interface without a social feed.

I design each screen, use ChatGPT to help turn my sketches into Kotlin and Jetpack Compose, and try the interactions on an Android emulator. Calls and messaging are the furthest along. Spotify is currently a player mockup.

## Try it in Android Studio

1. Clone this repository, or paste its URL into Android Studio’s **Get from Version Control** dialog.

   ```sh
   git clone https://github.com/Ishan462549/open-minimal-phone.git
   ```

2. Open the `open-minimal-phone` folder and let Gradle sync. The project uses Android SDK Platform 37 to compile and JDK 25 for Gradle. Accept the SDK installation prompt if it appears.
3. Select the **app** run configuration and an emulator or device running Android 6.0 (API 23) or later. I use an Android 16 (API 36) emulator.
4. Click **Run**, then swipe up on the analog clock to reach the home menu.

## Walk through a missed call

Open **Phone → Calls** and tap **Riya Mehta**. Two actions appear beneath the sample missed call:

- **Call** fills in Riya’s number on the dial pad. The handset button opens Android’s dialer, where you can decide whether to place the call.
- **Message** opens Riya’s conversation. Tap **Reply**, type on the black keyboard, and tap **Send**. Your reply appears on the right and is saved locally. Conversations use sample data, and SMS delivery is still on the roadmap.

You can also open **Messages** directly. Long messages have a one-line preview in the inbox. Opening an unread conversation moves it from **New messages** to **Messages**.

## The rest of the prototype

- **Lock screen:** A white analog clock on black. Swipe to enter the app, or set an optional four-digit PIN under **Settings → Screen lock**. The PIN protects entry to OMP itself.
- **Alerts:** To see call and message notifications on OMP’s lock screen, choose **Settings → Set up call and message alerts** and grant Android notification access.
- **Other tools:** Contacts, Maps, Spotify, Camera, Photos, Notes, and Calendar have first-pass screens for exploring their layouts.

## Feedback

If you try OMP, I’d love to hear which everyday task felt easy and which took one tap too many. [Open an issue](https://github.com/Ishan462549/open-minimal-phone/issues) with the screen name, what you tried, and what you expected to happen.
