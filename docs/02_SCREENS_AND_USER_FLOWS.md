# Screens and User Flows

## Main navigation
Bottom navigation: Home, Explore, My Activity, Profile. Resume AI, Career Assistant, and Mock Interview are prominent actions from Home.

## Screen inventory
### Entry/auth
1 Splash, 2 Onboarding, 3 Welcome/Login, 4 Register, 5 Forgot Password, 6 Profile Setup.

### Home/explore
7 Dashboard, 8 Notifications, 9 Job List, 10 Search/Filters, 11 Job Details, 12 Saved Jobs.

### Activity
13 Application Tracker, 14 Add Application, 15 Edit Application, 16 Reminder Details.

### Resume
17 Resume Upload, 18 Analysis Loading, 19 Analysis Result, 20 Analysis History, 21 Delete Confirmation.

### AI/interview
22 Career Chat, 23 Interview Setup, 24 Interview Question, 25 Answer Entry, 26 Evaluation, 27 Interview History.

### Profile/settings
28 Profile, 29 Edit Profile, 30 Skills, 31 Settings, 32 Privacy/Data Controls, 33 Help/About.

This is the long-term inventory. Build only the screens required for each milestone.

## Journey: first-time user
Splash → onboarding → register → authenticate → profile setup → dashboard.
Allow optional profile fields to be skipped.

## Journey: job tracking
Explore → search/filter → detail → save or open verified external apply URL → manually mark tracker status.
Opening an external URL does not mean the app submitted an application.

## Journey: resume analysis
Home → upload PDF → processing → result → review suggestions.
Handle invalid, oversized, password-protected, scanned/image-only PDF, network failure, AI quota, and invalid model response. Never fabricate a result.

## Journey: mock interview
Select role/difficulty → receive questions → type answers → submit → review feedback.
Voice/video is out of MVP scope.

## Journey: privacy
Profile → Settings → Privacy → delete resume/account. Do not claim deletion works until implemented and tested.
