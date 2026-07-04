# Google Play 배포 가이드 (fastlane supply)

## 구성 개요
- **패키지명**: `com.contigom`
- **배포 도구**: fastlane 2.236.1 (`upload_to_play_store` = supply)
- **AAB**: `app/build/outputs/bundle/release/app-release.aab` (v2.1.0, versionCode 10)
- **레인**:
  - `fastlane validate` — 자격증명·업로드 검증만 (실제 게시 X)
  - `fastlane deploy` — 프로덕션 트랙에 기존 AAB 게시
- **변경사항 노트**: `fastlane/metadata/android/{ko-KR,en-US}/changelogs/10.txt`

## ⚠️ 사전 조건 (중요)
Play Developer API는 **앱의 최초 릴리스를 생성할 수 없습니다.**
- `com.contigom`이 Play Console에 **이미 존재하고 최소 1회 수동 업로드된 적이 있어야** API 배포가 됩니다.
- 아직 한 번도 업로드한 적이 없다면 → **첫 AAB는 Play Console 웹에서 수동 업로드** 후, 이후 버전부터 이 자동화를 사용하세요.

## 1회성 설정: 서비스 계정 만들기 (사용자 직접)

### A. Google Cloud Console
1. https://console.cloud.google.com → 프로젝트 선택(또는 생성)
2. **API 및 서비스 → 라이브러리**에서 "Google Play Android Developer API" **사용 설정**
3. **IAM 및 관리자 → 서비스 계정 → 서비스 계정 만들기**
   - 이름 예: `play-publisher`
4. 만든 서비스 계정 → **키 → 키 추가 → 새 키 만들기 → JSON** → 다운로드

### B. 다운로드한 JSON 배치
```
다운로드한 파일을 아래 경로에 저장 (파일명 정확히):
/Users/bear/Desktop/Android/Musicon/play-service-account.json
```
> 이 파일은 `.gitignore`에 등록되어 커밋되지 않습니다. **절대 공유/커밋 금지.**

### C. Play Console에서 권한 부여
1. https://play.google.com/console → **사용자 및 권한 → 사용자 초대**
2. 위 서비스 계정 이메일(`...@....iam.gserviceaccount.com`) 초대
3. 앱 권한에서 **"프로덕션 출시", "앱 정보 편집"** 등 릴리스 관련 권한 부여
4. 초대 반영까지 몇 분 소요될 수 있음

## 배포 실행
```bash
cd /Users/bear/Desktop/Android/Musicon

# 1) 자격증명·번들 검증 (실제 게시 안 함) — 먼저 반드시 실행
fastlane validate

# 2) 프로덕션 게시
fastlane deploy
```

## 단계적 출시(rollout)로 하려면
`fastlane/Fastfile`의 `deploy` 레인에서:
```ruby
release_status: "inProgress",
rollout: "0.1",   # 10%부터 시작
```
로 변경 후 실행. 이후 Play Console에서 비율을 올리거나 `completed`로 승격.

## 참고
- 신규 대상 API 레벨 요구사항 등 Play 정책 확인 필요 (targetSdk 35 = Android 14, 현행 충족)
- 첫 실행 시 fastlane가 metadata를 로컬로 내려받고 싶으면 `fastlane supply init` 사용 가능(선택)
