# Morning Gate

A personal Android home screen that opens the day with a reading, one action and a quiz, then runs a bodyweight workout, daily reminders and a night lock.

## Install

1. On the phone, open the repo's **Releases** page and download `MorningGate.apk` from the latest build.
2. Allow installing from your browser when Android asks, then install.
3. Open Morning Gate, go to **Settings** and work through the Redmi / MIUI setup section.
4. Press the home button and choose **Morning Gate** as the home app (or use *Set as home screen*).

New builds install over the old one and keep your progress.

## What's in it

- **Wake alarm** over the lock screen. Stops only when you tap "I'm up".
- **Gate**: a daily reading (28 in rotation), one action, and a quiz you must pass. From day two it adds a spaced-review question.
- **Workouts**, no equipment: Mon push, Tue easy run, Wed legs, Thu back and core, Fri full-body circuit, Sat run intervals, Sun mobility. Reps rise weekly. Vibrates at every change.
- **Reminders** with distinct vibrations: workout, meals, water, deep work, wind-down, lights out.
- **Night lock** from lights-out to the alarm: calls only, plus a 5-second hold for a 5-minute pass (counted).
- **Plan** checklist and a 3-question nightly **journal**.

## Escape hatch

Settings > Choose home screen app lets you switch back to the normal launcher at any time.

## Changing content

Readings live in `app/src/main/assets/readings.json`. Workouts live in `Workouts.java`. Push to `main` and GitHub builds a new APK.
