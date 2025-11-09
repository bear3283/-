# Musicon - Android Version

iOS Musicon 앱의 Android/Kotlin 버전입니다.

## 🎯 프로젝트 개요

Musicon은 뮤지션을 위한 곡 및 세트리스트 관리 앱입니다.

### 주요 기능
- ✅ 곡 관리 (추가, 편집, 삭제, 조회)
- ✅ 곡 구조 관리 (Verse, Chorus, Bridge 등)
- ✅ 악보 이미지 관리
- ✅ 세트리스트 관리 (목록, 상세, 추가/편집)
- ✅ 세트리스트에 곡 추가
- 🚧 악보 이미지 뷰어 (구현 예정)
- 🚧 Firebase 동기화 (구현 예정)
- 🚧 PDF 내보내기 (구현 예정)

## 🏗️ 아키텍처

### Clean Architecture + MVVM
```
📁 app/src/main/java/com/musicon/
├── 📂 data/              # 데이터 레이어
│   ├── local/            # Room Database
│   │   ├── dao/          # Data Access Objects
│   │   ├── entity/       # Room Entities
│   │   └── MusiconDatabase.kt
│   └── repository/       # Repository 구현
│
├── 📂 domain/            # 도메인 레이어
│   ├── model/            # 도메인 모델
│   └── usecase/          # Use Cases
│
├── 📂 ui/                # UI 레이어
│   ├── components/       # 재사용 가능한 컴포넌트
│   ├── navigation/       # 네비게이션
│   ├── screens/          # 화면
│   │   ├── song/         # 곡 관리 화면
│   │   └── setlist/      # 세트리스트 화면
│   └── theme/            # 디자인 시스템
│
└── 📂 di/                # Dependency Injection
```

## 🛠️ 기술 스택

### Core
- **Kotlin** 1.9.20
- **Jetpack Compose** - 선언형 UI
- **Material 3** - 디자인 시스템

### Architecture Components
- **Room** 2.6.1 - 로컬 데이터베이스
- **Hilt** 2.48 - 의존성 주입
- **Navigation Compose** 2.7.5 - 네비게이션
- **ViewModel** + **StateFlow** - 상태 관리

### Async
- **Coroutines** 1.7.3 - 비동기 처리
- **Flow** - 반응형 스트림

### Firebase (구현 예정)
- Firestore - 클라우드 데이터베이스
- Storage - 이미지 저장소
- Auth - 인증

### Others
- **Coil** 2.5.0 - 이미지 로딩
- **iText7** 7.2.5 - PDF 생성
- **WorkManager** 2.9.0 - 백그라운드 동기화

## 📱 구현 현황

### ✅ 완료된 기능

#### 1. 데이터 레이어
- [x] 도메인 모델 (Song, SongSection, Setlist 등)
- [x] Room 엔티티 (7개)
- [x] DAO (SongDao, SetlistDao, CustomSectionTypeDao)
- [x] Repository (SongRepository, SetlistRepository)
- [x] Use Cases (GetAllSongs, GetSongById, SaveSong, DeleteSong)

#### 2. 디자인 시스템
- [x] Color 시스템 (AccentGold + 섹션 타입별 색상)
- [x] Typography (Display/Title/Body/Label)
- [x] Spacing & CornerRadius
- [x] Light/Dark 테마

#### 3. UI 컴포넌트
- [x] SectionChip - 섹션 타입 칩
- [x] Badge - 정보 뱃지
- [x] SongCard - 곡 카드
- [x] FlowLayout - 자동 줄바꿈 레이아웃

#### 4. 곡 관리 화면
- [x] SongListScreen - 곡 목록 (검색 기능 포함)
- [x] SongDetailScreen - 곡 상세 정보
- [x] AddEditSongScreen - 곡 추가/편집 (유효성 검증 포함)
- [x] SongViewModel - 상태 관리

#### 5. 네비게이션
- [x] Bottom Navigation (곡/세트리스트/설정)
- [x] Screen 정의
- [x] 곡 관리 플로우 연결

### 🚧 구현 예정

#### 1. 세트리스트 관리
- [ ] SetlistListScreen
- [ ] SetlistDetailScreen
- [ ] AddEditSetlistScreen
- [ ] SetlistViewModel

#### 2. 설정 화면
- [ ] SettingsScreen
- [ ] 동기화 상태 표시
- [ ] 앱 정보 & 연락처

#### 3. 고급 기능
- [ ] 악보 이미지 뷰어 (줌/팬 제스처)
- [ ] PDF 내보내기
- [ ] Firebase 동기화
- [ ] 백그라운드 동기화 (WorkManager)

## 🚀 시작하기

### 요구사항
- Android Studio Hedgehog | 2023.1.1 이상
- JDK 17
- Android SDK 34
- Kotlin 1.9.20

### 빌드 및 실행
```bash
# 1. 프로젝트 클론/열기
cd "/Users/bear/Library/Mobile Documents/com~apple~CloudDocs/AppleAcademy/Android/Musicon"

# 2. Android Studio에서 열기
# File > Open > 프로젝트 폴더 선택

# 3. Gradle Sync
# 자동으로 실행되거나 File > Sync Project with Gradle Files

# 4. 실행
# Run > Run 'app' 또는 Shift+F10
```

### Firebase 설정 (향후)
```bash
# 1. Firebase Console에서 프로젝트 생성
# 2. google-services.json 다운로드
# 3. app/ 폴더에 배치
```

## 📂 주요 파일 구조

```
Musicon/
├── app/
│   ├── build.gradle.kts          # 앱 모듈 의존성
│   ├── proguard-rules.pro        # ProGuard 설정
│   └── src/main/
│       ├── AndroidManifest.xml   # 앱 매니페스트
│       ├── java/com/musicon/
│       │   ├── MusiconApplication.kt
│       │   ├── MainActivity.kt
│       │   ├── data/
│       │   ├── domain/
│       │   ├── ui/
│       │   └── di/
│       └── res/
│           ├── values/
│           │   ├── strings.xml
│           │   └── themes.xml
│           └── xml/
├── build.gradle.kts              # 프로젝트 레벨 빌드 파일
├── settings.gradle.kts           # 프로젝트 설정
└── gradle.properties             # Gradle 속성
```

## 🎨 디자인 시스템

### 색상
- **AccentGold**: #D9A521 (메인 컬러)
- **섹션 타입별 색상**:
  - Verse: #4A90E2 (파랑)
  - Chorus: #E24A4A (빨강)
  - Pre-Chorus: #F5A623 (주황)
  - Bridge: #7B68EE (보라)
  - Intro: #50C878 (초록)
  - Outro: #8B4513 (갈색)
  - Instrumental: #20B2AA (청록)
  - Custom: #9B59B6 (자주)

### Spacing
- xs: 4dp
- sm: 8dp
- md: 12dp
- lg: 16dp
- xl: 20dp
- xxl: 32dp

### CornerRadius
- small: 8dp
- medium: 12dp
- large: 16dp
- extraLarge: 20dp

## 📝 개발 가이드

### 새로운 화면 추가하기
1. `Screen.kt`에 경로 정의
2. `MusiconNavHost.kt`에 composable 추가
3. ViewModel 생성 (필요시)
4. UI 화면 구현

### 새로운 도메인 모델 추가하기
1. `domain/model/` 에 모델 클래스 생성
2. `data/local/entity/` 에 Entity 생성
3. DAO 인터페이스 추가
4. Repository 구현
5. UseCase 생성

## 🧪 테스트 (구현 예정)
- [ ] Unit Tests (UseCase, Repository)
- [ ] UI Tests (Compose Testing)
- [ ] Integration Tests (Room Database)

## 📄 라이선스
iOS 버전과 동일

## 👨‍💻 개발자
iOS 버전 개발자: bear (bear3745@icloud.com)
Android 버전: Claude Code로 변환

## 📚 참고 문서
- [Android Implementation Guide Part 1](../Xcode/Musicon/claudedocs/android-specs/ANDROID_IMPLEMENTATION_GUIDE.md)
- [Android Implementation Guide Part 2](../Xcode/Musicon/claudedocs/android-specs/ANDROID_IMPLEMENTATION_GUIDE_PART2.md)
- [Android Implementation Guide Part 3](../Xcode/Musicon/claudedocs/android-specs/ANDROID_IMPLEMENTATION_GUIDE_PART3.md)
