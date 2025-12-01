# Musicon 안드로이드 배포 가이드

## 현재 앱 정보
- **패키지명**: com.musicon
- **버전 코드**: 1
- **버전 이름**: 1.2.0
- **최소 SDK**: 26 (Android 8.0)
- **타겟 SDK**: 34 (Android 14)

## 배포 단계

### 1단계: 서명 키 생성 (한 번만 수행)

앱을 Google Play에 배포하려면 서명 키가 필요합니다.

#### 방법 1: Android Studio 사용 (권장)
1. Android Studio 메뉴: **Build > Generate Signed Bundle / APK**
2. **Android App Bundle** 선택 후 Next
3. **Create new...** 클릭하여 새 키 스토어 생성
4. 아래 정보 입력:
   - **Key store path**: `/Users/bear/musicon-keystore.jks` (안전한 위치)
   - **Password**: 강력한 비밀번호 (잘 보관!)
   - **Alias**: musicon-key
   - **Key password**: 키 비밀번호
   - **Validity (years)**: 25년 이상
   - **Certificate 정보**:
     - First and Last Name: 본인 이름
     - Organization: Musicon 또는 회사명
     - Country Code: KR

⚠️ **중요**: 생성한 키 스토어 파일과 비밀번호는 절대 잃어버리면 안됩니다!
- 안전한 곳에 백업 (iCloud, USB 드라이브 등)
- 비밀번호는 비밀번호 관리자에 저장

#### 방법 2: 커맨드라인 사용
```bash
keytool -genkey -v -keystore ~/musicon-keystore.jks \
  -alias musicon-key -keyalg RSA -keysize 2048 -validity 10000
```

### 2단계: 서명 설정 추가

#### 2-1. 키 스토어 정보 파일 생성

프로젝트 루트에 `keystore.properties` 파일 생성:

```properties
storePassword=YOUR_KEYSTORE_PASSWORD
keyPassword=YOUR_KEY_PASSWORD
keyAlias=musicon-key
storeFile=/Users/bear/musicon-keystore.jks
```

⚠️ **보안**: 이 파일을 절대 Git에 커밋하지 마세요!

#### 2-2. .gitignore에 추가

프로젝트 루트의 `.gitignore`에 다음 추가:
```
keystore.properties
*.jks
*.keystore
```

#### 2-3. build.gradle.kts 수정

`app/build.gradle.kts` 파일의 `android` 블록 안에 추가:

```kotlin
// 파일 최상단, plugins 블록 다음에 추가
val keystorePropertiesFile = rootProject.file("keystore.properties")
val keystoreProperties = Properties()
if (keystorePropertiesFile.exists()) {
    keystoreProperties.load(FileInputStream(keystorePropertiesFile))
}

android {
    // ... 기존 설정 ...

    // signingConfigs 블록을 buildTypes 블록 BEFORE에 추가
    signingConfigs {
        create("release") {
            if (keystorePropertiesFile.exists()) {
                storeFile = file(keystoreProperties["storeFile"] as String)
                storePassword = keystoreProperties["storePassword"] as String
                keyAlias = keystoreProperties["keyAlias"] as String
                keyPassword = keystoreProperties["keyPassword"] as String
            }
        }
    }

    buildTypes {
        release {
            isMinifyEnabled = true
            proguardFiles(
                getDefaultProguardFile("proguard-android-optimize.txt"),
                "proguard-rules.pro"
            )
            signingConfig = signingConfigs.getByName("release")
        }
    }
}
```

### 3단계: ProGuard 규칙 추가

`app/proguard-rules.pro`에 다음 규칙 추가 (이미 기본 규칙은 있음):

```proguard
# iText PDF 라이브러리
-keep class com.itextpdf.** { *; }
-dontwarn com.itextpdf.**
-dontwarn org.bouncycastle.**

# Compose 관련
-keep class androidx.compose.** { *; }
-keep class androidx.lifecycle.** { *; }

# Serialization
-keepattributes *Annotation*, InnerClasses
-dontnote kotlinx.serialization.AnnotationsKt

# Keep Parcelable
-keep interface android.os.Parcelable
-keepclassmembers class * implements android.os.Parcelable {
    static ** CREATOR;
}
```

### 4단계: 앱 버전 업데이트

배포 전 `app/build.gradle.kts`에서 버전 정보 업데이트:

```kotlin
defaultConfig {
    applicationId = "com.musicon"
    minSdk = 26
    targetSdk = 34
    versionCode = 1  // 매 배포마다 +1 증가 필수
    versionName = "1.2.0"  // 사용자에게 보이는 버전
}
```

**버전 관리 규칙**:
- `versionCode`: 정수, 매 배포마다 반드시 증가 (1, 2, 3, ...)
- `versionName`: 문자열, 의미론적 버전 (1.0.0, 1.1.0, 1.2.0)

### 5단계: Release 빌드 생성

#### AAB (Android App Bundle) 생성 - Google Play 권장

1. Android Studio 메뉴: **Build > Generate Signed Bundle / APK**
2. **Android App Bundle** 선택
3. 키 스토어 정보 입력
4. Build Variants에서 **release** 선택
5. 빌드 완료 후 위치: `app/release/app-release.aab`

#### 또는 Gradle 명령어 사용:
```bash
./gradlew bundleRelease
```

생성된 파일: `app/build/outputs/bundle/release/app-release.aab`

### 6단계: 빌드 검증

배포 전 반드시 확인:

```bash
# 릴리즈 빌드 테스트
./gradlew assembleRelease

# APK 설치 테스트
adb install app/build/outputs/apk/release/app-release.apk
```

**체크리스트**:
- [ ] 앱이 정상적으로 실행되는가?
- [ ] 모든 기능이 작동하는가?
- [ ] PDF 생성이 정상 작동하는가?
- [ ] 섹션 관리 기능이 정상 작동하는가?
- [ ] 세트 관리 기능이 정상 작동하는가?
- [ ] 크래시가 발생하지 않는가?

## Google Play Console 배포

### 1. Google Play Console 설정

1. [Google Play Console](https://play.google.com/console) 접속
2. 계정 생성 (25$ 일회성 등록비 필요)
3. **앱 만들기** 클릭

### 2. 앱 정보 입력

#### 기본 정보
- **앱 이름**: Musicon
- **기본 언어**: 한국어
- **앱 또는 게임**: 앱
- **무료 또는 유료**: 무료

#### 스토어 등록정보
- **앱 이름**: Musicon (30자 이내)
- **간단한 설명** (80자 이내):
  ```
  악보와 콘티를 쉽게 관리하고 PDF로 내보내는 음악인을 위한 필수 앱
  ```

- **자세한 설명** (4000자 이내):
  ```
  🎵 Musicon - 음악인을 위한 스마트 악보/콘티 관리

  음악을 하는 모든 분들을 위한 필수 앱입니다. 악보를 쉽게 관리하고,
  공연 콘티를 체계적으로 구성하며, 전문적인 PDF로 내보낼 수 있습니다.

  ✨ 주요 기능

  📝 곡 관리
  • 곡별 악보 이미지 저장 및 관리
  • 코드, 템포, 박자 등 상세 정보 입력
  • 곡 구조를 섹션 단위로 시각화
  • 곡별 메모 및 연습 노트

  🎼 섹션 관리
  • Verse, Chorus, Bridge 등 섹션 타입 커스터마이징
  • 섹션별 표시 이름과 버튼 텍스트 설정
  • 섹션 색상 지정으로 시각적 구분

  📋 세트 템플릿
  • 자주 사용하는 곡 구조를 세트로 저장
  • 빠른 적용으로 작업 시간 단축
  • 세트별 섹션 순서 관리

  🎪 콘티(세트리스트) 관리
  • 공연별 세트리스트 생성
  • 곡 순서 드래그앤드롭으로 간편 조정
  • 공연 날짜 및 메모 관리

  📄 전문 PDF 내보내기
  • A4 가로 2단 레이아웃 자동 생성
  • 곡 정보와 악보를 깔끔하게 배치
  • 인쇄 최적화된 고품질 PDF
  • 공유 및 출력 즉시 가능

  💫 사용이 쉬운 UI
  • Material Design 3 기반 세련된 디자인
  • 직관적인 인터페이스
  • 빠른 검색 및 필터링

  🎯 이런 분들께 추천합니다
  • 밴드 멤버 및 세션 연주자
  • 교회 찬양팀 및 성가대
  • 음악 강사 및 학원
  • 공연 기획자
  • 음악을 사랑하는 모든 분

  📱 앱 특징
  • 오프라인 사용 가능
  • 빠르고 안정적인 성능
  • 데이터 백업 지원
  • 한국어 완벽 지원
  ```

#### 스크린샷 (필수)
필요한 이미지:
- 휴대전화 스크린샷: 최소 2개 (권장 8개)
  - 해상도: 1080 x 1920 (16:9)
  - 형식: PNG 또는 JPEG

캡처 화면 권장:
1. 곡 목록 화면
2. 곡 상세/편집 화면
3. 섹션 관리 화면
4. 세트 관리 화면
5. 콘티 목록 화면
6. 콘티 상세 화면
7. PDF 미리보기
8. 설정 화면

#### 아이콘 (필수)
- **앱 아이콘**: 512 x 512 PNG (32비트, 투명 배경 불가)
- **기능 그래픽**: 1024 x 500 PNG 또는 JPEG

### 3. 콘텐츠 등급
- 설문지 작성으로 자동 등급 결정
- 음악 앱이므로 대부분 **전체이용가** 예상

### 4. 개인정보 처리방침
앱이 사용자 데이터를 수집하지 않는 경우:
- "이 앱은 사용자 데이터를 수집하지 않습니다" 선언
- 또는 간단한 개인정보 처리방침 URL 제공

### 5. AAB 업로드
1. **프로덕션** 트랙 선택
2. **새 버전 만들기**
3. AAB 파일 업로드
4. 버전 정보 입력
5. 검토 제출

### 6. 출시 전 검토
Google Play의 심사 과정:
- 일반적으로 1-3일 소요
- 정책 위반 여부 검토
- 자동 보안 스캔
- 승인 후 자동 출시 또는 수동 출시 선택 가능

## 업데이트 배포

새 버전 배포 시:

1. `versionCode` +1 증가
2. `versionName` 업데이트
3. 변경사항 문서화
4. Release AAB 생성
5. Google Play Console에 업로드
6. 출시 노트 작성

**출시 노트 예시**:
```
버전 1.2.0의 새로운 기능

✨ 새로운 기능
• 섹션 커스터마이징 - 섹션 이름과 색상 자유롭게 설정
• 세트 템플릿 - 자주 쓰는 곡 구조 저장 및 빠른 적용
• 빠른 섹션 추가 버튼

📄 PDF 개선
• 곡 정보 표시 형식 개선
• 곡 구조 가독성 향상
• 자동 줄바꿈 최적화

🐛 버그 수정
• 빌드 안정성 개선
• UI 반응성 향상
```

## 트러블슈팅

### 빌드 실패
- Gradle 캐시 정리: `./gradlew clean`
- Build 디렉토리 삭제 후 재빌드
- iCloud 동기화 문제 시 프로젝트를 로컬 디렉토리로 이동

### ProGuard 오류
- 특정 클래스 keep 규칙 추가
- `-dontwarn` 사용하여 경고 무시 (필요시)

### 서명 오류
- 키 스토어 경로 확인
- 비밀번호 정확성 확인
- keystore.properties 파일 존재 여부 확인

## 참고 자료

- [Android 개발자 가이드 - 앱 게시](https://developer.android.com/studio/publish)
- [Google Play Console 도움말](https://support.google.com/googleplay/android-developer)
- [앱 서명 관리](https://developer.android.com/studio/publish/app-signing)
