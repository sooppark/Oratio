# 번들 폰트 — 출처·라이선스·용량

> `core:designsystem`이 번들하는 폰트의 출처, 버전, 라이선스, 서브셋 여부와 용량 측정 기록.
> 기준: docs/03 §4-1·§4-5. 측정일 2026-10-02.
> **2026-10-11**: Serene Tech 개편으로 Noto Serif KR 2종과 `NotoSerifKR-OFL.txt`를 지웠다. 지금 번들은 Pretendard 3종뿐이다. 아래의 Noto Serif KR 항목(§1 해시, §2–§4, §5 측정, §6 열)은 출처 기록으로만 남긴다.

## 1. 요약
| 리소스 (`composeResources/font/`) | 서체 · 굵기 | 원본 파일 | 원본 크기 | 번들 크기 | APK 안 압축 크기 | 변경 |
|---|---|---|---|---|---|---|
| ~~`noto_serif_kr_regular.otf`~~ (2026-10-11 삭제) | Noto Serif KR · Regular (400) | `SubsetOTF/KR/NotoSerifKR-Regular.otf` | 7,669,020 B | 4,070,212 B | 2,907,110 B | 서브셋 |
| ~~`noto_serif_kr_semibold.otf`~~ (2026-10-11 삭제) | Noto Serif KR · SemiBold (600) | `SubsetOTF/KR/NotoSerifKR-SemiBold.otf` | 7,610,748 B | 3,961,896 B | 2,873,315 B | 서브셋 |
| `pretendard_regular.otf` | Pretendard · Regular (400) | `public/static/Pretendard-Regular.otf` | 1,574,352 B | 1,574,352 B | 1,073,990 B | 원본 그대로 |
| `pretendard_medium.otf` | Pretendard · Medium (500) | `public/static/Pretendard-Medium.otf` | 1,584,068 B | 1,584,068 B | 1,086,777 B | 원본 그대로 |
| `pretendard_semibold.otf` | Pretendard · SemiBold (600) | `public/static/Pretendard-SemiBold.otf` | 1,583,704 B | 1,583,704 B | 1,092,583 B | 원본 그대로 |
| 합계 (2026-10-02, Noto 포함) | | | 20,021,892 B | 12,774,232 B | 9,033,775 B | |
| 합계 (2026-10-11, Pretendard만) | | | 4,742,124 B | 4,742,124 B | 3,253,350 B | 파일 크기 합. APK·.app 크기는 다시 재지 않았다 |

- 형식은 모두 OTF(CFF). Compose Resources는 TTF/OTF를 전 플랫폼에서 지원한다(WOFF/WOFF2는 web·macOS만).
  Pretendard는 OTF(1.57 MB)가 같은 릴리스의 TTF(`alternative/`, 2.70 MB)보다 작아 OTF를 골랐다.
- 리소스 파일 이름은 Compose `Res.font.*` 접근자에 맞춰 소문자·밑줄로 바꿨다. 파일 이름은 폰트 이름(name 테이블)이 아니므로 라이선스와 무관하다.
- 굵기마다 Font 항목을 따로 등록한다(`Font(Res.font.xxx, FontWeight.Xxx)`, `OratioFonts.kt`). iOS `FontFamily.Default`의 W500/W300 무시 이슈(CMP-8542)를 피하기 위한 docs/03 §4-5 규칙.

### SHA-256
| 파일 | SHA-256 |
|---|---|
| `Pretendard-1.3.9.zip` (릴리스 자산) | `04be351a74d6bf7d60c480a3087e51d185485d35a52023142af1df19eb8c428a` |
| `13_NotoSerifKR.zip` (릴리스 자산) | `ac3398873346bc97e00a9652afe791cad6a2df3e5f157c4e7d40ce60b2b88605` |
| 원본 `NotoSerifKR-Regular.otf` | `5ea012e15cb7eacc1f680aee1703f3b164791b1443ea3e52b65080cca5d179cf` |
| 원본 `NotoSerifKR-SemiBold.otf` | `a63051d299d7219132a98ff3c2b76a62022344e50e9f3b50fdb9b0ee4560f583` |
| `noto_serif_kr_regular.otf` (서브셋, 삭제) | `f7cc2722573207884b459788a1dca55b281538632a75dc2844d11279c6cb18f3` |
| `noto_serif_kr_semibold.otf` (서브셋, 삭제) | `a81ac42c901b7dad1cb0d96e98c261c02d5f73ada7a2b9c414b65520df2fff9b` |
| `pretendard_regular.otf` | `3ffbacde6ab8411f1d2db54bb9b1f0b3ee2a738932033722cf0388c06aed1c93` |
| `pretendard_medium.otf` | `d39e50e4bb52b4993b6a4eeb821a171254745bd824446af01e1f616b89fface0` |
| `pretendard_semibold.otf` | `c89bc43027dc7cde5726e96223376f8eec09302b2fc1f8147fd5b57cfc376118` |

## 2. 출처
| 서체 | 공식 출처 | 릴리스 | 폰트 버전 (name ID 5) |
|---|---|---|---|
| Pretendard | https://github.com/orioncactus/pretendard/releases/tag/v1.3.9 → `Pretendard-1.3.9.zip` | v1.3.9 (2023-11-05, 2026-10 기준 최신) | Version 1.309 |
| Noto Serif KR (2026-10-11 삭제) | https://github.com/notofonts/noto-cjk/releases/tag/Serif2.003 → `13_NotoSerifKR.zip` (`SubsetOTF/KR`) | Serif2.003 (2024-07-30, 2026-10 기준 최신) | Version 2.003 |

- Noto Serif KR은 google/fonts에 가변 폰트(`NotoSerifKR[wght].ttf`)만 있어, 굵기별 정적 OTF를 내는 notofonts/noto-cjk 릴리스를 썼다. `SubsetOTF/KR`은 한국어용 지역 서브셋(한글 11,172자 + 한자 8,138자 등)이다.

## 3. 라이선스 — SIL Open Font License 1.1
라이선스 전문은 앱과 함께 배포된다: `src/commonMain/composeResources/files/licenses/`
(Android APK `assets/composeResources/…/files/licenses/`, iOS는 `:shared:syncComposeResourcesForIos`가 앱 번들에 포함).

| 서체 | 저작권 표시 | Reserved Font Name | 상표 표시 (name ID 7) | 배포 파일 |
|---|---|---|---|---|
| Pretendard | `Copyright (c) 2021, Kil Hyung-jin (https://github.com/orioncactus/pretendard), with Reserved Font Name Pretendard.` (LICENSE.txt) | **"Pretendard"** | Pretendard is a trademark of Kil Hyung-jin; Inter UI and Inter is a trademark of rsms; Source is a trademark of Adobe … | `Pretendard-OFL.txt` = 릴리스의 `LICENSE.txt` 원문 그대로 |
| Noto Serif KR (2026-10-11 삭제, 배포 파일도 지움) | `© 2017-2024 Adobe (http://www.adobe.com/).` (폰트 name ID 0) | **없음** (릴리스 `LICENSE`와 name 테이블 어디에도 RFN 선언 없음) | Noto is a trademark of Google Inc. | `NotoSerifKR-OFL.txt` = 저작권·상표·출처·변경 내역 머리말 + 릴리스 `LICENSE` 원문 그대로 |

OFL 1.1 조건 중 이 앱에 걸리는 것
- §1 폰트만 따로 팔 수 없다 → 앱에 번들만 한다.
- §2 번들 배포 시 저작권 표시와 라이선스를 함께 둔다 → `files/licenses/`의 독립 텍스트 파일. (Noto의 릴리스 `LICENSE`에는 저작권 줄이 없어 name ID 0의 표시를 머리말로 옮겨 적었다.)
- §3 수정본(Modified Version)은 Reserved Font Name을 쓸 수 없다 → **Pretendard는 수정하지 않는다**(서브셋도 수정본이므로 서브셋하면 이름을 바꿔야 한다). Noto Serif KR은 RFN이 없어 서브셋해도 이름을 바꿀 필요가 없다.
- §4 저작권자·저자 이름으로 수정본을 홍보하지 않는다.
- §5 수정본도 OFL로만 배포한다 → 서브셋 Noto Serif KR도 OFL 1.1.
- OFL은 폰트로 만든 문서·앱 자체에는 적용되지 않는다.

## 4. 서브셋 — Noto Serif KR만 (2026-10-11 삭제, 기록용)
**이유**: 원본이 굵기당 7.6 MB(4 MB 기준 초과), APK 안에서도 굵기당 약 5.9 MB(deflate). 기도문 본문은 한글이고 한자는 쓰지 않는다.
**허용 근거**: RFN이 없으므로 OFL §3에 걸리지 않는다. name 테이블(Regular 18개 / SemiBold 22개 레코드: 저작권·상표·라이선스 포함)은 원본과 똑같이 둔다.
**Pretendard는 서브셋하지 않는다**: RFN "Pretendard"가 있고, 굵기당 1.57 MB로 작다.

남긴 유니코드 범위 (`--unicodes`)
| 범위 | 블록 | 비고 |
|---|---|---|
| U+0020–007E | Basic Latin | |
| U+00A0–00FF | Latin-1 Supplement | · (U+00B7) 포함 |
| U+1100–11FF | Hangul Jamo | 옛한글 조합(ljmo/vjmo/tjmo) 유지 |
| U+2000–206F | General Punctuation | † (U+2020), U+2060 포함 범위 (단, 원본에 U+2060 글리프 없음 — §6) |
| U+2100–214F | Letterlike Symbols | ℟ ℣ 범위 (원본에 없음 — §6) |
| U+2190–21FF | Arrows | |
| U+2460–24FF | Enclosed Alphanumerics | ①… |
| U+25A0–25FF | Geometric Shapes | ◎ ○ ● |
| U+2720 | ✠ | 원본에 없음 — §6 |
| U+3000–303F | CJK Symbols and Punctuation | 「」『』〈〉 등 |
| U+3130–318F | Hangul Compatibility Jamo | ㄱ ㅏ … |
| U+3200–32FF | Enclosed CJK Letters and Months | ㉠ ㉮ 등 한국어 목록 기호 |
| U+A960–A97F, U+D7B0–D7FF | Hangul Jamo Extended-A/B | 옛한글 조합 완결성 |
| U+AC00–D7A3 | Hangul Syllables | 11,172자 전부 |
| U+FF00–FFEF | Halfwidth and Fullwidth Forms | |

빠진 것: CJK 통합 한자 8,138자, 호환 한자 332자, 확장 A 94자 등. 기도문에 한자가 들어오면 그 글자만 시스템 폰트로 대체된다.
결과: 글리프 24,910 → 14,748, cmap 23,124 → 12,632. GSUB/GPOS 기능은 남은 글리프에 해당하는 것을 모두 유지(aalt, calt, ccmp, dlig, fwid, hwid, liga, ljmo, locl, pwid, tjmo, vert, vjmo, vrt2 / halt, kern, palt, vert, vhal, vpal). 수직 메트릭(vhea/vmtx/VORG)과 hhea 메트릭(ascent 1151, descent −286, UPM 1000)은 그대로.

명령 (fontTools 4.60.2, Python venv; 같은 입력이면 출력 해시가 같음을 재실행으로 확인)
```bash
UNI="U+0020-007E,U+00A0-00FF,U+1100-11FF,U+2000-206F,U+2100-214F,U+2190-21FF,U+2460-24FF,U+25A0-25FF,U+2720,U+3000-303F,U+3130-318F,U+3200-32FF,U+A960-A97F,U+AC00-D7A3,U+D7B0-D7FF,U+FF00-FFEF"
for w in Regular SemiBold; do
  pyftsubset "SubsetOTF/KR/NotoSerifKR-$w.otf" --unicodes="$UNI" \
    --layout-features='*' --name-IDs='*' --name-languages='*' --notdef-outline \
    --output-file="NotoSerifKR-$w.subset.otf"
done
# 이후 noto_serif_kr_regular.otf / noto_serif_kr_semibold.otf 로 이름만 바꿔 복사
```

## 5. 앱 크기 측정
### Android debug APK (`:androidApp:assembleDebug`)
| 상태 | `androidApp-debug.apk` |
|---|---|
| 폰트 없음 (토큰 커밋 시점, 이 워크트리의 첫 androidApp 빌드 = clean, 골격 ~9.5 MB와 같음) | 9,486,121 B |
| 폰트 5종 + 라이선스 번들 (Noto 서브셋) | 18,533,009 B (**+9,046,888 B, 약 +8.6 MiB**) |
| 최종 (폰트 + 토큰·테마·타이포·줄바꿈 유틸·카탈로그 코드, `shared`는 골격 그대로) | 18,591,992 B (**+9,105,871 B, 약 +8.7 MiB**) |
| 참고: Noto를 서브셋하지 않았을 때 추정 | 약 24.5 MB (Noto 원본 deflate 5,871,132 + 5,909,122 B → 서브셋보다 약 6.0 MB 더 큼) |

- APK 안에서 폰트는 압축(deflate) 저장되어 원본의 68–73%.
- 측정은 `:androidApp:clean :androidApp:assembleDebug` 기준(두 번 반복해 같은 값). debug 빌드는 증분 dex 때문에 빌드 이력에 따라 수십 KB씩 달라진다. 증가분 중 폰트·라이선스가 약 9.04 MB, 나머지 약 70 KB가 코드다.

### iOS debug .app (`xcodebuild … -destination 'generic/platform=iOS Simulator'`, `shared`는 골격 그대로)
| 상태 | `Oratio.app` |
|---|---|
| 골격 (tasks/todo.md 기록) | 약 41 MB |
| 최종 | 54,272 KB (`du -sk`), 폰트 5종·라이선스 2종이 `compose-resources/…/designsystem.generated.resources/`에 포함됨을 확인 |

- iOS는 앱 번들 안에 압축 없이 들어가므로 .app 증가분은 번들 크기 합계(약 12.8 MB)와 거의 같다. IPA(zip) 다운로드 크기는 APK와 비슷한 비율로 줄어든다.

## 6. 글리프 커버리지 확인 결과 (fontTools로 cmap 확인)
| 문자 | Noto Serif KR | Pretendard | 영향 |
|---|---|---|---|
| U+2060 WORD JOINER | **없음** | 있음 | 기도문(Serif)에 줄바꿈 보정(docs/03 §4-4)을 쓰면 U+2060만 시스템 폰트로 대체된다. 폭 0의 기본 무시 문자라 보이지 않지만, 폰트 런이 나뉘므로 자간·행간 변화를 스파이크(배율 100%·200%)에서 확인할 것. 원본에 폭 0 빈 글리프가 없어(CID CFF) 매핑 추가는 하지 않았다. 2026-10-02 육안 확인: Android(Pixel 3a API 33)·iOS 시뮬레이터(iPhone 16, 18.5) 모두 배율 100%·200%에서 보정 전/후 자간·행간 차이가 보이지 않음 |
| ℟ U+211F, ℣ U+2123 | 없음 | 있음 | 기도문 안에서 쓰면 대체 폰트로 표시. 필요하면 해당 기호만 Sans로 표시 |
| ✠ U+2720 | 없음 | 없음 | 시스템 폰트로 대체 |
| ◎ U+25CE | 있음 | 없음 | UI(Sans)에서 쓰면 대체 폰트 |
| † ○ ● · | 있음 | 있음 | |
| ✓ U+2713, − U+2212 | **없음** (원본에는 있으나 Dingbats·Mathematical Operators 블록이 §4 `--unicodes` 범위 밖) | 있음 | 카탈로그는 둘 다 Sans(`label`·`titleLarge`)로 그려 영향 없음. 기도문(Serif) 안에서 쓰면 그 글자만 대체 폰트로 표시 |
| 이모지, U+FE0F, U+20E3 | 없음 | 없음 | 시스템 이모지 폰트로 대체(정상) |

## 7. 갱신 절차
1. 위 출처에서 새 릴리스를 받아 LICENSE의 저작권·RFN 문구를 다시 읽는다(RFN이 생기면 서브셋 중단 또는 이름 변경).
2. Pretendard는 원본 그대로 복사한다(서브셋하지 않음, §3).
3. 이 문서의 크기·해시·APK 측정을 갱신하고 `files/licenses/`를 새 원문으로 바꾼다.
