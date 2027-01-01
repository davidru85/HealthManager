#!/usr/bin/env python3
"""Recurring provider check (docs/tasks/P19.md section 2): run it every two days during development.

It reports a stable Gemini Flash-Lite model newer than the configured one, and whether the configured OpenRouter
model is still free and answers with no data collection and zero retention (or which ones do). Keys come from local.properties and are never printed; the
only text sent is an invented one. Exit code: 0 nothing to do, 10 something changed, 1 a check failed.

    python3 tools/check-ai-models.py
    python3 tools/check-ai-models.py --self-test
"""
import json
import pathlib
import re
import sys
import urllib.error
import urllib.request

GEMINI_MODEL = "gemini-3.5-flash-lite"
OPENROUTER_MODEL = "z-ai/glm-5.3:free"
FLASH_LITE = re.compile(r"^gemini-(\d+(?:\.\d+)?)-flash-lite$")
ROOT = pathlib.Path(__file__).resolve().parent.parent


def version(model):
    match = FLASH_LITE.match(model)
    return tuple(int(part) for part in match.group(1).split(".")) if match else None


def newer_flash_lite(models, current=GEMINI_MODEL):
    """Stable Flash-Lite models above [current], newest first; previews and aliases never count."""
    found = [m for m in models if version(m) and version(m) > version(current)]
    return sorted(found, key=version, reverse=True)


def openrouter_changed(working, current=OPENROUTER_MODEL):
    return current not in working


def key(name):
    for line in (ROOT / "local.properties").read_text(encoding="utf-8").splitlines():
        field, _, value = line.partition("=")
        if field.strip() == name and value.strip() and not value.strip().startswith("REPLACE"):
            return value.strip()
    return None


def call(url, headers=None, body=None):
    request = urllib.request.Request(
        url,
        data=None if body is None else json.dumps(body).encode(),
        headers={"Content-Type": "application/json", **(headers or {})},
    )
    try:
        with urllib.request.urlopen(request, timeout=60) as response:
            return response.status, json.load(response)
    except urllib.error.HTTPError as error:
        return error.code, {}
    except (OSError, ValueError):
        return 0, {}


def check_gemini():
    secret = key("GEMINI_API_KEY")
    if not secret:
        print("Gemini: no key, not checked")
        return 1
    status, data = call(
        "https://generativelanguage.googleapis.com/v1beta/models?pageSize=1000", {"x-goog-api-key": secret}
    )
    if status != 200:
        print(f"Gemini: model list failed, HTTP {status}")
        return 1
    names = [m["name"].removeprefix("models/") for m in data.get("models", [])]
    newer = newer_flash_lite(names)
    if GEMINI_MODEL not in names:
        print(f"Gemini: {GEMINI_MODEL} is no longer listed")
        return 10
    print(f"Gemini: newer than {GEMINI_MODEL}: {', '.join(newer) or 'none'}")
    return 10 if newer else 0


def check_openrouter():
    secret = key("OPENROUTER_API_KEY")
    if not secret:
        print("OpenRouter: no key, not checked")
        return 1
    zdr_status, zdr_data = call("https://openrouter.ai/api/v1/endpoints/zdr")
    status, data = call("https://openrouter.ai/api/v1/models")
    if status != 200 or zdr_status != 200:
        print(f"OpenRouter: model list failed, HTTP {status}/{zdr_status}")
        return 1
    zdr = {e.get("model_id") for e in zdr_data.get("data", [])}
    free = [
        m["id"]
        for m in data.get("data", [])
        if m["id"] in zdr
        and m.get("architecture", {}).get("output_modalities") == ["text"]
        and float(m.get("pricing", {}).get("prompt") or 0) == 0
        and float(m.get("pricing", {}).get("completion") or 0) == 0
    ]
    working = []
    for model in free:
        status, answer = call(
            "https://openrouter.ai/api/v1/chat/completions",
            {"Authorization": f"Bearer {secret}"},
            {
                "model": model,
                "messages": [{"role": "user", "content": "Reply with the word ready."}],
                "provider": {"data_collection": "deny", "zdr": True},
                "max_tokens": 100,
            },
        )
        text = ((answer.get("choices") or [{}])[0].get("message") or {}).get("content")
        print(f"OpenRouter: {model}: HTTP {status}{' answered' if text else ''}")
        if text:
            working.append(model)
    print(f"OpenRouter: free private models that answer: {', '.join(working) or 'none'} (of {len(free)} listed)")
    if openrouter_changed(working):
        print(f"OpenRouter: {OPENROUTER_MODEL} no longer answers as a free private model")
        return 10
    return 0


def self_test():
    names = [
        "gemini-3.5-flash-lite",
        "gemini-3.1-flash-lite",
        "gemini-3.9-flash-lite-preview",
        "gemini-flash-lite-latest",
        "gemini-3.8-flash",
        "gemini-3.10-flash-lite",
        "gemini-4-flash-lite",
    ]
    assert newer_flash_lite(names) == ["gemini-4-flash-lite", "gemini-3.10-flash-lite"]
    assert newer_flash_lite(["gemini-3.5-flash-lite"]) == []
    assert openrouter_changed([]) and openrouter_changed(["other:free"])
    assert not openrouter_changed(["other:free", OPENROUTER_MODEL])
    print("self-test: PASS")


def main():
    if "--self-test" in sys.argv:
        self_test()
        return 0
    results = [check_gemini(), check_openrouter()]
    return 1 if 1 in results else max(results)


if __name__ == "__main__":
    sys.exit(main())
