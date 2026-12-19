# Vipassana Bell 1.3 User guide

## 1. Quick start

Do this once after installing the app. After that the bells ring at the set times by themselves, even when the screen is locked.

1. Open the app. On the **First setup** screen, tap **Allow** on each item until every item shows **Done**.
2. Tap **Test a bell in 2 minutes**, turn the screen off and put the phone down. After 2 minutes the bell will ring and the screen will light up. If it does not ring: see section 9.
3. Tap **Done**. The app opens the **"Today"** screen and the bells ring according to the **default mode** (the program that runs every day when there is no course).
4. If a course is coming up, schedule it in ☰ › **Course schedule** (section 4).

Before the first bell: plug in the charger and connect the speaker.

Image: the First setup screen.

- If an item was not allowed, do it again in **Settings › Troubleshooting**.
- Language (Tiếng Việt, English) and light or dark theme: change them at the bottom of the ☰ menu.
- Some actions may ask for the password, depending on how the phone is set up.

## 2. The "Today" screen

The main screen. It shows the bells for the day: the course bells if a course is running, otherwise the bells of the default mode. The next bell has a highlighted border and a **Next** line. When the day's bells are over, the **Next** line shows the first bell of tomorrow.

> **Changes on the "Today" screen apply to the current day only. From tomorrow the bells follow the original program again.**

- **Change a bell's time, name or sound:** tap the bell. With the name left empty the bell is named **Bell**. Tapping Back (or a notification) before saving asks **Stay**, **Don't save** or **Save**. If you opened the bell before 0:00 and tap Save after 0:00, the app asks: Save applies the change to today; the day before has passed, so it stays as it was.
  *Example: the evening sitting moves from 18:50 to 19:15 for the day. Tap the 18:50 bell, enter 1915, tap Save. Tomorrow the bell still rings at 18:50.*
- **Turn a bell off or on:** use the switch on the bell.
- **Copy or delete:** long-press the bell, choose **Copy** or **Delete**.
- **Add a bell:** tap **+**.
- **Keep the changes for the following days:** ⋮ › **Save this day to the original program**.
- **Undo the changes for the day:** ⋮ › **Restore this day from the original program**.
- **Learn how changing bells works:** ⋮ › **ⓘ About changing bells for the day**.
- **See the previous or next day** (multi-day programs): tap the arrows on each side of the title, tap **Back to the current day** to return. The bells still ring for the current day. Changing bells while viewing another day: in the default mode this changes the original program; in a running course it changes the running course only.
- **Pause the bells:** ⋮ › **Pause bells**, choose 1 hour, **Until the end of the day**, or **Pick a time…** and enter the time. When the time is over, the bells turn back on by themselves.
- **Resume the bells earlier:** tap **Resume** on the **Bells paused until …** line, or ⋮ › **Resume bells**, or the **Resume bells** button on the notification.
- **Run a course starting on the current day:** tap **Start a course** (section 4).

Image: the Today screen with the next bell.

Lines that can appear:

- **"Changed for this day"** (under the title): the current day differs from the original program.
- **"The phone is restricting the app. Bells may ring late or not at all."**: tap **Fix** (section 9).
- **Last day of a course:** shows after which bell the course ends and which program runs from tomorrow morning.
- **"… sounds are not on this phone yet"**: a bell uses a sound that is not on the phone (usually after a restore or a cloud backup install). Tap **Download now** (section 5, Online sound library). If a sound is still not downloaded at bell time, the app plays "1 bell strike" instead.

## 3. Bell programs

A bell program is a set of bell times, divided by day. It can be used in two ways:

- **Default mode:** rings every day when there is no course.
- **Use for courses:** rings only when placed in the Course schedule.

### Create a program

1. ☰ › **Bell programs** › **New program**.
2. Type a name, turn on the switches you need, tap **Create**.
   - **Use for courses:** rings only when placed in the Course schedule.
   - **Number days automatically:** the app numbers the days; a course starts from Day 0 (the arrival day). Turn it off to name each day yourself.
   - **Password protect:** every change to the program needs the password.
   - **Show time bar while ringing:** while the bell rings, a slider lets you skip forward or back.
3. Tap **+ Add bell**, type the time (1850 is 18:50), choose a sound, tap **Save**.

Image: the New program screen with 4 switches.

One-day program: tap **+ Add bell** to add more bells to that day. The program becomes a multi-day program only when you tap **Add day**.

**Other actions:** long-press a program in the list to set or remove the **default mode**, **Rename program**, **Copy program**, **Delete**, or open **Program options**.

*Example for a holiday schedule: copy Between courses, name the copy Holiday, change the times in the copy. On the holiday set Holiday as the default mode; afterwards set Between courses back.*

> **Note:** deleting a program deletes all its days and bells. If it was a mistake, tap **Undo** right after deleting; later they can only be recovered from a backup file (section 7).

### Multi-day programs

Each day has its own bells. As the default mode, the program runs Day 1, Day 2… to the end, then goes back to Day 1.

*Example: a 3-day program set as the default on a Tuesday: Tuesday is Day 1, Wednesday Day 2, Thursday Day 3, Friday back to Day 1.*

Open the program, then:

- **Add a day:** tap **Add day** at the end of the list, tap the new day to add bells.
- **Insert a day in the middle:** ⋮ on a day › **Insert day before** or **Insert day after**.
- **Add a note to a day:** ⋮ › **Add label**.
- **Name a day** (Number days automatically off): ⋮ › **Rename day**.
- **Copy bells to other days:** ⋮ on the model day › **Copy bells to…**, choose the days. The old bells of those days are all replaced.
- **The program is running the wrong day:** ⋮ on the right day › **Set as current day**.

Image: a list of 3 days.

- Deleting a day deletes its bells, and the following days are renumbered. If it was a mistake, tap **Undo** right away.
- Adding or deleting days does not make the current day jump to another day.

### Overlapping bells

A bell's real playing time includes **Ends at** and the length of the sound. If two bells on the same day overlap, the one that plays later cuts off the earlier one.

- Both bells have a red **⚠** next to their switch, on the program screen and on the "Today" screen. Tap it to read, for example: *Plays 04:55–05:10, overlaps Morning sitting (05:00) — the bell that plays later will cut off the earlier one.* A sound shorter than 1 minute shows only its start time. If a bell overlaps several bells, each one gets its own line.
- When you tap **Save** on a bell that overlaps another, the app asks, for example: *This bell plays 04:55–05:10 and overlaps Morning sitting (05:00). When two bells overlap, the bell that plays later will cut off the earlier one.* Tap **Change time** to go back and edit, **Save anyway** to keep it.
- Bell history says which bell cut it off: *Cut off by the 05:00 Morning sitting bell at 05:00*.
- The app also compares with the bells of the day before and the day after: a last sound that runs past 0:00 into the next morning's bell also gets the **⚠** mark, with *(day before)* or *(next day)* after the other bell's name.
- A bell that was turned off or deleted does not cut off the bell that is ringing.

### When the app does not allow it

- **Use for courses cannot be turned on:** the program is the default mode. Remove the default mode first.
- **The program cannot be deleted or stop being used for courses:** it is in the Course schedule. Remove that course from the schedule first.
- **The bell cannot be saved:** same minute as another bell on the same day.
- **No course, yet no bell rings:** no program is set as the default mode.

## 4. Course schedule

Schedule a course once. On the arrival day the app runs the course bells by itself; no need to tap Start. When the course is over, the app goes back to the default mode from the next morning.

### Add a course to the schedule

1. ☰ › **Course schedule** › **New course**.
2. Choose the course (only programs with **Use for courses** on).
3. Choose the **Arrival day** (Day 0). The app shows the start and end days.
4. Turn **Remind before the course starts** on or off (reminder at 20:00 the evening before), tap **Save**.

*Example: a 10-day course arriving on 03/02/2027 runs from 03/02 to 14/02 (Day 0 to Day 11). The app reminds you at 20:00 on 02/02. On the morning of 15/02 the app goes back to Between courses.*

Image: the New course screen.

### Start a course on the current day

On the **"Today"** screen, tap **Start a course**, choose the course, tap **Start course**. By default the current day is Day 0.

If the app is installed after the course has started (for example on Day 3): tap **Choose another day of the course** and choose the right day. The app works out the arrival day and runs from the next bell.

### While a course is running

- **Change current day:** the app runs the wrong day, for example the course is on Day 5 but the bells follow Day 4. Tap it and choose the right day.
- **Stop course:** ends the course early. The app goes back to the default mode from the next bell. Tapped by mistake: tap **Undo** right away.
- **Change the bells of the running course:** edit them on the "Today" screen (tap the arrows to go to later days). The running course uses its own copy: changes in **Bell programs** apply to later courses only. To bring them into the running course, tap **Apply to the running course** at the top of the program screen (copies the days from tomorrow on).

### Notes

- Tap a course to edit or delete it.
- Two courses can share only one day: the last day of the earlier course is the first day of the later course, and every bell of the earlier course (including the sound's length) must be over before the later course's first bell. On that day the "Today" screen shows two groups of bells, each with its course name: the earlier course rings until its last bell, the later course from its first bell. If they share 2 days or more, or the bells overlap, the app says so, so you can choose another date or edit the old course. If adding or deleting a day or changing a bell's time would make two courses overlap, the app does not save and says which course it overlaps.
- Arrival day in the past: the app shows which day of the course the current day is, then runs from the next bell. Bells already passed will not ring again.
- Finished courses go to **Past courses** and are removed after 6 months.
- Keep the phone on the charger for the whole course.

## 5. Advanced bell settings

Use these when a bell plays several sounds in a row, changes sound by day, or must end at an exact time.

To open: on the **Add bell** or **Edit bell** screen, tap **Open ▾** on the **Advanced settings** line.

**Sound type:** **One sound**, **By day** or **Combine several parts**.

**Play time:** the **Plays at ▾** box (the sound starts at the bell time) or **Ends at ▾** (the sound ends at the bell time; the app works out the start time). The time box next to it is the bell time: tap it to enter the numbers. The big time above is when the sound starts: with Plays at it is the same as this box, with Ends at it is earlier by exactly the length of the sound. Type the big time to move the whole bell; the gaps between parts stay the same.

### By day

Choose a sound for Day 1, Day 2… After 0:00 the app moves to the next sound (only if the bell rang that day). At the end of the list it goes back to the first sound. To choose the sound for the current day again: tap **Change**.

### Combine several parts

1. Choose **Combine several parts**.
2. Choose the sound for Part 1. Tap **+ Add part** to add Part 2, Part 3…
3. For each later part, choose **Right after the previous part**, **Plays at…** or **Ends at…**. If you choose a time, the app fills in the earliest time that does not overlap the previous part and the time box opens. To add a silence, enter a later time (1945 is 19:45), tap **Done**. A time earlier than that shows in red and cannot be saved.
4. Check each part's time in the **Play order for the day** box, tap **Save**.

*Example for an 18:00 group sitting bell: Part 1 is 9 bell strikes, playing at 17:50. Part 2 is a chanting, ending at 18:00. Between the two parts the app waits in silence.*

Image: a combined bell with 2 parts.

While ringing, the whole set counts as one sound: the time bar includes the silences, and skipping plays from exactly that point.

### Preview and add sounds

- **Preview:** tap **Preview this bell**. A combined bell previews exactly as it rings, silences included.
- **Add your own sound:** **Settings › Bell sounds › Add sound**. The app keeps a copy of the file, so the bell still rings if the original file is deleted. The first tap in the **Display name** box selects the whole name; type to replace it.
- The 4 built-in sounds (1, 3, 6, 9 bell strikes) cannot be renamed or deleted.

### Online sound library

**Settings › Bell sounds** is split into groups: **Bells** (the 4 built-in sounds), the 4 groups of the online library (**Morning Chantings**, **Dohas**, **Special Chantings**, **Group Sittings**) and **Added by you**.

1. Tap a group name to open it. The right side shows how many sounds are downloaded.
2. Tap **Download** on the sound you need. While downloading it shows a percentage; tap **✕** to cancel. If the connection drops, tap **Try again** and the app continues where it stopped.
3. Once downloaded, the sound works like any other: choose it in the sound box when adding or editing a bell.

- On mobile data the app asks before downloading. On Wi-Fi it does not ask.
- The sound box when adding or editing a bell only lists downloaded sounds. The list sits in a box about half the screen high; scroll it to choose. It opens scrolled to the selected sound.
- The line under the Bells group shows how many sounds are downloaded and their size. If the phone is full, delete sounds you do not use (trash icon) and download them again when needed.
- Without a connection the library list still shows as last loaded; only new downloads wait.

### Cannot save

- **Shown in red:** a later part overlaps the part before. Change the times until they no longer overlap.
- A part or a day has no sound chosen.

If a bell's sound is deleted or damaged, the app plays 1 bell strike instead.

## 6. Speakers and headphones

Choose which speaker the bell plays through: **Settings › Speakers and headphones**.

1. Connect a Bluetooth speaker, or plug in headphones or a speaker cable.
2. Check the **Bluetooth** line (**Wired headphones** when plugged in): the right side must show the speaker's name. **Not connected** means it is not connected.
3. **Mute phone speaker:**
   - **On:** the bell plays only through the connected headphones or speaker. If the connection is lost, it switches to the phone speaker so the bell is not missed.
   - Right under the switch there are 2 lines, each chosen from a drop-down box. They are only used when **Mute phone speaker** is on (when it is off they are dimmed).
   - **Headphone channel:** **Media channel** (default) plays like music: sound comes only from the headphones or Bluetooth speaker, and the phone speaker stays completely silent. **Alarm channel** plays like an alarm clock: it still rings with Do Not Disturb on, but some phones also ring on the phone speaker at the same time. When **Mute phone speaker** is off, the bell always plays on the phone speaker using the alarm channel.
   - **Wake Bluetooth speaker:** plays a short silence before the bell so the Bluetooth speaker is ready and the start is not lost. Default 1 second; if a speaker still loses the start, choose 2 seconds.
   - **Off:** the bell plays through the phone speaker; with headphones connected it plays through both.
4. Tap **Play 1 bell strike** to listen. Try each channel, listen to which speaker rings, then choose the channel that suits.
5. Set the **Bell volume** with the slider at the top of Settings. The bell rings at this level even when the phone is on silent.

Notes:

- The notification bar always shows the next bell and the speaker it will use.
- If the Bluetooth speaker is not connected at bell time, the bell rings on the phone speaker. **Bell history** records when the connection was lost.
- If the phone limits the volume below the one set: connect the headphones or speaker as at bell time, press the volume up key, choose OK on the high volume warning. **Troubleshooting** also reminds you of this.

## 7. Backup and restore

A backup file contains the bell programs, course schedule, added sounds and settings. It does not contain the password or the phone's permissions. Sounds from the online library are listed by name only, not copied into the file: after a restore, download the missing ones again (the "Today" screen has a **Download now** button).

> **Note:** importing a file or restoring replaces all the data on the phone. Before that, the app keeps a copy of the current data in **Restore an auto backup** (marked **Before a restore**); if it was a mistake, restore that copy.

Go to **Settings › Backup and restore**:

- **Daily backup:** turn on **Daily auto backup**, choose a folder. Every day after 0:00 the app saves a new copy only when the data has changed, keeping the 30 newest.
- **Save a file now:** **Export backup file**, choose where to save it.
- **Recover from an auto backup:** **Restore an auto backup**, tap **Restore** on a copy. To delete a copy you no longer need: tap the trash icon.
- **Recover from a file:** **Import from file**, choose the file, check the number of programs, bells and courses in it, tap **Import**.

### Move to a new phone

1. Old phone: **Export backup file**, send the file to the new phone (Zalo, email).
2. New phone: install Vipassana Bell, go to **Backup and restore** › **Import from file**.
3. Go through the items in **Troubleshooting** again (the phone's permissions do not come with the file).

### If you see

- **File from a newer version of the app:** update the app, then import again.
- **Cannot write to the backup folder:** choose the folder again on the **Backup folder** line.

## 8. Screen pinning

Keeps the phone on Vipassana Bell while it stays in the meditation hall or office, so nobody opens another app or turns the bells off by mistake. The bells ring as usual.

1. **Settings › Screen pinning** › **Open screen pinning settings**.
2. Turn on **Screen pinning** in the phone settings, go back to the app.
3. Open recent apps (swipe up from the bottom and hold, or tap the square button).
4. Long-press the Vipassana Bell icon and choose **Pin**.

**Unpin:** touch and hold **Back** (3-button phones: hold **Back** and **Recents** together), then enter the phone's unlock code.

- The Screen pinning item may have a slightly different name depending on the phone brand.
- The **Screen pinning** line in the app's Settings shows whether the phone has this feature on or off.

## 9. When the bell does not ring

A bell that rings late or not at all is usually because the phone restricts the app to save battery. The app checks every day; if there is a problem, the top of the "Today" screen shows a warning with a **Fix** button.

### Fix

1. Tap **Fix**, or go to **Settings › Troubleshooting**.
2. Go through each item until every item shows **Done**. Xiaomi, Oppo, Vivo, Huawei and Samsung phones have extra items: tap **Open settings** and turn on exactly the item named.
3. Tap **Test a bell in 2 minutes**, turn the screen off, put the phone down. After 2 minutes the bell will ring and the screen will light up.

Image: the Troubleshooting screen.

### Find the cause

**Settings › Bell history** records each bell of the last 30 days: **Rang**, **Missed**, **Stopped**, **Failed** or **Off**, with the speaker it played through.

*Example: the 4:00 bell shows Missed, with a line saying the phone came back on at 4:12: the battery ran out. Charge the phone overnight and do Test a bell in 2 minutes again.*

### Check before the arrival day

**Troubleshooting** › **Quick test of one day**: the app plays every bell of one day in turn, 5 seconds each, in the right order and through the right speaker.

### More checks

- The phone must use automatic time. If the phone's time is off, the bells are off too.
- If the phone uses **Do Not Disturb**, allow **Ring during Do Not Disturb**.
- If the battery is below 30% and not charging, the app will remind you at 20:00.

## 10. App updates

The app checks for a new version once a day. It never downloads by itself: when there is a new version, the **Settings › App updates** line has a red dot and says **New version … · Update**.

1. Tap **App updates**. The screen shows the current version, the new version, its size and notes.
2. Tap **Download and install**. While downloading it shows a percentage; tap **✕** to cancel.
3. When the download finishes, Android opens its installer: tap **Update** (or **Install**). If a bell is coming up (within 10 minutes) or is ringing, the app asks first, because the app stops for a few seconds while installing: better install after the bell.

Your data in the app (programs, bells, schedule, sounds, settings) stays when you update.

### The first update

- The app asks **Allow installing updates**: tap **Open settings**, turn on **Allow from this source**, then come back to the app. The app opens the installer right away.
- If **Play Protect** asks about an unknown app, choose **Install anyway** (the button name differs a little by phone).

### If you see

- **To check right now:** open **App updates**, tap **Check again**.
- **"Could not check"**, **"Could not download"**: check the connection and tap again.
- **"The downloaded file did not match"**: the file was damaged while downloading and the app discarded it. Tap **Download and install** again.
- Test versions only offer newer test versions; official versions only offer newer official versions.
