# Khushir Ghar — Android GitHub Project

এই project GitHub-এ upload করলে GitHub Actions একটি debug APK তৈরি করবে।

## এই ZIP-এ যা প্রস্তুত আছে
- Khushir Ghar homepage
- `srt/` — কাজ করা local SRT generator (স্ক্রিপ্ট থেকে আনুমানিক timestamp)
- `video-maker/` — তোমার আগে থেকে চালু থাকা online Motion Video Maker-এ যাওয়ার bridge page
- Android app source + GitHub Actions APK workflow

## গুরুত্বপূর্ণ সীমাবদ্ধতা
- Motion Video Maker-এর live page এখানে চালু URL হিসেবে যুক্ত: `https://rechargeonlyin-maker.github.io/video-maker/`। এর পূর্ণ source code ZIP-এ অন্তর্ভুক্ত নয়; তাই ভিডিও মেকার ব্যবহার করতে ইন্টারনেট লাগবে।
- SRT tool এই project-এ localভাবে কাজ করে। এটি script lines থেকে সমান সময়ের cue বানায়; অডিও শুনে স্বয়ংক্রিয় speech recognition/timestamp করে না।
- Google Flow shortcut Chrome/বাহ্যিক browser-এ খোলে, যাতে Google account sign-in নিরাপদ browser surface-এ হয়।
- এই ZIP-এর APK workflow build configuration; এই পরিবেশে APK build চালিয়ে পরীক্ষা করা হয়নি।

## GitHub-এ upload
1. GitHub-এ repository খুলুন বা নতুন repository তৈরি করুন।
2. ZIP extract করুন।
3. Extract করা project-এর ভেতরের সব file/folder repository root-এ upload করুন (ZIP-টি শুধু ZIP হিসেবে upload করবেন না)।
4. Commit changes করুন।
5. Repository → Actions খুলুন এবং workflow সফল হওয়া পর্যন্ত অপেক্ষা করুন।
6. সফল workflow run খুলে Artifacts থেকে `Khushir-Ghar-debug-APK` download করুন।
7. ZIP extract করে `app-debug.apk` ইনস্টল করুন।

## Web version
এই Android project তোমার GitHub Pages website-কে replace করে না। Website আগের মতোই আলাদা করে browser-এ চলবে।


## নতুন লোগো
- `app/src/main/assets/site/assets/khushir-ghar-logo.jpg` — ওয়েবসাইটের হেডার লোগো
- `app/src/main/assets/site/assets/favicon.png` — ব্রাউজার ফেভিকন
- `app/src/main/res/mipmap-*` — Android অ্যাপ আইকন

## GitHub-এ জরুরি ফোল্ডার
`build-apk.yml` ফাইলটি অবশ্যই `.github/workflows/build-apk.yml` পথেই থাকতে হবে। এই ZIP-এ ফাইলটি সঠিক জায়গায় রাখা আছে।
