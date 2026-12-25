# Vipassana Bell 1.6c Admin guide

## 1. Home screen

When Vipassana Bell is the home screen, the Home button always opens the **"Today"** screen and the Back button does not leave the app. This suits a phone used only to ring bells in the meditation hall.

### Set as the home screen

1. Open **Settings**, go to the **Fixed phone** group.
2. Turn on **Use the app as home screen**.
3. When the phone asks, choose **Vipassana Bell**, then tap **Set as default** or **Always**.
4. Press Home to test, then restart the phone once: it must go straight to the **"Today"** screen.

Image: the home app picker.

**The phone does not ask:** open the phone's Settings, then tap your phone brand below to see how. Item names may differ by a few words depending on the phone.

<details data-brand="samsung">
<summary><b>Samsung</b></summary>

Apps › Choose default apps › Home app › **Vipassana Bell**.

To stop: choose **One UI Home**.
</details>

<details data-brand="xiaomi,redmi,poco">
<summary><b>Xiaomi, Redmi, Poco</b></summary>

Xiaomi settings do not let you choose it directly. Do this:

1. Apps › Manage apps › ⋮ (top right) › More settings › Default apps › Home screen › **Reset to default**.
2. Press Home; when the phone asks, choose **Vipassana Bell**.

- The phone switches to the 3-button bar by itself, and swipe gestures cannot be used. This is a Xiaomi limit, not an app fault.
- If the phone goes back to the Xiaomi home screen after a restart: do it again, or use Screen pinning (see the end of this section).

To stop: do step 1, then press Home and choose the Xiaomi home screen.
</details>

<details data-brand="oppo,realme">
<summary><b>Oppo, Realme</b></summary>

App management (or Apps) › Default apps › Home screen app › **Vipassana Bell**.

To stop: choose **System Launcher** (Realme Go edition: **Quickstep**).
</details>

<details data-brand="vivo,iqoo">
<summary><b>Vivo, iQOO</b></summary>

Apps › Default apps › Home screen app › **Vipassana Bell**. Older phones: More settings › Permission management › Default app settings › Home screen.

Some Vivo phones go back to the Vivo home screen after a restart or after a long idle time. After setting it, leave the phone alone for about 30 minutes, then press Home to test. If it does not stay, use Screen pinning (see the end of this section).

To stop: choose the Vivo home screen.
</details>

<details data-brand="huawei">
<summary><b>Huawei</b></summary>

Apps › Default apps › Launcher › **Vipassana Bell**. If the phone shows a warning, tap **Change**.

To stop: choose the Huawei home screen.
</details>

<details data-brand="google,motorola">
<summary><b>Google Pixel, Motorola</b></summary>

Apps › Default apps › Home app › **Vipassana Bell**.

To stop: choose **Pixel Launcher** (Pixel) or **Moto App Launcher** (Motorola).
</details>

<details data-brand="tecno,infinix">
<summary><b>Tecno, Infinix</b></summary>

App management › Default apps › Home screen app › **Vipassana Bell**.

To stop: choose the brand's home screen (HiOS or XOS).
</details>

<details data-brand="other">
<summary><b>Other brands</b></summary>

Type "home" or "default" in the search box at the top of Settings, then choose **Vipassana Bell**.

To stop: the old home screen usually has Launcher, Home or System in its name.
</details>

### Stop using

1. Open **Settings › Fixed phone**, turn off **Use the app as home screen**.
2. When the phone asks, choose the old home screen (its name is in the brand card above); if there is an **Always** button, tap it.
3. Press Home to test: it must go back to the old home screen.

The phone does not ask: follow the brand card above and choose the old home screen.

> **This never asks for the PIN, so you can always stop using it.**

### Home screen or Screen pinning

Both keep the phone on Vipassana Bell. Choose one.

- **Home screen:** the Home button opens the "Today" screen, no unlock code needed. A looser lock: the notification bar can still be pulled down and the phone's Settings opened. This suits a phone used only for bells.
- **Screen pinning** (User guide, section 8): a tighter lock; unpinning needs the phone's unlock code. This suits a phone also used for other things, pinned only while it stays in the meditation hall or office.

Notes:

- While the app is the home screen, **Screen pinning** turns off by itself.
- When the phone restarts, the app opens on the **"Today"** screen by itself.

## 2. Open Admin and the PIN

**How to open Admin:** tap the **Version** line at the bottom of **Settings** 10 times. The app does not count the taps on screen and does not ask for a code.

### PIN

The 4-digit PIN is used for the **Edit lock** (User guide, section 8). Turn it on or off in **Settings › Edit lock**.

- **A user forgot the PIN:** go to **Admin › PIN**, tap the eye icon to see the **Current PIN**, or tap **Set a different PIN**. The old PIN is not needed. A PIN set in an earlier version can be shown after it has been entered correctly once.
- **Stop using the PIN:** tap **Remove the PIN**. The edit lock turns off too.
- With a PIN set, every change asks for it, once until you leave the app. Viewing the schedule and the **STOP** button never ask.
- Backup files do not contain the PIN. Importing a file on another phone does not change that phone's PIN.

### Phones still using the old password

A phone updated from version 1.5 or earlier with **Require password** on stays locked with the old password. Setting a PIN moves it to the new way for good.

- **See the password:** in **Admin › PIN**, tap the eye icon in the password box.
- **Change the password:** enter the new password in the box (at least 4 characters), tap **Save**.
- **Actions that need the password:** a selected action needs the password; an unselected one goes ahead. Tap **Reset to defaults** to put the list back.
- The **Password protect** switch of each program only applies to phones locked with the old password.

## 3. Automatic backups

When **Daily auto backup** is on (Settings › Backup and new phone), every day after 0:00 the app saves a copy to the chosen folder, only if the data has changed. The app saves it as an Android background job, so it can be a few minutes late.

- The 30 newest copies are kept; when a 31st is saved, the oldest is deleted. If saving fails (no folder chosen, the app can no longer write to the folder), Settings › Backup and new phone shows the error in red. The **Auto backups on this phone** line in Admin › Cloud backup shows the number of copies, their size and the folder.
- **Delete old copies:** tap that line, or go to Settings › Backup and new phone › **Restore an auto backup**, and tap the trash icon on the copy to delete.
- **Restore a copy:** Settings › Backup and new phone › **Restore an auto backup**.
- Before each cloud backup install (section 4), import or restore, the phone saves a copy in the app's own storage (the 3 latest are kept). If it was a mistake, restore that copy.

## 4. Cloud backup

Use it to prepare the bell programs on one phone and install them on other phones anywhere (a connection is needed). A cloud copy is a backup like **Export backup file**, but added sounds are uploaded one by one.

### Upload a backup to the cloud (the phone with the programs)

1. Go to **Admin › Cloud backup › Upload a backup to the cloud**.
2. Check the number of programs, bells, course schedules and added sounds, tap **Upload**.
3. Added sounds not yet in the cloud are uploaded first, with a percentage; tap **✕** to cancel. If the connection drops, upload again: sounds already uploaded are not sent again.
4. When done, the app shows **Uploaded at …**. The **Upload a backup to the cloud** line shows this phone's last upload.

- The cloud keeps the 7 latest copies. Uploading an 8th removes the oldest.
- Each added sound can be up to 95 MB. If one is larger, the app says so and uploads nothing; replace it with a smaller file and upload again.
- A cloud copy contains: bell programs, bells, course schedules, added sounds, the default mode and the list of actions that need a password. It does not contain: the PIN, the password, the auto-backup folder, this phone's own settings (language, text size, colours, speaker and channel, volume). Online library sounds are listed by name only.

### Download a backup from the cloud (the phone to set up)

1. First turn on **Daily auto backup** and choose a folder (Settings › Backup and new phone), so the phone can save its current data before installing.
2. Go to **Admin › Cloud backup › Download a backup from the cloud**. Each copy shows the date and time, the phone that uploaded it, and the number of programs, bells and added sounds.
3. Tap **Install** on the copy you want, then **Install**.
4. The app saves the current data, installs the chosen copy, then shows **Installed the copy of …**.
5. Sounds not on the phone: on Wi-Fi the app downloads them by itself; on mobile data it asks first. Until they are downloaded the "Today" screen shows **… sounds are not on this phone yet**; tap **Download now**. If a sound is still not downloaded at bell time, the app plays 1 bell strike instead.

This phone's own settings, the PIN, the password and the list of actions that need a password stay after installing.

### If you see

- **Installed the wrong copy:** Admin › **Auto backups on this phone**, restore the copy saved before the install.
- **"Could not reach the cloud"**, **"Could not load the list"**: check the connection and try again.
- **"This app build has a wrong cloud key"**: install the latest app (Settings › App updates), then upload again.
- **"No auto-backup folder is chosen…"**: you can still install, but there is no copy to go back to. Choose a folder first.

## 5. Remote control

A phone with the **Bell Remote** app can ring, stop, shift and change this phone's bells over the internet, and choose the Day 1 afternoon sitting and morning Doha. The bell phone needs internet to receive commands; without internet the bells still ring on time as before.

Go to **Admin › Remote control**:

- **Allow remote control:** on by default. When off, no phone can control this device and waiting commands are cancelled.
- **Device name:** the name shown in Bell Remote.
- **Create pairing code:** shows an 8-character code and a QR code, single use, expiring in 10 minutes. When a phone enters the code or scans the QR code, this device asks **Allow control of this device?**; tap **Allow**.
- **Paired phones:** tap **Remove** to remove one.

Each remote change is recorded in the **Bell history** as **Changed remotely**. How to use Bell Remote is in that app's own **Guide**.
