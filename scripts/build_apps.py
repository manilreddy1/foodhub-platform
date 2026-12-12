"""Unified build script to compile all or individual FoodHub Android apps into dist/."""

from __future__ import annotations

import argparse
import os
import platform
import shutil
import subprocess
import sys
import time
from dataclasses import dataclass
from pathlib import Path

ROOT_DIR = Path(__file__).resolve().parent.parent
DEFAULT_OUTPUT_DIR = ROOT_DIR / "dist"


@dataclass(frozen=True)
class AppTarget:
    key: str
    aliases: tuple[str, ...]
    directory: str
    display_name: str
    apk_prefix: str


APPS: tuple[AppTarget, ...] = (
    AppTarget(
        key="customer",
        aliases=("c", "foodhub-customer"),
        directory="foodhub-customer",
        display_name="FoodHub Customer",
        apk_prefix="foodhub-customer",
    ),
    AppTarget(
        key="restaurant",
        aliases=("r", "merchant", "foodhub-restaurant-partner"),
        directory="foodhub-restaurant-partner",
        display_name="FoodHub Restaurant Partner",
        apk_prefix="foodhub-restaurant-partner",
    ),
    AppTarget(
        key="delivery",
        aliases=("d", "driver", "partner", "foodhub-delivery-partner"),
        directory="foodhub-delivery-partner",
        display_name="FoodHub Delivery Partner",
        apk_prefix="foodhub-delivery-partner",
    ),
    AppTarget(
        key="admin",
        aliases=("a", "foodhub-admin"),
        directory="foodhub-admin",
        display_name="FoodHub Admin Control Center",
        apk_prefix="foodhub-admin",
    ),
)


def resolve_targets(raw_targets: list[str]) -> list[AppTarget]:
    if not raw_targets or any(t.lower() == "all" for t in raw_targets):
        return list(APPS)

    lookup: dict[str, AppTarget] = {}
    for app in APPS:
        lookup[app.key] = app
        for alias in app.aliases:
            lookup[alias.lower()] = app

    selected: list[AppTarget] = []
    seen: set[str] = set()
    for raw in raw_targets:
        norm = raw.strip().lower()
        if norm not in lookup:
            valid = ", ".join(f"{a.key} ({'/'.join(a.aliases)})" for a in APPS)
            raise SystemExit(f"Unknown app target '{raw}'. Valid targets: all, {valid}")
        app = lookup[norm]
        if app.key not in seen:
            selected.append(app)
            seen.add(app.key)
    return selected


def find_apk(app_dir: Path, build_type: str) -> Path | None:
    apk_dir = app_dir / "app" / "build" / "outputs" / "apk" / build_type
    if not apk_dir.exists():
        return None
    candidates = sorted(apk_dir.glob("*.apk"), key=lambda p: p.stat().st_mtime, reverse=True)
    return candidates[0] if candidates else None


def build_app(
    app: AppTarget,
    build_type: str,
    clean: bool,
    no_cache: bool,
    run_tests: bool,
    output_dir: Path,
) -> tuple[bool, float, Path | None]:
    app_dir = ROOT_DIR / app.directory
    is_windows = platform.system().lower().startswith("win")
    gradle_cmd = str(app_dir / ("gradlew.bat" if is_windows else "gradlew"))

    if not is_windows and os.path.exists(gradle_cmd):
        os.chmod(gradle_cmd, os.stat(gradle_cmd).st_mode | 0o111)

    task = f"assemble{build_type.capitalize()}"
    cmd = [gradle_cmd]
    if clean:
        cmd.append("clean")
    cmd.append(task)
    if run_tests:
        cmd.append(f"test{build_type.capitalize()}UnitTest")
    if no_cache:
        cmd.append("--no-configuration-cache")

    print(f"\n{'=' * 72}")
    print(f"Building {app.display_name} ({app.directory}) [{build_type}]")
    print(f"Command: {' '.join(cmd)}")
    print(f"{'=' * 72}")

    start = time.time()
    result = subprocess.run(cmd, cwd=str(app_dir))
    elapsed = time.time() - start

    if result.returncode != 0:
        return False, elapsed, None

    built_apk = find_apk(app_dir, build_type)
    if not built_apk:
        print(f"[WARN] Build succeeded but no APK was found under {app_dir / 'app/build/outputs/apk' / build_type}")
        return False, elapsed, None

    output_dir.mkdir(parents=True, exist_ok=True)
    dest_apk = output_dir / f"{app.apk_prefix}-{build_type}.apk"
    shutil.copy2(built_apk, dest_apk)
    return True, elapsed, dest_apk


def install_apk(apk_path: Path, serial: str | None) -> bool:
    cmd = ["adb"]
    if serial:
        cmd.extend(["-s", serial])
    cmd.extend(["install", "-r", str(apk_path)])
    print(f"Installing {apk_path.name} -> {' '.join(cmd)}")
    res = subprocess.run(cmd)
    return res.returncode == 0


def main() -> int:
    parser = argparse.ArgumentParser(
        description="Build all FoodHub Android apps or a single selected app into dist/."
    )
    parser.add_argument(
        "targets",
        nargs="*",
        help="Apps to build: all (default), customer, restaurant, delivery, admin",
    )
    parser.add_argument(
        "--type",
        choices=("debug", "release"),
        default="debug",
        help="Build variant (default: debug)",
    )
    parser.add_argument("--clean", action="store_true", help="Run Gradle clean before assembling")
    parser.add_argument(
        "--test",
        action="store_true",
        help="Also run unit tests (testDebugUnitTest / testReleaseUnitTest)",
    )
    parser.add_argument(
        "--no-cache",
        action="store_true",
        help="Pass --no-configuration-cache to Gradle",
    )
    parser.add_argument(
        "--output",
        default=str(DEFAULT_OUTPUT_DIR),
        help="Output folder for collected APKs (default: ./dist)",
    )
    parser.add_argument(
        "--install",
        action="store_true",
        help="Install built APK(s) to connected Android device/emulator via adb",
    )
    parser.add_argument("--serial", default=None, help="Specific adb device serial for --install")
    parser.add_argument("--list", action="store_true", help="List available app targets and exit")

    args = parser.parse_args()

    if args.list:
        print("Available build targets:")
        for app in APPS:
            print(f"  - {app.key:<12} ({app.directory})  aliases: {', '.join(app.aliases)}")
        return 0

    targets = resolve_targets(args.targets)
    output_dir = Path(args.output).resolve()
    results: list[tuple[AppTarget, bool, float, Path | None]] = []
    install_ok = True

    for app in targets:
        google_services = ROOT_DIR / app.directory / "app" / "google-services.json"
        if not google_services.exists():
            print(
                f"[WARN] {google_services.relative_to(ROOT_DIR)} not found. "
                "Run `python scripts/setup_env.py` after configuring .env if the build fails."
            )
        ok, elapsed, dest_apk = build_app(
            app=app,
            build_type=args.type,
            clean=args.clean,
            no_cache=args.no_cache,
            run_tests=args.test,
            output_dir=output_dir,
        )
        if ok and dest_apk and args.install:
            if not install_apk(dest_apk, args.serial):
                print(f"[ERROR] Failed to install {dest_apk.name} via adb.")
                install_ok = False
                ok = False
        results.append((app, ok, elapsed, dest_apk))

    print(f"\n{'=' * 72}")
    print(f"BUILD SUMMARY -> Output folder: {output_dir}")
    print(f"{'=' * 72}")
    all_ok = install_ok
    for app, ok, elapsed, dest_apk in results:
        status = "SUCCESS" if ok else "FAILED"
        if not ok:
            all_ok = False
        size_mb = f"{dest_apk.stat().st_size / (1024 * 1024):.1f} MB" if dest_apk and dest_apk.exists() else "-"
        apk_str = str(dest_apk.relative_to(ROOT_DIR)) if dest_apk and dest_apk.is_relative_to(ROOT_DIR) else str(dest_apk or "-")
        print(f"  [{status:<7}] {app.display_name:<28} {elapsed:5.1f}s  {size_mb:>8}  {apk_str}")

    return 0 if all_ok else 1


if __name__ == "__main__":
    sys.exit(main())
