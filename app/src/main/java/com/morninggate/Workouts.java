package com.morninggate;

import java.time.DayOfWeek;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

/** Bodyweight-only weekly rotation. No pull-up bar, no dip station. */
final class Workouts {

    static final class Step {
        final String name, cue;
        final int reps, secs;
        final boolean rest;

        Step(String name, String cue, int reps, int secs, boolean rest) {
            this.name = name;
            this.cue = cue;
            this.reps = reps;
            this.secs = secs;
            this.rest = rest;
        }
    }

    static final class Plan {
        String name = "";
        String summary = "";
        final List<Step> steps = new ArrayList<>();
    }

    private Workouts() {}

    static Step reps(String n, int r, String cue) { return new Step(n, cue, r, 0, false); }
    static Step time(String n, int s, String cue) { return new Step(n, cue, 0, s, false); }
    static Step rest(int s) { return new Step("Rest", "Breathe. Shake it out. Sip water.", 0, s, true); }

    /** Weeks since the user started, capped, used to add reps slowly. */
    static int week(Store st) {
        long w = (LocalDate.now().toEpochDay() - st.startDay()) / 7;
        return (int) Math.max(0, Math.min(8, w));
    }

    static Plan today(Store st) {
        return forDay(LocalDate.now().getDayOfWeek(), week(st));
    }

    static Plan forDay(DayOfWeek d, int w) {
        Plan p = new Plan();
        switch (d) {
            case MONDAY: push(p, w); break;
            case TUESDAY: easyRun(p, w); break;
            case WEDNESDAY: legs(p, w); break;
            case THURSDAY: backCore(p, w); break;
            case FRIDAY: circuit(p, w); break;
            case SATURDAY: intervals(p, w); break;
            default: mobility(p); break;
        }
        return p;
    }

    private static void warm(Plan p) {
        p.steps.add(time("Jumping jacks", 45, "Light and quick. Get the blood moving."));
        p.steps.add(time("Arm circles", 30, "Forward 15 seconds, then backward."));
        p.steps.add(time("Hip circles", 30, "Hands on hips. Big slow circles both ways."));
        p.steps.add(reps("Bodyweight squats", 10, "Slow and controlled, full depth."));
        p.steps.add(rest(20));
    }

    private static void push(Plan p, int w) {
        p.name = "Push day";
        p.summary = "Chest, shoulders, triceps. Warm-up, then 3 rounds, then a plank.";
        warm(p);
        for (int r = 0; r < 3; r++) {
            p.steps.add(reps("Pushups", 8 + w, "Body in one straight line. Chest close to the floor. Knees down if form breaks."));
            p.steps.add(rest(45));
            p.steps.add(reps("Wide pushups", 8 + w, "Hands wider than shoulders. Slow on the way down."));
            p.steps.add(rest(45));
            p.steps.add(reps("Diamond pushups", 5 + w, "Hands together under your chest. Elbows back, not out."));
            p.steps.add(rest(45));
            p.steps.add(reps("Pike pushups", 6 + w, "Hips high like an upside-down V. Lower your head toward the floor."));
            p.steps.add(rest(45));
            p.steps.add(reps("Floor tricep dips", 10 + w, "Sit, hands behind you, fingers forward. Lift hips, bend and straighten your elbows."));
            p.steps.add(rest(r < 2 ? 90 : 30));
        }
        p.steps.add(time("Plank", 30 + 5 * w, "Elbows under shoulders. Squeeze glutes and stomach. Don't let hips sag."));
    }

    private static void easyRun(Plan p, int w) {
        p.name = "Easy run";
        p.summary = "Conversational-pace jog. Keep the screen on and the phone in your pocket: it buzzes at each change.";
        int jog = 15 + 2 * Math.min(w, 7);
        p.steps.add(time("Brisk walk", 300, "Warm up. Swing your arms, breathe through your nose."));
        p.steps.add(time("Easy jog (first half)", jog * 30, "Slow enough that you could talk in full sentences."));
        p.steps.add(time("Easy jog (second half)", jog * 30, "Halfway. Same easy pace. Relax your shoulders."));
        p.steps.add(time("Walk", 300, "Cool down. Let your heart rate settle."));
        stretches(p);
    }

    private static void intervals(Plan p, int w) {
        p.name = "Run intervals";
        p.summary = "Fast minutes and easy minutes. It buzzes at every switch.";
        int n = 6 + Math.min(w, 4);
        p.steps.add(time("Brisk walk", 300, "Warm up properly. Intervals on cold legs cause injuries."));
        p.steps.add(time("Easy jog", 180, "Ease into running."));
        for (int i = 0; i < n; i++) {
            p.steps.add(time("Fast run " + (i + 1) + " of " + n, 60, "Hard but controlled, about 8 out of 10 effort."));
            p.steps.add(time("Easy jog", 120, "Recover. Keep moving, even if slowly."));
        }
        p.steps.add(time("Walk", 300, "Cool down."));
        stretches(p);
    }

    private static void stretches(Plan p) {
        p.steps.add(time("Calf stretch, left", 30, "Hands on a wall, back leg straight, heel down."));
        p.steps.add(time("Calf stretch, right", 30, "Same on the other side."));
        p.steps.add(time("Quad stretch, left", 30, "Hold your foot behind you, knees together."));
        p.steps.add(time("Quad stretch, right", 30, "Other side."));
        p.steps.add(time("Hamstring stretch", 40, "Leg up on a step, hinge forward from the hips with a flat back."));
    }

    private static void legs(Plan p, int w) {
        p.name = "Leg day";
        p.summary = "Quads, glutes, calves. Warm-up, 3 rounds, then a wall sit.";
        warm(p);
        for (int r = 0; r < 3; r++) {
            p.steps.add(reps("Squats", 15 + 2 * w, "Feet shoulder-width, chest up, sit back like there's a chair."));
            p.steps.add(rest(40));
            p.steps.add(reps("Reverse lunges, each leg", 10 + w, "Step back, back knee just above the floor. Alternate legs."));
            p.steps.add(rest(40));
            p.steps.add(reps("Glute bridges", 15 + 2 * w, "Lie on your back, drive hips up, squeeze at the top for a second."));
            p.steps.add(rest(40));
            p.steps.add(reps("Calf raises", 20 + 2 * w, "On a step edge if you have one. Full stretch at the bottom."));
            p.steps.add(rest(40));
            p.steps.add(reps("Jump squats", 8 + w, "Explode up, land softly with bent knees."));
            p.steps.add(rest(r < 2 ? 90 : 30));
        }
        p.steps.add(time("Wall sit", 30 + 5 * w, "Back flat on the wall, thighs parallel to the floor."));
    }

    private static void backCore(Plan p, int w) {
        p.name = "Back and core";
        p.summary = "No bar needed: floor back work plus core. Warm-up, then 3 rounds.";
        warm(p);
        for (int r = 0; r < 3; r++) {
            p.steps.add(time("Superman hold", 20 + 3 * w, "Face down. Lift arms, chest and legs off the floor. Squeeze your back."));
            p.steps.add(rest(30));
            p.steps.add(reps("Prone Y-T-W raises", 8 + w, "Face down. Raise arms in a Y, then a T, then a W. That's one rep."));
            p.steps.add(rest(30));
            p.steps.add(reps("Reverse snow angels", 10 + w, "Face down, arms hovering. Sweep from your hips to overhead and back."));
            p.steps.add(rest(30));
            p.steps.add(reps("Russian twists", 20 + 2 * w, "Lean back, feet up if you can. Touch the floor each side. Count both sides."));
            p.steps.add(rest(30));
            p.steps.add(reps("Lying leg raises", 10 + w, "Lower back pressed into the floor. Slow on the way down."));
            p.steps.add(rest(30));
            p.steps.add(time("Side plank, left", 20 + 3 * w, "Elbow under shoulder, body in a straight line."));
            p.steps.add(time("Side plank, right", 20 + 3 * w, "Other side."));
            p.steps.add(rest(r < 2 ? 90 : 20));
        }
    }

    private static void circuit(Plan p, int w) {
        p.name = "Full-body circuit";
        p.summary = "40 seconds on, 20 off. 4 rounds. Go as hard as you can with good form.";
        warm(p);
        String[][] ex = {
                {"Burpees", "Chest to floor, jump at the top. Step instead of jump if you need to."},
                {"Mountain climbers", "Plank position, drive knees to chest fast."},
                {"Pushups", "Quality over speed."},
                {"Squats", "Full depth, steady rhythm."},
                {"Russian twists", "Twist from your ribs, not just your arms."},
                {"High knees", "Run in place, knees to hip height."}
        };
        int work = 40, off = 20;
        for (int r = 0; r < 4; r++) {
            for (int i = 0; i < ex.length; i++) {
                p.steps.add(time(ex[i][0], work, "Round " + (r + 1) + " of 4. " + ex[i][1]));
                if (i < ex.length - 1) p.steps.add(rest(off));
            }
            if (r < 3) p.steps.add(rest(90));
        }
    }

    private static void mobility(Plan p) {
        p.name = "Mobility and rest";
        p.summary = "Easy stretching. Also take a 20+ minute walk sometime today.";
        String[][] m = {
                {"Cat-cow", "On hands and knees. Round your back, then arch it, slowly."},
                {"World's greatest stretch, left", "Lunge, hand down inside the front foot, rotate your chest up."},
                {"World's greatest stretch, right", "Other side."},
                {"Hip flexor stretch, left", "Kneeling lunge, push hips forward gently."},
                {"Hip flexor stretch, right", "Other side."},
                {"Hamstring stretch", "Seated, legs straight, reach for your toes with a flat back."},
                {"Thoracic rotations", "On hands and knees, hand behind head, rotate your elbow to the ceiling. Switch halfway."},
                {"Deep squat hold", "Sit in the bottom of a squat, heels down, elbows pushing knees out."},
                {"Child's pose", "Knees wide, arms forward, breathe slowly into your back."},
                {"Neck rolls", "Slow half-circles, ear to shoulder, chin to chest."}
        };
        for (String[] s : m) p.steps.add(time(s[0], 45, s[1]));
    }
}
