"""Forward App Server messages and invoke the two approved workspace skills."""

import json
import os
from pathlib import Path
import subprocess
import sys
from threading import Event, Thread


SKILLS = ("guicedee-inject", "jwebmp-core")
DISCOVERY_ID = "guiced-apm-workspace-skills"


def send(channel, message):
    channel.write(json.dumps(message) + "\n")
    channel.flush()


def relay_output(process, trace, discovery, ready):
    try:
        for line in process.stdout:
            message = json.loads(line)
            if message.get("id") == DISCOVERY_ID:
                discovery.update(message)
                ready.set()
                continue
            trace.write(line)
            trace.flush()
            sys.stdout.write(line)
            sys.stdout.flush()
    finally:
        ready.set()


def skill_inputs(workspace, response):
    entries = response.get("result", {}).get("data", [])
    if len(entries) != 1 or Path(entries[0]["cwd"]).resolve() != workspace:
        raise RuntimeError("App Server did not return skill discovery for the worker workspace.")

    inputs = []
    for name in SKILLS:
        path = workspace / ".agents" / "skills" / name / "SKILL.md"
        if not path.is_file() or not path.resolve().is_relative_to(workspace):
            raise RuntimeError(f"Missing workspace skill {name}.")
        matches = [
            skill for skill in entries[0]["skills"]
            if skill["name"] in (name, f"{name}:{name}") and skill["enabled"] and skill.get("scope") == "repo"
            and Path(skill["path"]).resolve() == path.resolve()
        ]
        if len(matches) != 1:
            raise RuntimeError(f"Expected one enabled repository skill at {path}.")
        inputs.append({"type": "skill", "name": matches[0]["name"], "path": str(path)})
    return inputs


def server_command(hosted):
    command = [
        "codex", "app-server", "-c", 'model="gpt-6.2-sol"', "-c", 'model_reasoning_effort="medium"',
        "-c", 'shell_environment_policy.exclude=["OPENAI_API_KEY","CODEX_API_KEY","SYMPHONY_ACTIONS_TOKEN"]',
    ]
    if hosted:
        command.extend([
            "-c", 'model_provider="symphony_api"',
            "-c", 'model_providers.symphony_api.name="OpenAI"',
            "-c", 'model_providers.symphony_api.base_url="https://api.openai.com/v1"',
            "-c", 'model_providers.symphony_api.env_key="OPENAI_API_KEY"',
            "-c", 'model_providers.symphony_api.wire_api="responses"',
            "-c", 'model_providers.symphony_api.requires_openai_auth=false',
        ])
    return command


def main():
    workspace = Path.cwd().resolve()
    command = server_command(bool(os.environ.get("SYMPHONY_CYCLE_OWNED_ITEM")))
    discovery = {}
    ready = Event()
    inputs = None
    with open(os.environ["SYMPHONY_PILOT_TRANSCRIPT"], "w", encoding="utf-8") as trace, subprocess.Popen(
        command, stdin=subprocess.PIPE, stdout=subprocess.PIPE, text=True, encoding="utf-8"
    ) as process:
        reader = Thread(target=relay_output, args=(process, trace, discovery, ready), daemon=True)
        reader.start()
        try:
            for line in sys.stdin:
                request = json.loads(line)
                if request.get("method") == "turn/start" and inputs is None:
                    send(process.stdin, {
                        "id": DISCOVERY_ID, "method": "skills/list",
                        "params": {"cwds": [str(workspace)], "forceReload": True},
                    })
                    if not ready.wait(timeout=10):
                        raise RuntimeError("App Server skill discovery timed out.")
                    inputs = skill_inputs(workspace, discovery)
                    print("Invoking pinned workspace skills: " + ", ".join(item["name"] for item in inputs),
                          file=sys.stderr, flush=True)
                    request["params"]["input"].extend(inputs)
                send(process.stdin, request)
        finally:
            process.stdin.close()
            try:
                process.wait(timeout=5)
            except subprocess.TimeoutExpired:
                process.kill()
                process.wait()
            reader.join(timeout=5)


if __name__ == "__main__":
    main()
