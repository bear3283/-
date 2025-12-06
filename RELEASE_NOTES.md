# Musicon 출시 노트

## 📱 앱 정보
- **패키지명**: com.contigom
- **최소 Android 버전**: Android 8.0 (API 26)
- **대상 Android 버전**: Android 14 (API 35)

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

**마지막 업데이트**: 2025-12-06
**다음 업데이트 예정**: v1.4.0 (Sprint 1 완료 후)
