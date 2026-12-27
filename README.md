# OMR Grader (Android)

Offline app for grading multiple-choice tests from printed answer sheets.
Kotlin, Jetpack Compose, Room, CameraX, OpenCV.

## Open it
1. Android Studio Koala (2024.1.1) or newer.
2. File > Open > select this `OMRGrader` folder. Let Gradle sync (first sync downloads
   dependencies, including OpenCV, so it needs internet and takes a few minutes).
3. Plug in a phone (USB debugging on) or start an emulator, then press Run.
   Use a real phone to test scanning; emulator cameras cannot photograph paper.

## Use it
1. Roster: add students by hand or import a CSV (Student ID, Student code, Student name, Section,
   and an optional Class = subject/course; several subjects separated by `;`).
   Use "Group by" to view the roster by Section or by Class.
2. Exams > New exam: title, year level, section, questions, choices, sets, print options.
3. Exam > Answer sheet (PDF): share/print at 100% scale on A4 (never "fit to page").
4. Exam > Answer keys: set the correct answers for each set.
5. Scan: pick the exam, fit the four black corner markers in the frame, tap Capture.
   The ID is matched to the roster; fix any blank/double-marked answers; Accept.
6. Results and Stats tabs show scores, distribution, hardest questions, section comparison.

## Question bank, TOS and exam papers
1. Bank tab > Import (upload icon) > Download template. Fill in Class, Topic, Difficulty
   (Easy/Moderate/Difficult), Question, choices A-E, Answer. The Answer letter becomes the answer key.
2. Bank tab > table icon > New TOS. Enter total items and the Easy/Moderate/Difficult split
   (default 30/50/20, or tap "Equal thirds"). Add chapters with contact hours (or "Load from bank"),
   tap Auto-calculate, then adjust any cell. Each cell shows how many questions the bank has.
3. Download TOS (PDF), or Create exam from this TOS. If a cell is short, the app asks what to do.
4. The new exam gets Sets A-D (shuffled order), a key per set, and on its page:
   Question paper (PDF), Answer key (PDF), and the answer sheet to scan.
5. Stats > Analysis: difficulty and discrimination per question, Cronbach's alpha, SEM, CSV export.

## Theme
Exams screen > sun/moon button in the top bar: System, Light, or Dark. The choice is remembered.

## Scanning guide
The frame on the camera screen turns red when all four corner markers are inside it and fill it.
That is the cue to tap Capture. White means keep adjusting.

## Previewing a question paper
Exam page > Question paper (preview and download). See each page as it will print, edit or replace
questions (changes apply to every set), reshuffle a set, then download the PDF.

## Tips for reliable scans
- Good, even light; lay the sheet flat on a darker surface; avoid shadows across the markers.
- Students fill bubbles fully with a black pen or dark 2B pencil.
- All four corner markers must be fully visible and undamaged.

## Project map
- template/  sheet geometry (SheetSpec), template builder, PDF generator
- scan/      OpenCV scanner: markers -> perspective fix -> read bubbles
- data/      Room database, CSV parsing, stats and grading helpers
- ui/        Compose screens and navigation
