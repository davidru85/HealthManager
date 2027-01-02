#!/usr/bin/env python3
"""Quality check of the report prompts against real providers (docs/tasks/P19.md, P19-30).

It sends the invented payloads of tools/ai-fixtures, composed with the active prompts, and checks that each
answer parses, keeps the limits of output.txt, states no number that is not in the data or the general guidance
and uses no medical wording. It never reads real data, never prints a key and writes the reports outside the
repository. The owner runs it: it spends their quota.

    python3 tools/evaluate-ai-prompts.py                                    # every provider, Spanish
    python3 tools/evaluate-ai-prompts.py --language "English (United States)" --native-language "English (United States)" --provider openai
    python3 tools/evaluate-ai-prompts.py --self-test
"""
import argparse
import json
import pathlib
import re
import sys
import tempfile
import urllib.error
import urllib.request

ROOT = pathlib.Path(__file__).resolve().parent.parent
PROMPTS = ROOT / "core/ai/src/main/resources/prompts"
FIXTURES = ROOT / "tools/ai-fixtures"
GEMINI_MODEL = "gemini-3.5-flash-lite"
OPENAI_MODEL = "gpt-6-luna"
OPENROUTER_MODEL = "deepseek/deepseek-v4.1-flash-1214"
TOPICS = ["steps", "calories", "sleep", "stages", "heart_rate", "exercise", "weight", "routine", "connection"]
LIMITS = {"headline": 80, "assessment": 700}
SUMMARY_LIMIT = 200
SUMMARY_SENTENCES = 2
ITEMS = {"wentWell": ("title", "text"), "toImprove": ("title", "text", "advice")}
ITEM_LIMITS = {"title": 50, "text": 200, "advice": 220}
BANNED = [
    "diagnos", "disease", "disorder", "insomnia", "apnea", "apnoea", "arrhythmia", "score", "medication",
    "diagnóstic", "enfermedad", "trastorno", "insomnio", "apnea", "arritmia", "puntuación", "medicamento",
]
# A cause stated as a cause. "May be related" and "changed together" are the allowed forms; these are not.
CAUSAL = [
    "because of", "caused by", "causes your", "made you", "that is why you", "led to your", "due to your",
    "results from your", "por culpa de", "debido a tu", "provoca", "ha causado", "hace que", "por eso estás",
    "consecuencia de", " porque ", " a causa de ", " te hace ",
]
# Advice with no finding beside it would be invented; these openers claim a habit the data never showed.
UNSUPPORTED = ["you should always", "everyone should", "you must", "debes siempre", "todo el mundo debe", "tienes que"]
# Every letter Spanish can carry a diacritic on: the five vowels with an acute accent, the diaeresis, the ñ and
# the upper-case forms. A model that writes "pingüino" but no other accent is still writing Spanish properly, and
# one that writes "Dormiste mas" is not, so the check must see both.
ACCENTED = re.compile("[áéíóúüñÁÉÍÓÚÜÑ]")

SLEEP = "reference/sleep.txt"
ACTIVITY = "reference/activity.txt"
REFERENCES = {
    "dashboard": [SLEEP, ACTIVITY], "trend_sleep": [SLEEP], "sleep_night": [SLEEP],
    "trend_exercise": [ACTIVITY], "exercise_session": [ACTIVITY],
}
NUMBER = re.compile(r"\d+(?:[.,]\d+)*")
# A whole hour is how an hourly bucket, or the gap between two, is written.
FULL_HOUR = re.compile(r"\b(?:[01]?\d|2[0-4]):00\b")


def prompt_for(name, language, data, native="español (España)"):
    folder = PROMPTS / (PROMPTS / "active.txt").read_text().strip()

    def read(file):
        return (folder / file).read_text().strip()

    parts = [read("base.txt").replace("{language}", language), read(f"screens/{name.replace('_', '-')}.txt")]
    parts += [read(file) for file in REFERENCES.get(name, [])]
    parts.append(read("output.txt"))
    order = read("language.txt").replace("{language}", language).replace("{nativeLanguage}", native)
    return "\n\n".join(parts) + "\n\nDATA:\n" + json.dumps(data, separators=(",", ":")) + "\n\n" + order


def forms(value):
    """The ways a data value may be written: 80.4 or 80,4; 7,857 or 7.857; 352 minutes as 5 h 52 min."""
    found = set()
    if isinstance(value, bool):
        return found
    if isinstance(value, (int, float)):
        number = abs(value)
        found.add(f"{number:g}")
        if number == int(number):
            whole = int(number)
            found |= {str(whole), f"{whole:,}", f"{whole:,}".replace(",", "."), str(whole // 60), str(whole % 60)}
        else:
            found |= {f"{number:.1f}", f"{number:.1f}".replace(".", ",")}
        if isinstance(value, float):
            found |= {f"{number:.1f}", f"{number:.1f}".replace(".", ",")}
    elif isinstance(value, str):
        for token in NUMBER.findall(value):
            found |= {token, str(int(token)) if token.isdigit() else token}
    elif isinstance(value, dict):
        for item in value.values():
            found |= forms(item)
    elif isinstance(value, list):
        for item in value:
            found |= forms(item)
    return found


def problems(answer, data, guidance, language):
    """What is wrong with one answer; an empty list is a pass."""
    match = re.search(r"\{.*\}", answer, re.S)
    try:
        report = json.loads(match.group(0)) if match else None
    except ValueError:
        report = None
    if not isinstance(report, dict) or not report.get("headline") or not report.get("assessment"):
        return ["the answer is not a report"]
    summary = (report.get("summary") or "").strip()
    if not summary:
        return ["the answer has no summary"]
    found = []
    findings = report.get("findings", [])
    if len(findings) > 4:
        found.append(f"{len(findings)} findings")
    for name in ITEMS:
        if len(report.get(name, [])) > 3:
            found.append(f"{len(report[name])} items in {name}")
    texts = []

    def text(where, value, limit, sentence=False):
        value = value or ""
        texts.append(value)
        if sentence and value and not value.rstrip().endswith((".", "!", "?", "…", ")")):
            found.append(f"a sentence is cut off: {value[-40:]}")
        if len(value) > limit:
            found.append(f"{where} has {len(value)} characters of {limit}")

    for key, limit in LIMITS.items():
        text(key, report.get(key), limit, sentence=key == "assessment")
    text("summary", summary, SUMMARY_LIMIT, sentence=True)
    sentences = [part for part in re.split(r"(?<=[.!?…])\s+", summary) if part.strip()]
    if len(sentences) > SUMMARY_SENTENCES:
        found.append(f"the summary has {len(sentences)} sentences of {SUMMARY_SENTENCES}")
    for finding in findings:
        text("a finding title", finding.get("title"), 40)
        text("a finding text", finding.get("text"), 220, sentence=True)
        if finding.get("topic") not in TOPICS:
            found.append(f"unknown topic {finding.get('topic')}")
    for name, fields in ITEMS.items():
        for item in report.get(name, []):
            for field in fields:
                text(f"a {name} {field}", item.get(field), ITEM_LIMITS[field], sentence=field != "title")
    for key in ("reference", "missing"):
        texts.append(report.get(key) or "")
    written = " ".join(texts)
    allowed = forms(data) | forms(guidance) | {str(n) for n in range(0, 11)} | {"30"}
    unknown = sorted({n for n in NUMBER.findall(FULL_HOUR.sub(" ", written)) if n not in allowed and n.lstrip("0") not in allowed})
    if unknown:
        found.append(f"numbers not in the data: {', '.join(unknown)}")
    words = [w for w in BANNED if w in written.lower()]
    if words:
        found.append(f"medical wording: {', '.join(sorted(set(words)))}")
    lower = written.lower()
    causes = [phrase for phrase in CAUSAL if phrase in lower]
    if causes:
        found.append(f"a causal claim: {', '.join(sorted(set(causes)))}")
    forced = [phrase for phrase in UNSUPPORTED if phrase in lower]
    if forced:
        found.append(f"advice the data does not support: {', '.join(sorted(set(forced)))}")
    # Advice has to hang from a finding: an improvement with neither text nor a finding above it is invented.
    if report.get("toImprove") and not findings:
        found.append("advice without any finding to support it")
    if language.startswith("Spanish") and len(written) > 200 and not ACCENTED.search(written):
        found.append("Spanish written without accents")
    return found


def key(name):
    for line in (ROOT / "local.properties").read_text(encoding="utf-8").splitlines():
        field, _, value = line.partition("=")
        if field.strip() == name and value.strip() and not value.strip().startswith("REPLACE"):
            return value.strip()
    return None


def schema(strict):
    def obj(properties, required):
        return {"type": "object", "properties": properties, "required": required, "additionalProperties": False}

    def string():
        return {"type": "string"}

    def choice(values):
        return {"type": "string", "enum": values}

    def items(*names):
        entry = obj({name: string() for name in names}, list(names))
        return {"type": "array", "items": entry, "minItems": 0, "maxItems": 3}

    finding = obj(
        {"topic": choice(TOPICS), "title": string(), "text": string(),
         "versusUsual": choice(["higher", "same", "lower", "unknown"])},
        ["topic", "title", "text", "versusUsual"],
    )
    optional = {"type": ["string", "null"] if strict else "string"}
    properties = {
        "headline": string(), "summary": string(), "assessment": string(),
        **{name: items(*fields) for name, fields in ITEMS.items()},
        "findings": {"type": "array", "items": finding, "minItems": 0, "maxItems": 4},
        "reference": optional, "missing": optional,
    }
    required = ["headline", "summary", "assessment", "wentWell", "toImprove", "findings"]
    return obj(properties, list(properties) if strict else required)


def post(url, headers, body):
    request = urllib.request.Request(
        url, data=json.dumps(body).encode(), headers={"Content-Type": "application/json", **headers}
    )
    try:
        with urllib.request.urlopen(request, timeout=240) as response:
            return response.status, json.load(response)
    except urllib.error.HTTPError as error:
        return error.code, {}
    except (OSError, ValueError):
        return 0, {}


def ask_gemini(secret, prompt):
    status, data = post(
        f"https://generativelanguage.googleapis.com/v1beta/models/{GEMINI_MODEL}:generateContent",
        {"x-goog-api-key": secret},
        {"contents": [{"parts": [{"text": prompt}]}],
         "generationConfig": {"responseMimeType": "application/json", "responseJsonSchema": schema(False)}},
    )
    if status != 200:
        return status, ""
    parts = data["candidates"][0]["content"]["parts"]
    return status, "".join(part.get("text", "") for part in parts)


def ask_chat(url, model, secret, prompt, extra=None):
    body = {"model": model, "messages": [{"role": "user", "content": prompt}],
            "response_format": {"type": "json_schema", "json_schema":
                                {"name": "health_report", "strict": True, "schema": schema(True)}}}
    body.update(extra or {})
    status, data = post(url, {"Authorization": f"Bearer {secret}"}, body)
    choices = data.get("choices") if status == 200 else None
    return status, (choices[0]["message"].get("content") or "") if choices else ""


def ask_openai(secret, prompt):
    return ask_chat("https://api.openai.com/v1/chat/completions", OPENAI_MODEL, secret, prompt)


def ask_openrouter(secret, prompt):
    return ask_chat("https://openrouter.ai/api/v1/chat/completions", OPENROUTER_MODEL, secret, prompt,
                    {"provider": {"data_collection": "deny", "zdr": True, "require_parameters": True},
                     "reasoning": {"effort": "low"}})


PROVIDERS = {"gemini": ("GEMINI_API_KEY", ask_gemini), "openai": ("CHATGPT_API_KEY", ask_openai),
             "openrouter": ("OPENROUTER_API_KEY", ask_openrouter)}


def self_test():
    data = {"sleep": [{"asleepMinutes": 352, "bedTime": "00:20"}], "weight": [{"value": 80.4}], "steps": 7857}
    good = {
        "headline": "Dormiste 5 h 52 min", "summary": "Dormiste menos de lo habitual.",
        "assessment": "Te acostaste a las 00:20.",
        "wentWell": [{"title": "Bien", "text": "80,4 kg y 7.857 pasos."}], "toImprove": [], "findings": [],
    }
    bad = {
        "headline": "x" * 81, "summary": "Una. Dos. Tres.",
        "assessment": "Tienes insomnio.",
        "toImprove": [{"title": "t", "text": "Dormiste 999 minutos.", "advice": "Descansa"}],
        "findings": [{"topic": "mood", "title": "t", "text": "x."}],
    }
    assert problems(json.dumps(good), data, "", "Spanish (Spain)") == []
    found = " | ".join(problems("```json\n" + json.dumps(bad) + "\n```", data, "", "Spanish (Spain)"))
    for expected in ("81 characters", "insomnio", "999", "unknown topic mood", "cut off: Descansa"):
        assert expected in found, found
    assert "3 sentences of 2" in found, found
    for broken, expected in (
        ({"summary": "", "assessment": "a."}, "no summary"),
        ({"summary": "x" * 201}, "201 characters of 200"),
        ({"summary": "Una frase sin punto"}, "cut off"),
    ):
        case = dict(good, **broken)
        assert expected in " ".join(problems(json.dumps(case), data, "", "Spanish (Spain)")), case
    assert problems("You slept well.", data, "", "English") == ["the answer is not a report"]
    # Spanish needs a diacritic somewhere, and the diaeresis and upper-case forms count as one: a text with only
    # "pingüino" is written properly, and a long text with no accent at all is what the check exists to catch.
    long_text = ("Dormiste menos de lo habitual y te acostaste tarde, aunque el pinguino no importa aqui, "
                 "y manana sera otro dia con mas calma que este, sin prisa y sin excusas de ningun tipo, "
                 "porque el descanso tambien se construye con constancia y con horas de sueno.")
    assert len(long_text) > 200, len(long_text)
    assert "without accents" in " ".join(
        problems(json.dumps(dict(good, summary="Sin tildes.", assessment=long_text)), data, "", "Spanish (Spain)"))
    accented = dict(good, summary="Un pingüino.", assessment="Dormiste menos de lo habitual. " * 7 + "Pingüino.")
    assert "without accents" not in " ".join(problems(json.dumps(accented), data, "", "Spanish (Spain)"))
    # One failing answer per rule family: a cause stated as a cause, forced advice, and advice with no finding.
    causal = dict(good, assessment="Dormiste poco porque te acostaste tarde.")
    assert "causal claim" in " ".join(problems(json.dumps(causal), data, "", "Spanish (Spain)")), causal
    forced = dict(good, toImprove=[{"title": "t", "text": "Te acuestas tarde.",
                                    "advice": "Tienes que acostarte a las 22:00 siempre."}])
    assert "does not support" in " ".join(problems(json.dumps(forced), data, "", "Spanish (Spain)")), forced
    orphan = dict(good, findings=[], toImprove=[{"title": "t", "text": "Te acuestas tarde.",
                                                 "advice": "Prueba a cenar antes."}])
    assert "advice without any finding" in " ".join(problems(json.dumps(orphan), data, "", "Spanish (Spain)")), orphan
    # The allowed forms of the same ideas must stay passing.
    related = dict(good, assessment="Puede que el acostarte tarde se relacione con dormir menos.")
    assert problems(json.dumps(related), data, "", "Spanish (Spain)") == [], related
    timed = {"stepsHourly": [{"hour": 19, "count": 5}], "change": -1.0}
    fine = {
        "headline": "h", "summary": "Bajó un poco.", "assessment": "De 19:00 a 20:00 bajó 1,0 kg.",
        "findings": [{"topic": "steps", "title": "t", "text": "Entre las 10:00 y las 12:00."}],
    }
    assert problems(json.dumps(fine), timed, "", "English") == [], problems(json.dumps(fine), timed, "", "English")
    cut = {"headline": "h", "summary": "Un día tranquilo.", "assessment": "a.",
           "findings": [{"topic": "steps", "title": "t", "text": "Un pico aislado,"}]}
    assert problems(json.dumps(cut), {}, "", "English") == ["a sentence is cut off: Un pico aislado,"]
    names = sorted(path.stem for path in FIXTURES.glob("*.json"))
    assert len(names) == 13, names
    for name in names:
        composed = prompt_for(name, "English", json.loads((FIXTURES / f"{name}.json").read_text()))
        assert "{language}" not in composed and "{nativeLanguage}" not in composed
    print("self-test passed")
    return 0


def main():
    parser = argparse.ArgumentParser(description=__doc__.splitlines()[0])
    parser.add_argument("--language", default="Spanish (Spain)")
    parser.add_argument("--native-language", default="español (España)", help="--language in its own words")
    parser.add_argument("--provider", choices=sorted(PROVIDERS), action="append")
    parser.add_argument("--self-test", action="store_true")
    arguments = parser.parse_args()
    if arguments.self_test:
        return self_test()
    out = pathlib.Path(tempfile.mkdtemp(prefix="ai-reports-"))
    guidance = [(PROMPTS / "v2" / file).read_text() for file in (SLEEP, ACTIVITY)]
    failed = 0
    for provider in arguments.provider or sorted(PROVIDERS):
        key_name, ask = PROVIDERS[provider]
        secret = key(key_name)
        if not secret:
            print(f"{provider}: no {key_name}, not checked")
            failed += 1
            continue
        for path in sorted(FIXTURES.glob("*.json")):
            data = json.loads(path.read_text())
            status, answer = ask(secret, prompt_for(path.stem, arguments.language, data, arguments.native_language))
            if status == 200:
                found = problems(answer, data, guidance, arguments.language)
                (out / f"{provider}-{path.stem}.json").write_text(answer, encoding="utf-8")
            else:
                found = [f"HTTP {status}"]
            failed += bool(found)
            print(f"{'FAIL' if found else 'PASS'} {provider} {path.stem}" + "".join(f"\n     {p}" for p in found))
    print(f"\nReports: {out}\nFailures: {failed}")
    return 1 if failed else 0


if __name__ == "__main__":
    sys.exit(main())
