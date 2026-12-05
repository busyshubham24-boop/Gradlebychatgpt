#!/usr/bin/env python3
"""Generate mobile-ready SKYLINE RUSH assets through the Tripo API v3."""
import argparse, json, os, pathlib, sys, time, urllib.error, urllib.request

BASE = "https://openapi.tripo3d.ai/v3"
MODEL = "tripo-v3.1"
TIMEOUT_SECONDS = 900
RUNNER_PROMPT = (
    "A full-body original high-detail cartoon 3D streetwear parkour runner character, "
    "young adult stylized game hero, oversized teal hoodie with coral and warm yellow "
    "trim, dark tapered joggers, chunky white and coral sneakers, compact cross-body "
    "utility backpack, short textured dark hair, expressive friendly confident face. "
    "Neutral A-pose with arms slightly away from torso and feet separated for clean "
    "humanoid rigging. Clear silhouette, polished hand-painted PBR textures, clean "
    "topology, no text, no logos, no brands, no props, single character, centered."
)
ENVIRONMENT_PROMPT = (
    "A modular high-detail cartoon 3D futuristic rooftop skybridge environment for an "
    "original mobile endless runner. Broad elevated three-lane running platform, "
    "stylized distant skyline, colorful rooftop machinery, teal and coral safety "
    "markings, warm sunlight, playful chunky shapes, hand-painted PBR materials. "
    "No characters, no readable text, no logos, no brand references."
)

def request_json(path, api_key, payload=None):
    data = None if payload is None else json.dumps(payload).encode("utf-8")
    req = urllib.request.Request(BASE + path, data=data, headers={
        "Authorization": "Bearer " + api_key,
        "Content-Type": "application/json",
    }, method="GET" if payload is None else "POST")
    try:
        with urllib.request.urlopen(req, timeout=90) as response:
            result = json.loads(response.read().decode("utf-8"))
    except urllib.error.HTTPError as error:
        detail = error.read().decode("utf-8", errors="replace")
        raise RuntimeError(f"Tripo HTTP {error.code}: {detail[:1000]}") from error
    if result.get("code", 0) not in (0, None):
        raise RuntimeError("Tripo API error: " + json.dumps(result)[:1200])
    return result.get("data", result)

def poll(task_id, api_key, label):
    deadline = time.monotonic() + TIMEOUT_SECONDS
    while time.monotonic() < deadline:
        task = request_json("/tasks/" + task_id, api_key)
        status, progress = task.get("status", "unknown"), task.get("progress", 0)
        print(f"{label}: {status} ({progress}%)", flush=True)
        if status == "success": return task
        if status in ("failed", "cancelled", "banned"):
            raise RuntimeError(f"{label} task ended with status {status}: {task}")
        time.sleep(2)
    raise TimeoutError(f"{label} did not finish within {TIMEOUT_SECONDS} seconds")

def download(url, destination):
    req = urllib.request.Request(url, headers={"User-Agent": "SkylineRushAssetBuilder/1.0"})
    with urllib.request.urlopen(req, timeout=180) as response:
        payload = response.read()
    if len(payload) < 1024 or payload[:4] != b"glTF":
        raise RuntimeError(f"Downloaded file is not a valid GLB: {destination}")
    destination.parent.mkdir(parents=True, exist_ok=True)
    destination.write_bytes(payload)
    print(f"Saved {destination} ({len(payload):,} bytes)", flush=True)

def output_model_url(task):
    output = task.get("output", {})
    url = output.get("model_url")
    if not url:
        urls = output.get("model_urls")
        if isinstance(urls, dict): url = next(iter(urls.values()), None)
        elif isinstance(urls, list) and urls:
            first = urls[0]
            url = first.get("url") if isinstance(first, dict) else first
    if not url: raise RuntimeError("Tripo returned no model_url/model_urls")
    return url

def generate(prompt, api_key, label):
    result = request_json("/generation/text-to-model", api_key, {
        "prompt": prompt, "model": MODEL, "texture": True,
        "pbr": True, "texture_quality": "detailed"
    })
    task_id = result.get("task_id")
    if not task_id: raise RuntimeError(f"{label}: no task_id returned: {result}")
    print(f"{label} generation task: {task_id}", flush=True)
    return task_id, poll(task_id, api_key, label)

def rig_runner(task_id, api_key, base_task):
    try:
        check = request_json("/animations/rig-check", api_key, {"input": task_id})
        if not check.get("riggable", False):
            print("Rig check says not riggable; retaining static model.", flush=True)
            return base_task
        rig = request_json("/animations/rig", api_key, {
            "input": task_id, "rig_type": check.get("rig_type", "biped"), "spec": "mixamo"
        })
        rig_id = rig.get("task_id")
        if not rig_id: raise RuntimeError("Rig request returned no task_id")
        rigged = poll(rig_id, api_key, "Runner rigging")
        retarget = request_json("/animations/retarget", api_key, {
            "input": rig_id, "animations": ["preset:idle", "preset:walk", "preset:run"]
        })
        retarget_id = retarget.get("task_id")
        if not retarget_id: raise RuntimeError("Retarget request returned no task_id")
        return poll(retarget_id, api_key, "Runner animation retarget")
    except Exception as error:
        print(f"WARNING: rig/animation processing failed; using base runner: {error}", flush=True)
        return base_task

def main():
    parser = argparse.ArgumentParser()
    parser.add_argument("--output-dir", required=True)
    parser.add_argument("--skip-environment", action="store_true")
    args = parser.parse_args()
    api_key = os.environ.get("TRIPO_API_KEY", "").strip()
    if not api_key:
        raise SystemExit("Missing TRIPO_API_KEY environment variable; add it as a GitHub Actions secret.")
    output_dir = pathlib.Path(args.output_dir)
    output_dir.mkdir(parents=True, exist_ok=True)
    manifest = {"provider": "Tripo API v3", "model": MODEL, "assets": {}}
    runner_id, runner_base = generate(RUNNER_PROMPT, api_key, "Runner")
    runner_final = rig_runner(runner_id, api_key, runner_base)
    download(output_model_url(runner_final), output_dir / "runner.glb")
    manifest["assets"]["runner"] = {
        "source_task": runner_id,
        "rigged_or_animated": runner_final is not runner_base,
        "file": "runner.glb"
    }
    if not args.skip_environment:
        environment_id, environment_task = generate(ENVIRONMENT_PROMPT, api_key, "Rooftop environment")
        download(output_model_url(environment_task), output_dir / "rooftop_environment.glb")
        manifest["assets"]["rooftop_environment"] = {
            "source_task": environment_id, "file": "rooftop_environment.glb"
        }
    (output_dir / "tripo_manifest.json").write_text(
        json.dumps(manifest, indent=2) + "\n", encoding="utf-8"
    )
    print("Tripo asset generation completed.", flush=True)

if __name__ == "__main__":
    try: main()
    except Exception as error:
        print("ERROR:", error, file=sys.stderr)
        sys.exit(1)
