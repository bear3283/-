# 🚀 Musicon 릴리즈 준비 체크리스트

**버전:** 1.5.0 (versionCode: 5)
**검사 일자:** 2025-12-11
**Google Play 제출 대상**

---

## 📊 전체 요약

| 영역 | 상태 | 심각도 |
|-----|------|--------|
| 서명 설정 | 🔴 필수 수정 | CRITICAL |
| Debug 로그 | 🔴 필수 수정 | CRITICAL |
| 보안 (keystore) | 🔴 필수 수정 | CRITICAL |
| Google Play 정책 | ✅ 통과 | - |
| 빌드 구성 | ⚠️ 개선 권장 | MEDIUM |
| 코드 품질 | ✅ 양호 | - |
| 데이터베이스 | ✅ 양호 | - |

---

## 🔴 필수 수정 사항 (CRITICAL)

### 1. 서명 설정 추가 ⚠️ 최우선

**문제:**
- keystore 파일(`musiconkey.jks`, `안드로이드앱키.jks`)은 존재
- `keystore.properties` 파일도 존재
- 하지만 `build.gradle.kts`에 서명 설정이 없어 release 빌드가 서명되지 않음

**해결 방법:**

`app/build.gradle.kts`에 다음 추가:

```kotlin
android {
    namespace = "com.musicon"
    compileSdk = 35

    // 서명 설정 로드
    val keystorePropertiesFile = rootProject.file("keystore.properties")
    val keystoreProperties = Properties()
    if (keystorePropertiesFile.exists()) {
        keystoreProperties.load(FileInputStream(keystorePropertiesFile))
    }

    signingConfigs {
        create("release") {
            storeFile = file(keystoreProperties["storeFile"] as String)
            storePassword = keystoreProperties["storePassword"] as String
            keyAlias = keystoreProperties["keyAlias"] as String
            keyPassword = keystoreProperties["keyPassword"] as String
        }
    }

    buildTypes {
        release {
            isMinifyEnabled = true
            signingConfig = signingConfigs.getByName("release")  // ✅ 추가
            proguardFiles(
                getDefaultProguardFile("proguard-android-optimize.txt"),
                "proguard-rules.pro"
            )
        }
    }
}
```

**파일 최상단에 import 추가:**
```kotlin
import java.util.Properties
import java.io.FileInputStream
```

---

### 2. Debug 로그 제거

#### A. DatabaseModule.kt (10개 로그 문)

**위치:** `app/src/main/java/com/musicon/di/DatabaseModule.kt`

**제거할 로그:**
- Line 47: `android.util.Log.d("MusiconDatabase", "Database created - populating dummy data")`
- Line 52: `android.util.Log.d("MusiconDatabase", "Dummy data populated successfully")`
- Line 54: `android.util.Log.e("MusiconDatabase", "Error populating dummy data", e)`
- Line 83: `android.util.Log.d("MusiconDatabase", "Starting dummy data population")`
- Line 96: `android.util.Log.d("MusiconDatabase", "Creating dummy songs...")`
- Line 391: `android.util.Log.d("MusiconDatabase", "Inserting songs into database...")`
- Line 397: `android.util.Log.d("MusiconDatabase", "5 songs inserted successfully")`
- Line 528: `android.util.Log.d("MusiconDatabase", "Inserting setlists into database...")`
- Line 532: `android.util.Log.d("MusiconDatabase", "3 setlists inserted successfully")`
- Line 535: `android.util.Log.d("MusiconDatabase", "Dummy data population completed")`

**방법 1: 완전 제거 (권장)**
```kotlin
// 모든 android.util.Log 문을 삭제
```

**방법 2: 조건부 유지 (디버그 빌드에서만)**
```kotlin
if (BuildConfig.DEBUG) {
    android.util.Log.d("MusiconDatabase", "...")
}
```

#### B. AddEditSetlistScreen.kt (12개 println 문)

**위치:** `app/src/main/java/com/musicon/ui/screens/setlist/AddEditSetlistScreen.kt`

**제거할 println:**
- Line 505-507: ModalBottomSheet 디버그 로그
- Line 512: ModalBottomSheet dismiss 로그
- Line 538-541: 추가 버튼 클릭 디버그 로그
- Line 643, 645, 648, 651: 곡 선택 디버그 로그

**방법:**
```kotlin
// 모든 println("DEBUG: ...") 문을 삭제
```

---

### 3. 보안 취약점 수정

**문제:**
- `.gitignore` 파일에서 `*.jks`와 `*.keystore`가 주석 처리됨
- keystore 파일이 Git에 커밋되어 있음 (보안 위험!)

**해결 방법:**

#### A. `.gitignore` 수정

```gitignore
# Keystore files
*.jks
*.keystore
keystore.properties  # ✅ 추가
```

#### B. Git 히스토리에서 keystore 제거

```bash
# ⚠️ 주의: 민감한 작업, 백업 후 진행

# Git 히스토리에서 keystore 파일 제거
git filter-branch --force --index-filter \
  "git rm --cached --ignore-unmatch musiconkey.jks 안드로이드앱키.jks keystore.properties" \
  --prune-empty --tag-name-filter cat -- --all

# 또는 BFG Repo-Cleaner 사용 (권장)
# https://rtyley.github.io/bfg-repo-cleaner/
```

#### C. 새 keystore 생성 (권장)

이전 keystore가 이미 노출되었으므로 새로 생성하는 것이 안전:

```bash
keytool -genkey -v -keystore musicon-release.jks \
  -alias musicon-key -keyalg RSA -keysize 2048 -validity 10000
```

---

## ⚠️ 권장 개선 사항 (MEDIUM)

### 1. ProGuard 규칙 정리

**문제:** Firebase를 사용하지 않는데 Firebase ProGuard 규칙이 있음

**파일:** `app/proguard-rules.pro`

**제거할 부분:**
```proguard
# Firebase
-keep class com.google.firebase.** { *; }
-keep class com.google.android.gms.** { *; }
```

---

### 2. 더미 데이터 생성 로직

**현재 상태:**
- `DatabaseModule.kt`에서 첫 설치 시 더미 데이터 자동 생성
- 프로덕션에서는 불필요할 수 있음

**검토 필요:**
- 더미 데이터가 프로덕션에서 필요한지 확인
- 불필요하면 `onCreate` 콜백 제거 또는 조건부 처리

---

## ✅ 잘 준비된 부분

### 1. Google Play 정책 준수
- ✅ READ_MEDIA_IMAGES 권한 제거 완료
- ✅ Android Photo Picker API 사용
- ✅ targetSdk 35 (최신)

### 2. 빌드 구성
- ✅ ProGuard/R8 활성화 (`isMinifyEnabled = true`)
- ✅ 최적화 설정 사용 (`proguard-android-optimize.txt`)
- ✅ 버전 관리 적절 (versionCode 5, versionName "1.5.0")

### 3. 데이터베이스
- ✅ 마이그레이션 시스템 구축 (MIGRATION_1_2, MIGRATION_2_3)
- ✅ fallbackToDestructiveMigration() 제거됨
- ✅ 사용자 데이터 보존 보장

### 4. 코드 품질
- ✅ TODO/FIXME 주석 없음
- ✅ 적절한 ProGuard keep 규칙

---

## 📋 릴리즈 체크리스트

### Phase 1: 코드 수정 (필수)

- [ ] **1.1** build.gradle.kts에 서명 설정 추가
- [ ] **1.2** DatabaseModule.kt의 모든 Log 문 제거
- [ ] **1.3** AddEditSetlistScreen.kt의 모든 println 문 제거
- [ ] **1.4** .gitignore에 keystore 파일 추가
- [ ] **1.5** Git에서 keystore 파일 제거 (보안)
- [ ] **1.6** (선택) ProGuard Firebase 규칙 제거

### Phase 2: 빌드 테스트

- [ ] **2.1** Clean and Rebuild
  ```bash
  ./gradlew clean
  ./gradlew assembleRelease
  ```
- [ ] **2.2** Release APK/AAB 생성 확인
- [ ] **2.3** 서명 확인
  ```bash
  keytool -printcert -jarfile app/release/app-release.aab
  ```
- [ ] **2.4** ProGuard 매핑 파일 확인 (`app/build/outputs/mapping/release/`)

### Phase 3: 기능 테스트

- [ ] **3.1** 앱 설치 및 실행
- [ ] **3.2** 곡 추가/수정/삭제 기능
- [ ] **3.3** 악보 이미지 선택 (Photo Picker)
- [ ] **3.4** 세트리스트 생성/편집
- [ ] **3.5** 데이터베이스 마이그레이션 (이전 버전에서 업그레이드)
- [ ] **3.6** 크래시 없는지 확인

### Phase 4: Google Play 준비

- [ ] **4.1** App Bundle (AAB) 생성
  ```bash
  ./gradlew bundleRelease
  ```
- [ ] **4.2** 출시 노트 작성
  ```
  버전 1.5.0 업데이트:
  - Google Play 정책 준수: 불필요한 미디어 권한 제거
  - Android Photo Picker 사용으로 개인정보 보호 강화
  - 데이터베이스 마이그레이션 시스템으로 사용자 데이터 안전하게 보존
  - 성능 개선 및 안정성 향상
  ```
- [ ] **4.3** 스크린샷 업데이트 (필요 시)
- [ ] **4.4** 개인정보 보호정책 확인
- [ ] **4.5** Google Play Console에 업로드

### Phase 5: 최종 검토

- [ ] **5.1** 버전 번호 확인 (5 / 1.5.0)
- [ ] **5.2** 패키지명 확인 (com.contigom)
- [ ] **5.3** 앱 이름 확인 (콘티곰)
- [ ] **5.4** 아이콘 확인
- [ ] **5.5** 권한 목록 확인 (불필요한 권한 없음)

---

## 🔧 자동화 스크립트

### 릴리즈 빌드 스크립트

`scripts/build-release.sh` 생성:

```bash
#!/bin/bash

echo "🚀 Starting release build process..."

# 1. Clean
echo "📦 Cleaning previous builds..."
./gradlew clean

# 2. Check keystore
if [ ! -f "keystore.properties" ]; then
    echo "❌ ERROR: keystore.properties not found!"
    exit 1
fi

# 3. Build Release AAB
echo "🔨 Building release AAB..."
./gradlew bundleRelease

# 4. Check if build succeeded
if [ -f "app/build/outputs/bundle/release/app-release.aab" ]; then
    echo "✅ Release AAB built successfully!"
    echo "📍 Location: app/build/outputs/bundle/release/app-release.aab"

    # 5. Show file size
    ls -lh app/build/outputs/bundle/release/app-release.aab

    # 6. Verify signature
    echo "🔐 Verifying signature..."
    keytool -printcert -jarfile app/build/outputs/bundle/release/app-release.aab
else
    echo "❌ Build failed!"
    exit 1
fi

echo "✨ Release build complete!"
```

---

## 📞 문제 발생 시

### 1. 서명 오류
```
Execution failed for task ':app:validateSigningRelease'
```
**해결:** keystore.properties 경로와 비밀번호 확인

### 2. ProGuard 오류
```
ProGuard configuration error
```
**해결:** proguard-rules.pro의 keep 규칙 검토

### 3. 빌드 실패
```
Compilation failed
```
**해결:** 모든 Log/println 문이 제거되었는지 확인

---

## 📚 참고 문서

- [Android App Bundle 가이드](https://developer.android.com/guide/app-bundle)
- [앱 서명 방법](https://developer.android.com/studio/publish/app-signing)
- [ProGuard 최적화](https://developer.android.com/studio/build/shrink-code)
- [Google Play 출시 체크리스트](https://developer.android.com/distribute/best-practices/launch/launch-checklist)

---

**생성일:** 2025-12-11
**최종 업데이트:** 2025-12-11
**다음 검토:** 릴리즈 후
