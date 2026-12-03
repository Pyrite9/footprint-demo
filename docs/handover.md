# 인수인계

- 이 저장소를 만든 사람(관리자)이 없어도 다음 사람이 켜고, 고치고, 넘길 수 있게 하려고 쓴 한 장임(X-16, 2026.12.02)
- 자세한 내용은 다른 문서에 있고, 여기는 **어디를 보면 되는지**와 **한 사람에게 묶여 있는 것**만 적음
- 사람이 바뀌면 이 문서의 "한 사람에게 묶여 있는 것" 표부터 고칠 것

## 넘겨받은 첫날

1. 켜기: Docker만 있으면 됨. `docs/getting-started.md`의 "한 번에 실행"
2. 로그인: 시작 계정은 `backend/README.md`의 "시작 계정"
3. 읽는 순서: `README.md` → `docs/architecture.md`(구조 그림) → `docs/erd.md` → `docs/api-draft.md` → `CLAUDE.md`(업무 규칙, 코드 규칙, 금지)
4. 남은 일과 알려진 한계: `TODO.md` 맨 위와 5절
5. 왜 이렇게 만들었는지: `docs/worklog.md`. 단위 업무마다 결정, 선택지, 이유가 있음. 궁금한 기능의 ID(예: `X-12-2`)로 찾음
6. 확인: 아래 "넘겨받았는지 확인하는 법"을 한 번 해 봄

## 한 사람에게 묶여 있는 것

| 무엇 | 지금 | 사람이 바뀌면 |
|---|---|---|
| GitHub 저장소 | 개인 계정 `Pyrite9`의 public 저장소 | 조직(organization)으로 옮기거나 새 소유자에게 넘김. 아래 "저장소를 옮길 때" |
| branch 보호 | 저장소 설정에 있음(코드에 없음) | 옮긴 뒤 설정이 남았는지 확인. 아래 "branch 보호" |
| 구글 로그인의 OAuth Client ID | 만든 사람의 Google Cloud 프로젝트에 있음 | 새 프로젝트에서 Client ID를 만들고 두 곳을 고침. 아래 "구글 로그인을 옮길 때" |
| 교수 이메일 목록 | 저장소에 없음. 켜는 사람이 `PROFESSOR_EMAILS`로 넣음 | 새로 켜는 사람이 자기 `.env`에 적음 |
| 비밀값(`JWT_SECRET`, DB·MinIO 비밀번호) | 저장소에 없음. 개발용 기본값만 있음 | 넘기지 않음. 새로 만듦(`backend/README.md` "운영 설정으로 켜기", 묶음은 start가 만듦) |
| 실제로 쓴 데이터(DB, 올린 파일) | 켠 컴퓨터의 Docker volume | `docs/backup-restore.md`로 백업해서 넘기거나 지움 |
| 제출용 실행 묶음 | 만든 컴퓨터의 `infra/bundle/out`(저장소에 없음) | `docs/bundle.md`대로 다시 만듦 |
| 로컬 LLM(AI 문체·맞춤법 정리) | 켠 컴퓨터의 Ollama와 모델(저장소에 없음) | `backend/README.md` "AI 문체·맞춤법 정리 켜기". 없으면 AI 기능만 꺼짐 |
| 비공개 학습 저장소 `footprint-study` | 관리자만 가진 비공개 저장소 | 넘기지 않아도 됨. 아래 "비공개 학습 저장소" |
| 개인정보 고지 문구 | 초안. 학교·담당 교수 확인이 남음 | `TODO.md` 3절. 확인 뒤 `frontend/src/constants/privacyNotice.js`만 고침 |

## 저장소를 옮길 때

- GitHub의 Settings → General → Danger Zone → Transfer ownership으로 옮김. issue, PR, branch는 따라가고 옛 주소는 새 주소로 넘겨짐
- 옮긴 뒤 고칠 것
  - `.github/CODEOWNERS`의 계정 이름
  - 문서 안의 `github.com/Pyrite9/footprint-demo` 주소(`README.md`, `docs/laptop-setup.md`)
  - 각자 컴퓨터의 `git remote set-url origin <새 주소>`
- 옮긴 뒤 확인할 것: branch 보호, Dependabot이 켜져 있는지, Actions가 도는지(PR 하나를 열어 CI가 도는지 봄)

## branch 보호

- 설정은 GitHub의 Settings → Branches(또는 Rules)에 있고 저장소 파일에는 없음. 저장소를 새로 만들면 다시 해야 함
- 권하는 설정(`main`과 `dev` 둘 다)
  - PR 없이 직접 push 하지 못하게 함
  - CI의 `backend`, `frontend` 두 검사가 통과해야 merge 됨
  - 강제 push와 branch 삭제를 막음
- "Code Owners의 review 필수"는 `.github/CODEOWNERS`에 두 명 이상이 있을 때만 켤 것. 한 명뿐이면 그 사람의 PR을 아무도 승인할 수 없음
- branch 흐름은 `README.md`의 "팀과 기여"와 `TODO.md` 6절

## 구글 로그인을 옮길 때

- OAuth Client ID는 비밀값이 아니지만 **만든 사람의 Google Cloud 프로젝트**에 묶여 있음. 그 사람이 프로젝트를 지우면 구글 로그인이 멈춤
- 새 Client ID를 만드는 법과 승인된 출처는 `backend/README.md`의 "구글 로그인"
- 바꿀 곳은 둘이고 값이 같아야 함
  - `backend/src/main/resources/application.yml`의 `GOOGLE_CLIENT_ID` 기본값(또는 환경 변수)
  - `frontend/.env`의 `VITE_GOOGLE_CLIENT_ID`
- 동의 화면이 "테스트 중"이면 테스트 사용자로 넣은 계정만 로그인됨. 사람이 바뀌면 테스트 사용자도 다시 넣음
- 구글 로그인 없이도 개발 설정에서는 이메일·비밀번호 시작 계정으로 들어감

## 비공개 학습 저장소

- `../footprint-study`는 관리자의 비공개 학습 저장소임. 이 저장소는 그 폴더 없이 빌드되고 켜지고 테스트됨
- 이 저장소에서 그 폴더를 가리키는 곳과, 없을 때 어떻게 되는지

| 가리키는 곳 | 없으면 |
|---|---|
| `CLAUDE.md`의 `@../footprint-study/docs/decisions.md`와 "기준 문서" 5, 6번 | AI 도구가 그 줄을 무시함. 기준 문서 1~4번(이 저장소 안)만으로 일함 |
| `docs/api-draft.md` 첫 줄, `.claude/skills/next-step/SKILL.md` | `docs/api-draft.md`가 API 명세의 정본임 |
| `backend/README.md`, `frontend/README.md` 첫 줄 | 처음에 어디서 복사해 시작했는지 적은 기록일 뿐임 |
| `docs/getting-started.md`의 포트 안내 | 학습 저장소를 켜 둔 사람에게만 해당함 |
| `docs/laptop-setup.md` | 관리자가 자기 노트북에 두 저장소를 함께 올릴 때 쓴 지시서임. 다른 사람은 3절의 "형제 폴더"를 따르지 않아도 됨 |

- 그 저장소에만 있고 이 저장소에 없는 것: 관리자의 학습 기록과 초기 결정 기록. 이 저장소의 규칙과 부딪히면 이 저장소가 이김(`CLAUDE.md` "기준 문서")
- 참조 줄 자체를 지울지는 관리자가 정함(2026.12.02 기준 그대로 둠)

## 의존성 올리기

- Dependabot이 주마다 `dev`로 PR을 엶(`.github/dependabot.yml`). 대상은 백엔드(Gradle), 화면(npm), GitHub Actions
- 큰 판(major) 올림은 Dependabot이 제안하지 않음. 스택이 고정이라서임(`CLAUDE.md` "고정 스택과 구조"). 예: Spring Boot 4.x, json-server 1.x는 올리지 않음
- 처리하는 법: CI가 통과한 PR을 읽고 `dev`에 넣음. 실패하면 닫지 말고 무엇이 깨졌는지 본 뒤 정함
- 보안 경고(Dependabot alerts)는 GitHub의 Security 탭에서 봄. 저장소 설정에서 켜야 보임

## 주기적으로 볼 것

- Dependabot PR과 보안 경고(주마다)
- 실제 학생이 쓰는 중이면 백업(`docs/backup-restore.md`)
- `TODO.md` 3절 "아직 정하지 않은 것"과 5절 "알려진 한계"

## 넘겨받았는지 확인하는 법

조원 한 명이 관리자의 도움 없이 아래를 끝내면 넘겨받은 것임. 막힌 곳이 있으면 그 문서를 고침

1. 저장소를 clone 해서 `docs/getting-started.md`만 보고 켬
2. 시작 계정으로 로그인해 과제 하나를 끝까지 써 봄(`README.md` "사용 흐름")
3. `dev`에서 작업 branch를 따서 화면 문구 하나를 고침
4. 백엔드 빌드, 화면 `npm run build`, `npm run lint`를 돌림(`backend/README.md`, `frontend/README.md`)
5. PR을 `dev`로 열고 CI가 통과하는지 봄
