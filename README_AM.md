# SAMI AI CONTENT STUDIO — Step 1

ይህ የመጀመሪያ ደረጃ ፕሮጀክት ነው። የሚሰሩት:
- Gemini API Key በAndroid Keystore በመጠቀም ማመስጠር
- Gemini ጋር የሚያገናኝ የAI Chat
- መልስ በSSE ክፍል ክፍል ማሳየት
- የውይይት ታሪክን በስልክ SQLite ላይ ማስቀመጥ
- አማርኛ / English UI መቀየር

## የሚያስፈልጉ
- Android SDK 35
- JDK 17
- Gradle 8.11.1 ወይም ከዚያ በላይ ተስማሚ Gradle wrapper
- Android build environment (በCloud CI ሊሰራ ይችላል)

## Gemini API Key
1. https://aistudio.google.com/app/apikey ይክፈቱ።
2. API key ይፍጠሩ።
3. በApp Settings ውስጥ ይለጥፉና Save ይጫኑ።
4. በChat ውስጥ ይሞክሩ።

## በስልክ ብቻ APK ለመገንባት
ይህ ZIP የsource project ነው፤ APK አይደለም። ስልክ ላይ የsource files መክፈት ብቻ APK አይፈጥርም። በዚህ ZIP ውስጥ `.github/workflows/android.yml` የCloud Build workflow አለ። GitHub ላይ repository ፍጠሩ፣ ZIP ን ከፍተው ሁሉንም files ወደ repository ያስገቡና `main` branch ላይ push ያድርጉ። GitHub ውስጥ Actions > Build Android APK ይክፈቱ። Build ሲጨርስ workflow run ውስጥ Artifacts ክፍል ላይ `SAMI-AI-CONTENT-STUDIO-debug` ያውርዱ፤ ZIP ን ከፍተው `app-debug.apk` ይጫኑ።

## አስፈላጊ የደህንነት ማስታወሻ
Android Keystore ቁልፉን በስልኩ ላይ በተመሰጠረ መልኩ ያስቀምጣል። ሆኖም API key በclient-only app ውስጥ ስለሚጠቀም 100% ሊሰወር አይችልም። ይህን App ለግል አጠቃቀም ብቻ ያድርጉ፤ key አታጋሩ።

## የነፃ አጠቃቀም ገደብ
Gemini free tier ሞዴል፣ አገር፣ አካውንት እና ጊዜ መሰረት ሊለያይ ይችላል። ነፃ API ሁልጊዜ ይገኛል ብለን ዋስትና አንሰጥም።

## ማስታወሻ
ይህ Step 1 የመጀመሪያ source implementation ነው። በስልክህ ላይ ሳይፈተን የተረጋገጠ APK ነው ብለን አንገልጽም።
