# Khmer AI Video Editor Pro — Android project

គម្រោង Android ថ្មីដាច់ដោយឡែក។ មិនកែប្រែ ឬភ្ជាប់ទៅ repository/Render របស់កម្មវិធីចាស់ទេ។

## អ្វីដែលមានក្នុងកំណែ Source បច្ចុប្បន្ន
- Native Android app (Kotlin), dark UI និងប៊ូតុងពណ៌ cyan
- ជ្រើសរើសវីដេអូពីទូរសព្ទតាម Android document picker
- កំណត់ចំណងជើងរឿង និងអត្ថបទខ្មែរដោយដៃ
- កំណត់ជម្រើសបិទព្រិល/ជំនួសអក្សរ
- កំណត់ភាសា សំឡេង ល្បឿន Export និង SRT
- កំណត់ Backend HTTPS URL និងពិនិត្យ `GET /health`

## មុខងារដែលមិនទាន់មាន
OCR លើវីដេអូទាំងមូល, ការតាមដានអក្សរតាមចលនា, ការលុបអក្សរដើម (inpainting), បកប្រែដោយ AI, Khmer text-to-speech, ការបង្កើត subtitle និង MP4 rendering មិនទាន់ត្រូវបានអនុវត្តទេ។ ប៊ូតុងចាប់ផ្តើមមិនទាន់បកប្រែវីដេអូពិតឡើយ។ ការពិនិត្យ `/health` គ្រាន់តែពិនិត្យថា backend ឆ្លើយតបឬអត់ មិនមែនជាការបញ្ជាក់ថា pipeline ដំណើរការរួចទេ។

## API contract សម្រាប់ backend ជំហានបន្ទាប់
- `GET /health` → JSON ស្ថានភាពសេវាកម្ម
- `POST /v1/jobs` → ទទួលវីដេអូ និងជម្រើសការងារ; ត្រឡប់ `job_id`
- `GET /v1/jobs/{job_id}` → ស្ថានភាព/ភាគរយដំណើរការ
- `GET /v1/jobs/{job_id}/download` → ទាញយក MP4 លទ្ធផល
- `GET /v1/jobs/{job_id}/subtitles.srt` → ទាញយក SRT

Backend ត្រូវប្រើ worker queue និង storage សម្រាប់វីដេអូវែង។ កុំដាក់ API keys ក្នុង APK; រក្សាទុកនៅ server environment variables។ OCR/translation/TTS providers អាចមានដែនកំណត់ភាសា ទំហំឯកសារ និងតម្លៃប្រើប្រាស់។

## Build APK
GitHub Actions workflow មាននៅ `.github/workflows/android-apk.yml`។ បន្ទាប់ពីដាក់ source ទៅ repository ថ្មី `Khmer-AI-Video-Editor-Pro`, បើក Actions → Build Android APK → Run workflow។ Artifact នឹងមានឈ្មោះ `Khmer-AI-Video-Editor-Pro-debug-apk`។

Build requirement: JDK 17, Android SDK 35, Gradle 8.9.
Package: `com.khmerai.videoeditor`
Minimum Android: 8.0 (API 26)

## ស្ថានភាព
នេះជាកំណែ source សម្រាប់បន្តអភិវឌ្ឍ មិនមែន APK ដែលបាន build/test រួចទេ។ មិនត្រូវចាត់ទុកថាជាកម្មវិធី AI បកប្រែពេញលេញឡើយ។
