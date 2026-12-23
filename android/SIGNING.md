# স্থায়ী সাইনিং কী — আপনাকে যা করতে হবে

অ্যান্ড্রয়েড শুধু তখনই একটি APK-কে আগেরটার ওপর আপডেট হিসেবে বসায়, যখন দুটোই **একই কী** দিয়ে সই করা থাকে।
কী বা পাসওয়ার্ড রিপোজিটরিতে থাকে না। GitHub Actions সেগুলো GitHub Secrets থেকে নেয়।

> যতক্ষণ নিচের চারটি Secret বসানো না হচ্ছে, ততক্ষণ CI একটি **debug APK** বানায় (রানারের অস্থায়ী কী দিয়ে সই করা)।
> সেটি পরীক্ষার জন্য চলবে, কিন্তু পরের বিল্ড তার ওপর আপডেট হবে না। আনইনস্টল করে বসাতে হবে, আর তাতে লেখা মুছে যাবে।

## ধাপ ১ — কী বানান (একবারই)

নিজের কম্পিউটারে (JDK থাকলে `keytool` আছে; Android Studio-র সঙ্গেও আসে):

```bash
keytool -genkeypair -v \
  -keystore dinlipi-release.jks \
  -alias dinlipi \
  -keyalg RSA -keysize 4096 -validity 36500 \
  -storetype PKCS12
```

- একটি শক্ত পাসওয়ার্ড দিন। PKCS12-এ কীস্টোর ও কী-র পাসওয়ার্ড একই হয়।
- নাম/প্রতিষ্ঠানের প্রশ্নে যা খুশি লিখতে পারেন।

## ধাপ ২ — কী-টি নিরাপদে রাখুন

`dinlipi-release.jks` ফাইল আর পাসওয়ার্ড অন্তত দুই জায়গায় রাখুন (পাসওয়ার্ড ম্যানেজার + অফলাইন কপি)।
**এই ফাইল বা পাসওয়ার্ড হারালে আর কখনো আগের অ্যাপের ওপর আপডেট দেওয়া যাবে না।** রিপোজিটরিতে কমিট করবেন না (`.gitignore`-এ `*.jks` আছে)।

## ধাপ ৩ — base64 করুন

```bash
# Linux
base64 -w0 dinlipi-release.jks > dinlipi-release.jks.b64
# macOS
base64 -i dinlipi-release.jks | tr -d '\n' > dinlipi-release.jks.b64
# Windows PowerShell
[Convert]::ToBase64String([IO.File]::ReadAllBytes("dinlipi-release.jks")) | Set-Content -NoNewline dinlipi-release.jks.b64
```

## ধাপ ৪ — GitHub Secrets বসান

রিপোজিটরি → **Settings → Secrets and variables → Actions → New repository secret**। চারটি Secret:

| নাম | মান |
|---|---|
| `SIGNING_KEYSTORE_BASE64` | `dinlipi-release.jks.b64` ফাইলের পুরো লেখা |
| `SIGNING_STORE_PASSWORD` | কীস্টোরের পাসওয়ার্ড |
| `SIGNING_KEY_ALIAS` | `dinlipi` |
| `SIGNING_KEY_PASSWORD` | কী-র পাসওয়ার্ড (PKCS12-এ কীস্টোরের পাসওয়ার্ডই) |

এরপর `dinlipi-release.jks.b64` ফাইলটি মুছে ফেলুন।

## ধাপ ৫ — বিল্ড চালান

**Actions → Android → Run workflow** (ব্রাঞ্চ `android-native`), অথবা ব্রাঞ্চে নতুন পুশ।
এবার "Release APK (permanent key)" ধাপটি চলবে, আর আর্টিফ্যাক্ট `dinlipi-apk-<নম্বর>`-এ `app-release.apk` থাকবে।

## কীভাবে আপডেট কাজ করে

- `applicationId` সবসময় `com.themuhammad.dinlipi`।
- `versionCode` = GitHub Actions-এর রান নম্বর, তাই প্রতিটি বিল্ড আগেরটার চেয়ে বড়।
- একই কী + বড় `versionCode` ⇒ নতুন APK আগেরটার ওপর বসে, ডেটা থেকে যায়।

## যাচাই

```bash
# দুটি APK একই কী দিয়ে সই করা কি না (SHA-256 মিলতে হবে)
apksigner verify --print-certs app-release.apk
```
