#!/usr/bin/env python3
"""기도문 텍스트 파일(content/prayers.local.txt)을 앱이 읽는 로컬 JSON으로 바꾼다.

형식(한 기도마다):
    ## lords-prayer            ← 기도 id(content/prayers.local.template.json의 id)
    본문 줄은 그대로 쓴다.       ← body
    > 응답 줄은 '>'로 시작한다.   ← response
    + 선창 줄은 '+'로 시작한다.   ← versicle
    * 지시문 줄은 '*'로 시작한다. ← rubric
빈 줄은 문단을 나눈다. 같은 종류의 연속된 줄은 한 블록으로 합친다(줄바꿈 유지).
'#'으로 시작하고 '##'이 아닌 줄은 메모로 보고 무시한다.

출력: shared/src/commonMain/composeResources/files/prayers.local.json (git에 올라가지 않음)
"""
import json
import pathlib
import sys

ROOT = pathlib.Path(__file__).resolve().parents[2]
SRC = ROOT / "content" / "prayers.local.txt"
TEMPLATE = ROOT / "content" / "prayers.local.template.json"
OUT = ROOT / "shared/src/commonMain/composeResources/files/prayers.local.json"
KINDS = {">": "response", "+": "versicle", "*": "rubric"}


def parse(text: str) -> dict[str, list[dict]]:
    prayers: dict[str, list[dict]] = {}
    current = None
    for raw in text.splitlines():
        line = raw.rstrip()
        if line.startswith("## "):
            current = line[3:].strip()
            prayers[current] = []
            continue
        if current is None or line.startswith("#"):
            continue
        blocks = prayers[current]
        if not line.strip():
            if blocks and blocks[-1].get("open"):
                blocks[-1]["open"] = False  # 빈 줄: 다음 줄은 새 블록
            continue
        kind, body = KINDS.get(line[0], "body"), line
        if kind != "body":
            body = line[1:].lstrip()
        if blocks and blocks[-1]["type"] == kind and blocks[-1].get("open"):
            blocks[-1]["text"] += "\n" + body
        else:
            blocks.append({"type": kind, "text": body, "open": True})
    for blocks in prayers.values():
        for b in blocks:
            b.pop("open", None)
    return prayers


def main() -> int:
    if not SRC.exists():
        print(f"{SRC.relative_to(ROOT)} 파일이 없다. content/prayers.local.example.txt를 복사해 채운다.", file=sys.stderr)
        return 1
    template = json.loads(TEMPLATE.read_text(encoding="utf-8"))
    known = {p["id"] for p in template["prayers"]}
    parsed = parse(SRC.read_text(encoding="utf-8"))
    unknown = sorted(set(parsed) - known)
    if unknown:
        print("모르는 id(건너뜀): " + ", ".join(unknown), file=sys.stderr)
    for p in template["prayers"]:
        p["blocks"] = parsed.get(p["id"], [])
    OUT.parent.mkdir(parents=True, exist_ok=True)
    OUT.write_text(json.dumps(template, ensure_ascii=False, indent=1) + "\n", encoding="utf-8")
    filled = sum(1 for p in template["prayers"] if p["blocks"])
    print(f"{filled}/{len(template['prayers'])}개 기도에 본문을 넣었다 → {OUT.relative_to(ROOT)}")
    return 0


if __name__ == "__main__":
    sys.exit(main())
