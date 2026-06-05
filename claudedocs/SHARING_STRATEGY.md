# Musicon 공유 전략

**작성일**: 2026-06-05

---

## 방향 결정

**각 플랫폼 독립 공유** — 백엔드 서버 없이 플랫폼별 최적 방식 사용

| 플랫폼 | 공유 방식 | 상태 |
|--------|----------|------|
| iOS | CloudKit Public Database URL 공유 | ✅ 구현 완료 (v2.x) |
| Android | Export/Import ZIP 파일 공유 | 🔶 파일 구현됨, UI 연결 필요 |

---

## iOS 공유 방식 (CloudKit)

- CloudKit Public Database에 JSON 저장
- `musicon://share/...` URL 생성
- 링크 공유 → 앱에서 자동 가져오기
- 곡 단독 공유, 콘티 공유, 콘티 번들 공유 지원

## Android 공유 방식 (ZIP Export/Import)

- 곡/콘티 + 악보 이미지를 JSON + 이미지로 ZIP 묶기
- 카카오톡, 이메일, 기타 앱으로 파일 공유
- 수신 측 앱에서 ZIP 열어서 가져오기
- `MusiconExporter.kt`, `MusiconImporter.kt` 파일 구현됨

---

## iOS ↔ Android 간 공유 불가 이유

| 항목 | iOS | Android |
|------|-----|---------|
| 저장소 | CloudKit (Apple) | Room/SQLite (로컬) |
| 데이터 포맷 | CloudKit Record JSON | Room Entity 스키마 |
| 공유 방식 | URL 링크 | ZIP 파일 |

두 플랫폼의 데이터 구조가 달라 직접 교환 불가.

### 크로스 플랫폼 공유가 필요한 경우
유일한 방법은 **공통 백엔드** (Firebase Firestore 등) 도입이며, 이는 다음을 포함한 큰 작업:
- 공통 데이터 스키마 설계
- Firebase 프로젝트 설정
- iOS/Android 양쪽 Firebase SDK 통합
- 현재 CloudKit 공유 코드 대체 또는 병행

**현재는 이 방향을 보류하고 플랫폼별 독립 공유로 운영.**

---

## 향후 Phase C 작업 (Android Export/Import UI)

- `ExportImportViewModel.kt` 존재하나 SettingsScreen 연결 확인 필요
- Settings > "내보내기 / 가져오기" 항목 추가
- 곡 목록에서 개별 곡 내보내기 옵션 (공유 메뉴)
- 받은 `.musicon` 파일을 앱에서 열기 (Intent filter 등록)
