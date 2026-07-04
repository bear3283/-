# Musicon 출시 노트

## 📱 앱 정보
- **패키지명**: com.contigom
- **최소 Android 버전**: Android 8.0 (API 26)
- **대상 Android 버전**: Android 14 (API 35)

---

## 🎵 Version 2.1.0 (Build 10) - 2026-07-05

### 🌏 다국어 지원 (신규)
- **5개 언어 현지화**: 한국어(기본) · 영어 · 일본어 · 중국어 간체 · 스페인어
  - 앱 전 화면의 UI 문자열을 `strings.xml` 리소스로 이전, 기기 언어에 따라 자동 전환
  - 정렬/필터/PDF 레이아웃 등 열거형 표시명도 현지화

### 🔗 곡·콘티 공유 (신규)
- 곡 상세·콘티 상세 ⋯ 메뉴에 **공유** 추가
  - **카드 이미지 + 안내 텍스트 + 데이터 파일(.musicon)** 을 함께 전송 (서버 불필요)
  - 카드 이미지는 제목·코드/템포/박자·구조 배지·악보까지 포함한 다크 테마 렌더링
  - 유튜브 링크·앱 다운로드 안내 문구 자동 포함
- **가져오기**: 받은 `.musicon`을 파일에서 바로 열거나 설정 → 데이터 가져오기로 불러오기
  - `.musicon` 확장자 인식 개선(octet-stream/zip intent-filter 추가)
  - 가져오기 성공 시 곡→곡 목록, 콘티→콘티 목록으로 자동 이동

### 📖 사용 설명서 (신규)
- 설정 → 지원 → **사용 설명서**: 곡 추가·콘티 만들기·공유·가져오기·PDF 내보내기 안내(5개 언어)

### 🐛 버그 수정 및 개선
- **곡 공유 시 악보 누락 수정**: 단일 곡 가져오기에서 악보 이미지를 복원하지 못하던 문제 해결
- **이름 충돌 시 덮어쓰기 방지**: 같은 이름을 가져오면 덮어쓰지 않고 `(1)`, `(2)` 번호를 붙여 새로 추가
- **곡 상세/콘티 상세 UI 정비**: 코드/템포/박자 색상 배지, 구조 2단계 편집, 헤더 정리

---

## 🎵 Version 1.5.0 (Build 9) - 2026-06-05

### ✨ 새로운 기능
- **탭 템포(Tap Tempo)**: 드럼 패드를 두드려 BPM 자동 측정
  - 최근 8회 탭 평균 계산, 1.8초 후 자동 반영
  - TempoPickerDialog의 NumberPicker와 실시간 동기화
- **코드 미리보기**: 곡 키에 맞춘 기타·피아노 코드 다이어그램 + 소리 재생
  - `ChordPreviewSheet` 바텀시트, 기타/피아노 보이싱 데이터베이스
  - 콘티 상세 화면 툴바의 피아노 아이콘으로 진입 (현재 곡 키로 시드)
- **다중 선택 삭제**: 곡/콘티 목록 롱프레스로 다중 선택 모드 진입
  - 체크박스, 선택 개수 표시 액션바, 일괄 삭제 확인 다이얼로그
- **콘티 공유(Export/Import)**: 콘티를 `.musicon` 파일로 내보내고 가져오기
  - `ACTION_VIEW`/`ACTION_SEND` intent filter 등록 (외부 앱에서 바로 열기)
  - 가져오기 확인 다이얼로그 + 결과 스낵바 안내
  - 공유 MIME 타입 `application/x-musicon` (콘티곰 앱만 열기 제안)

### 🐛 버그 수정 및 개선
- 콘티 곡에 메모가 없을 때 원곡 메모를 표시/인쇄하도록 폴백 처리
- 섹션 칩 레이블 말줄임(`TextOverflow.Ellipsis`) 적용으로 잘림 방지
- NavigationBar/NavigationRail 중복 windowInsets 제거

---

## 🎵 Version 1.4.0 (Build 8) - 2026-05-13

### ✨ 새로운 기능 (iOS v1.13.0 패리티)
- **폴더 관리**: 색상 선택 가능한 폴더 CRUD, 하위 폴더 존재 시 삭제 보호
- **통계 화면**: 곡·콘티·태그·섹션·악보 이미지 개수 집계 (DAO 통계 쿼리)
- **PDF 내보내기 설정**: DataStore 기반 9개 토글 설정, 기본값 복원 지원

### 🐛 버그 수정
- **이미지 추가 시 크래시 방지**: `inSampleSize`로 대용량 사진을 ≤2048px로 디코딩하여 OOM 방지
  - 이미지 처리를 `Dispatchers.IO`로 이동, 처리 중 로딩 인디케이터 표시
- **악보 렌더링 NPE 방지**: 비트맵 디코딩 실패 시 null 안전 처리
- Deprecated `animateItemPlacement()` → `animateItem()` 교체

### 🔧 기술적 개선사항
- **PDF 엔진 교체**: iText7(AGPL) → Android Native PdfDocument API
  - 라이선스 비용 절감, APK 크기 약 15MB 감소
- **DB 성능 최적화**: 4개 복합 인덱스 추가, v2→v3 마이그레이션(데이터 보존)
- **메모리 누수 수정**: DatabaseModule 싱글톤 중복 인스턴스 해결
- **테스트 인프라**: 38+ 단위·통합 테스트 (Data >80%, Domain >90%)
- **불필요한 권한 제거**: INTERNET, CAMERA, ACCESS_NETWORK_STATE (완전 오프라인)

---

## 🎵 Version 1.3.0 (Build 3) - 2025-12-06

### ✨ 새로운 기능
- **악보 이미지 관리**: 곡별로 여러 장의 악보 이미지 추가 및 관리
- **세트리스트 PDF 생성**: 공연용 세트리스트를 PDF로 내보내기
  - A4 가로 방향, 2단 레이아웃
  - 곡 정보 + 악보 이미지 자동 배치
  - 곡 구조 및 메모 포함
- **섹션 커스터마이징**: 곡 구조 섹션 이름 및 색상 커스터마이징
- **세트리스트 편집**: 드래그 앤 드롭으로 곡 순서 변경

### 🔧 기술적 개선사항

#### 성능 최적화
- **데이터베이스 인덱스 추가**: 4개의 복합 인덱스로 쿼리 성능 향상
  - `song_sections(songId, order)`
  - `sheet_music_images(songId, order)`
  - `setlist_items(setlistId, order)`
  - `setlist_item_sections(setlistItemId, order)`
- **데이터베이스 마이그레이션 시스템**: v2 → v3 자동 마이그레이션 (데이터 보존)

#### 아키텍처 개선
- **메모리 누수 수정**: DatabaseModule 싱글톤 중복 인스턴스 문제 해결
- **Repository 최적화**: 중복 Flow 수집 제거로 불필요한 데이터베이스 쿼리 방지
- **PDF 생성 엔진 교체**:
  - iText7 (AGPL 라이선스) → Android Native PdfDocument API
  - 라이선스 비용 절감 (연간 $3,000-5,000)
  - APK 크기 약 15MB 감소

#### 코드 품질
- **테스트 커버리지**: 38+ 단위 테스트 및 통합 테스트 추가
  - Repository 레이어: 15개 테스트
  - ViewModel 레이어: 19개 테스트
  - Use Case 레이어: 2개 테스트
  - 데이터베이스 마이그레이션: 2개 테스트
- **의존성 주입**: Hilt/Dagger2 기반 DI 시스템
- **Clean Architecture**: Data/Domain/Presentation 레이어 분리

### 🐛 버그 수정
- **데이터 손실 방지**: 파괴적 마이그레이션 제거, fallbackToDestructiveMigration() 삭제
- **외래 키 제약조건**: CASCADE DELETE 설정으로 데이터 정합성 보장
- **불필요한 권한 제거**: INTERNET, CAMERA, ACCESS_NETWORK_STATE 권한 제거 (완전 오프라인 앱)
- **빌드 오류 수정**: Hilt 중복 클래스 생성 문제 해결 (kspCaches 중복 디렉토리 제거)

### 📦 기술 스택
- **Language**: Kotlin
- **UI Framework**: Jetpack Compose (Material 3)
- **Architecture**: MVVM + Clean Architecture
- **Database**: Room (SQLite)
- **Dependency Injection**: Hilt/Dagger2
- **Async**: Kotlin Coroutines + Flow
- **Navigation**: Navigation Compose
- **Image Loading**: Coil
- **Testing**: JUnit4, MockK, Coroutines Test

### 📊 프로젝트 통계
- **총 코드 라인**: 10,000+ 라인
- **Kotlin 파일**: 60+ 파일
- **테스트 파일**: 6개 (38+ 테스트 메소드)
- **문서 파일**: 13개 (2,500+ 라인)

---

## 🔮 계획된 업데이트 (v1.4.0)

### 🚨 긴급 수정 예정
1. **입력 필드 리셋 기능**: BPM, Key, 박자 선택 후 "없음"으로 되돌리기 (BLOCKER)
2. **섹션 레이블 자동 번호**: "Verse 1, 2, 3" 레이블 잘림 현상 수정
3. **생성 중 재정렬**: 세트리스트 생성 중에도 드래그 앤 드롭 활성화
4. **하단 메뉴 겹침**: Galaxy 기기 네비게이션 바 오버랩 수정 (Safe Area)

### ✨ 새 기능 예정
- **커스텀 섹션 이름**: 사용자 정의 섹션 이름 입력
- **PDF 레이아웃 옵션**: 1곡/페이지 vs 2곡/페이지 선택
- **딥링크 공유**: 세트리스트 공유 기능
- **갤러리 연동**: 사진 앱에서 직접 악보 이미지 공유

---

## 📋 알려진 이슈

### 해결 예정 (Sprint 1)
1. **입력 필드 초기화 불가**: BPM, Key, 박자 선택 후 삭제 불가능 (우회: 앱 재시작)
2. **섹션 레이블 표시**: "Verse 1" → "V" 로 잘려서 표시됨
3. **PDF 텍스트 겹침**: 긴 곡 제목이나 구조에서 텍스트 오버랩 발생
4. **재정렬 제한**: 세트리스트 최초 생성 시 곡 순서 변경 불가

### 향후 개선 예정
1. **검색 기능**: 곡/세트리스트 검색 필터 미구현
2. **N+1 쿼리 패턴**: 대량 데이터(100+ 곡) 로딩 시 성능 저하 가능성
3. **하드코딩된 문자열**: 다국어 지원 준비 필요 (strings.xml 이동)
4. **입력 유효성 검사**: 실시간 입력 검증 부족

---

## 🔐 보안 및 개인정보

- **오프라인 전용**: 모든 데이터는 기기에 로컬 저장
- **인터넷 연결 불필요**: 네트워크 권한 없음
- **카메라 권한 불필요**: 갤러리에서만 이미지 선택
- **데이터 수집 없음**: 개인정보 수집 및 전송 없음

---

## 📄 라이선스 정보

### 앱 라이선스
- 독점 소프트웨어 (Proprietary)

### 오픈소스 라이브러리
본 앱은 다음 오픈소스 라이브러리를 사용합니다:

- **Android Jetpack** (Apache 2.0)
  - Compose, Room, Navigation, Hilt, Lifecycle, DataStore
- **Kotlin** (Apache 2.0)
  - Kotlin Standard Library, Coroutines
- **Coil** (Apache 2.0) - 이미지 로딩
- **Material Components** (Apache 2.0)

전체 라이선스 텍스트는 앱 내 "설정 > 라이선스" 에서 확인 가능합니다.

---

## 📞 지원 및 피드백

### 버그 리포트
버그 발견 시 다음 정보를 포함하여 제보해주세요:
- 기기 모델 및 Android 버전
- 재현 단계
- 예상 동작 vs 실제 동작
- 스크린샷 (가능한 경우)

### 기능 제안
새로운 기능 아이디어가 있으시면 언제든 제안해주세요!

---

## 🙏 감사의 말

Musicon을 사용해주셔서 감사합니다!
음악 공연 준비에 도움이 되기를 바랍니다. 🎵

---

**마지막 업데이트**: 2026-07-05
**현재 버전**: v2.1.0 (Build 10)
