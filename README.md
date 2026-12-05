# ProjectHub

Android app (Kotlin, Jetpack Compose, Room, Firebase) to manage several projects with a hybrid methodology:
**APQP phases + Stage-Gate reviews + Lean tools + PMI PMBOK management items.**

## Features
- Multi-project portfolio dashboard (overall progress, current gate, late tasks)
- Templates: Hybrid (default), APQP, Stage-Gate, Simple (phases, deliverables and dates pre-filled)
- Tasks: responsible person, dates, priority, status, completion % (5% steps), notes, Lean tag
- Automatic roll-up: task % -> phase % -> project % -> portfolio %
- Gate review per phase (Go / Hold / Recycle / Kill), Kanban with WIP limit, risk register + heat map, team view
- **Team sharing**: share a project with a QR code, teammates scan it and everyone edits the same project, synced live (also works offline, syncs when back online)
- French / English switch, remembered between launches
- Animated UI: opening screen ("Made by Rahmonovic"), gradient header, progress rings and bars, press effects
- Works fully offline without Firebase (team sharing is then disabled)

## Get the APK from GitHub
1. Push this folder to the `main` branch of a GitHub repository (the `.github` folder must be at the root).
2. Open **Actions**: "Build APK" runs on each push (about 5 minutes).
3. Download the **ProjectHub-apk** artifact, install `ProjectHub.apk` on the phones.

## Turn on team sharing (Firebase, free plan)
1. Go to https://console.firebase.google.com -> **Add project**.
2. In the project, click the Android icon -> package name **com.projecthub** -> Register app -> **download google-services.json**.
3. Put that file in the repository at **app/google-services.json** (next to `app/build.gradle.kts`) and commit it.
4. In Firebase: **Build -> Firestore Database -> Create database** (any location).
5. Open the **Rules** tab, replace the content with the file `firestore.rules` of this repository, click **Publish**.
6. Let GitHub rebuild, then install the new APK on every phone.

Use: open a project -> **share icon** -> show the QR code. On the other phone: home screen -> **Join** -> scan.
(If a phone cannot scan, use "Send code" and paste the code in the Join window.)

Notes
- The QR code carries a random project id. Anyone holding it can join, so share it only with your team.
- Scanning uses Google Play services (Google code scanner). No camera permission is needed.
- Deleting a shared project deletes it for everyone; "Leave" removes it from your phone only.
