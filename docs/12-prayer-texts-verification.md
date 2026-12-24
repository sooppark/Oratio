# 12. 기도문 본문(직접 옮긴 글) 검증 기록

> 목적: 브랜치 `feat/prayer-texts`에서 기도 목록 15개에 넣은 본문의 **원문**을 남기고, 기기에서 실제로 본 결과를 적는다.
>
> - 검증일: 2026-12-24. 커밋 해시는 적지 않는다(병합 때 바뀐다).
> - 본문은 CBCK 「가톨릭 기도서」의 문장이 아니다. 아래 원문을 Claude가 직접 한국어로 옮긴 **검수 전 초안**이다.

## 1. 원문

원문은 기억으로 적은 것이라 판본과 대조가 필요하다(§4).

| 기도 | 출처(앱에 보이는 글) | 원문 |
|---|---|---|
| 성호경 (`sign-of-the-cross`) | 라틴어 전통 기도문 「In nomine Patris」 | In nomine Patris, et Filii, et Spiritus Sancti. Amen. |
| 주님의 기도 (`lords-prayer`) | 라틴어 전통 기도문 「Pater noster」 | Pater noster, qui es in caelis: sanctificetur nomen tuum; adveniat regnum tuum; fiat voluntas tua, sicut in caelo, et in terra. Panem nostrum cotidianum da nobis hodie; et dimitte nobis debita nostra, sicut et nos dimittimus debitoribus nostris; et ne nos inducas in tentationem; sed libera nos a malo. Amen. |
| 성모송 (`hail-mary`) | 라틴어 전통 기도문 「Ave Maria」 | Ave, Maria, gratia plena, Dominus tecum. Benedicta tu in mulieribus, et benedictus fructus ventris tui, Iesus. Sancta Maria, Mater Dei, ora pro nobis peccatoribus, nunc et in hora mortis nostrae. Amen. |
| 영광송 (`glory-be`) | 라틴어 전통 기도문 「Gloria Patri」 | Gloria Patri, et Filio, et Spiritui Sancto. Sicut erat in principio, et nunc et semper, et in saecula saeculorum. Amen. |
| 사도신경 (`apostles-creed`) | 라틴어 전통 기도문 「Symbolum Apostolorum」 | Credo in Deum, Patrem omnipotentem, Creatorem caeli et terrae. Et in Iesum Christum, Filium eius unicum, Dominum nostrum: qui conceptus est de Spiritu Sancto, natus ex Maria Virgine, passus sub Pontio Pilato, crucifixus, mortuus, et sepultus, descendit ad inferos, tertia die resurrexit a mortuis, ascendit ad caelos, sedet ad dexteram Dei Patris omnipotentis, inde venturus est iudicare vivos et mortuos. Credo in Spiritum Sanctum, sanctam Ecclesiam catholicam, sanctorum communionem, remissionem peccatorum, carnis resurrectionem, vitam aeternam. Amen. |
| 구원을 비는 기도 (`fatima-prayer`) | 1917년 파티마에서 전해진 포르투갈어 기도 | Ó meu Jesus, perdoai-nos, livrai-nos do fogo do inferno, levai as almas todas para o Céu, principalmente as que mais precisarem. |
| 성모 찬송 (`hail-holy-queen`) | 라틴어 전통 기도문 「Salve Regina」 | Salve, Regina, Mater misericordiae, vita, dulcedo et spes nostra, salve. Ad te clamamus, exsules filii Hevae. Ad te suspiramus, gementes et flentes in hac lacrimarum valle. Eia ergo, advocata nostra, illos tuos misericordes oculos ad nos converte. Et Iesum, benedictum fructum ventris tui, nobis post hoc exsilium ostende. O clemens, o pia, o dulcis Virgo Maria. — V. Ora pro nobis, sancta Dei Genetrix. R. Ut digni efficiamur promissionibus Christi. — Oremus. Omnipotens sempiterne Deus, qui gloriosae Virginis Matris Mariae corpus et animam, ut dignum Filii tui habitaculum effici mereretur, Spiritu Sancto cooperante, praeparasti: da, ut, cuius commemoratione laetamur, eius pia intercessione ab instantibus malis et a morte perpetua liberemur. Per Christum Dominum nostrum. Amen. |
| 아침 기도 (`morning-prayer`) | 시편 51,17과 로마 성무일도 일시경의 「Domine, Deus omnipotens」, 로마 미사 경본의 「Actiones nostras」 (라틴어) | V. Domine, labia mea aperies. R. Et os meum annuntiabit laudem tuam. (Ps 50,17 Vulg.) — Domine, Deus omnipotens, qui ad principium huius diei nos pervenire fecisti: tua nos hodie salva virtute; ut in hac die ad nullum declinemus peccatum, sed semper ad tuam iustitiam faciendam nostra procedant eloquia, dirigantur cogitationes et opera. Per Christum Dominum nostrum. Amen. — Actiones nostras, quaesumus, Domine, aspirando praeveni et adiuvando prosequere: ut cuncta nostra oratio et operatio a te semper incipiat, et per te coepta finiatur. Per Christum Dominum nostrum. Amen. |
| 저녁 기도 (`evening-prayer`) | 로마 성무일도 끝기도의 응송(시편 31,6 참조)과 「Salva nos」·「Visita, quaesumus」 (라틴어) | V. In manus tuas, Domine, commendo spiritum meum. R. Redemisti nos, Domine, Deus veritatis. — Salva nos, Domine, vigilantes, custodi nos dormientes; ut vigilemus cum Christo, et requiescamus in pace. — Visita, quaesumus, Domine, habitationem istam, et omnes insidias inimici ab ea longe repelle: Angeli tui sancti habitent in ea, qui nos in pace custodiant; et benedictio tua sit super nos semper. Per Christum Dominum nostrum. Amen. |
| 삼종기도 (`angelus`) | 라틴어 전통 기도문 「Angelus Domini」 | V. Angelus Domini nuntiavit Mariae. R. Et concepit de Spiritu Sancto. (Ave Maria) V. Ecce ancilla Domini. R. Fiat mihi secundum verbum tuum. (Ave Maria) V. Et Verbum caro factum est. R. Et habitavit in nobis. (Ave Maria) V. Ora pro nobis, sancta Dei Genetrix. R. Ut digni efficiamur promissionibus Christi. — Oremus. Gratiam tuam, quaesumus, Domine, mentibus nostris infunde: ut qui, Angelo nuntiante, Christi Filii tui incarnationem cognovimus, per passionem eius et crucem ad resurrectionis gloriam perducamur. Per Christum Dominum nostrum. Amen. |
| 부활 삼종기도 (`regina-caeli`) | 라틴어 전통 기도문 「Regina caeli」 | Regina caeli, laetare, alleluia. Quia quem meruisti portare, alleluia. Resurrexit, sicut dixit, alleluia. Ora pro nobis Deum, alleluia. V. Gaude et laetare, Virgo Maria, alleluia. R. Quia surrexit Dominus vere, alleluia. — Oremus. Deus, qui per resurrectionem Filii tui, Domini nostri Iesu Christi, mundum laetificare dignatus es: praesta, quaesumus; ut per eius Genetricem Virginem Mariam perpetuae capiamus gaudia vitae. Per Christum Dominum nostrum. Amen. |
| 식사 전 기도 (`grace-before-meals`) | 라틴어 전통 기도문 「Benedic, Domine, nos」 | Benedic, Domine, nos et haec tua dona, quae de tua largitate sumus sumpturi. Per Christum Dominum nostrum. Amen. |
| 식사 후 기도 (`grace-after-meals`) | 라틴어 전통 기도문 「Agimus tibi gratias」 | Agimus tibi gratias, omnipotens Deus, pro universis beneficiis tuis, qui vivis et regnas in saecula saeculorum. Amen. — Fidelium animae, per misericordiam Dei, requiescant in pace. Amen. |
| 고백 기도 (`confiteor`) | 1570년 로마 미사 경본의 라틴어 「Confiteor」 (지금 미사에서 바치는 것보다 옛 형식) | Confiteor Deo omnipotenti, beatae Mariae semper Virgini, beato Michaeli Archangelo, beato Ioanni Baptistae, sanctis Apostolis Petro et Paulo, omnibus Sanctis, et vobis, fratres: quia peccavi nimis cogitatione, verbo et opere: mea culpa, mea culpa, mea maxima culpa. Ideo precor beatam Mariam semper Virginem, beatum Michaelem Archangelum, beatum Ioannem Baptistam, sanctos Apostolos Petrum et Paulum, omnes Sanctos, et vos, fratres, orare pro me ad Dominum Deum nostrum. Amen. |
| 통회 기도 (`act-of-contrition`) | 라틴어 전통 기도문 「Deus meus, ex toto corde」 | Deus meus, ex toto corde paenitet me omnium meorum peccatorum, eaque detestor, quia peccando, non solum poenas a te iuste statutas promeritus sum, sed praesertim quia offendi te, summum bonum, ac dignum qui super omnia diligaris. Ideo firmiter propono, adiuvante gratia tua, de cetero me non peccaturum peccandique occasiones proximas fugiturum. Amen. |

- 아침 기도와 저녁 기도는 한 편의 기도가 아니라 성무일도·미사 경본의 짧은 기도를 엮은 것이다. 「가톨릭 기도서」의 아침·저녁 기도와 구성이 다르다.
- 고백 기도는 1970년 이전 형식이다. 지금 미사에서 바치는 것과 성인 목록이 다르고 "소홀히 함"이 없다.
- 파티마 기도는 루치아 수녀(2005년 선종)가 전한 짧은 글이라 다른 기도처럼 "오래되어 권리가 끝난 글"이라고 단정하지 않는다.
- 지시문("성모송을 바쳐요." 등)은 원문에 없는 앱의 안내다.

## 2. 번역 검토

번역을 하지 않은 에이전트에게 원문과 번역만 주고 대조를 맡겼다. 뜻이 다르거나 빠진 곳(영광송의 주어, 성모 찬송의 *exsules*, *ut digni efficiamur*의 목적절, 부활 삼종기도의 *Quia*, 삼종기도 마침 기도의 *per passionem* 등)을 고쳤다. 사람이 검수한 것은 아니다.

## 3. 결과

| 항목 | 판정 | 결과 |
|---|---|---|
| 단위 테스트 | 통과 | 결과 폴더를 지우고 `allTests --no-build-cache` → 1241개, 실패 0, `scripts/test-counts.sh` OK(1232 → 1241) |
| 실기기 본문 | 통과 | Galaxy Z Fold7(SM-F966N, Android 17), 접은 화면 1080×2520. 15개를 하나씩 열어 끝까지 내리며 `uiautomator dump`의 글과 콘텐츠를 비교 — 모든 블록과 출처 안내가 보임. 이 뒤에 줄 나눔을 바꾸고 주님의 기도·사도신경·성모 찬송·삼종기도·부활 삼종기도·고백 기도를 다시 봤다 |
| 넘친 줄의 빈칸 | 고침 | 주님의 기도 셋째 줄 앞에 빈칸이 보였다(사용자 지적). 넘친 줄만 1em 들여 쓰는 규칙(#28) 때문이라 규칙을 없애고, 긴 줄을 뜻 단위로 나눴다 |
| 목록 | 통과 | "본문은 준비 중이에요" 부제가 없다 |
| 큰 글자 | 통과 | 기도문 배율 200%에서 삼종기도 첫 화면(줄을 나누기 전에는 주님의 기도도 봤다). 라벨이 글 위로 올라가고 잘림이 없다. 확인 뒤 100%로 되돌렸다 |
| 묵주기도 시작 화면 문구 | 통과 | "여기서는 기도 이름과 순서만 안내해요…"가 보인다(이 뒤에 "기도문"을 "주요 기도문"으로 다듬었다) |
| 로컬 파일 우선 | 단위 테스트만 | `PrayerLocalMergeTest`: 로컬 본문이 직접 옮긴 본문을 덮어쓰고 출처 안내가 사라진다 |
| 펼친 화면, 다크, TalkBack | **미확인** | |
| iOS 화면 | **미확인** | iOS는 시뮬레이터 단위 테스트만 돌렸다 |

스크린샷(`assets/prayer-texts/`): [기도 탭](assets/prayer-texts/android-home.png) · [주님의 기도](assets/prayer-texts/android-lords-prayer.png) · [삼종기도](assets/prayer-texts/android-angelus.png) · [성모 찬송 끝](assets/prayer-texts/android-hail-holy-queen-end.png) · [삼종기도 200%](assets/prayer-texts/android-angelus-200.png)

## 4. 사람이 확인할 것

- 지도 신부: 번역의 교리·표현, 원문 판본 대조, 아침·저녁 기도의 구성.
- 출시 전: 신자용 기도문을 펴낼 때는 교구 직권자의 허가가 필요할 수 있다(교회법 제826조 3항). 앱에도 해당하는지 교구에 묻는다.
- 신자는 외운 공식 기도문과 다른 글을 보게 된다. 출시 본문을 이 글로 할지, CBCK 승인본([05](05-cbck-license-request.md))을 기다릴지 정한다.
