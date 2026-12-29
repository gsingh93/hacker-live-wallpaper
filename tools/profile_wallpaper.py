#!/usr/bin/env python3
# SPDX-License-Identifier: GPL-3.0-only
"""Sample a running Beta wallpaper over ADB without changing device settings."""

import argparse
import re
import subprocess
import time

PACKAGE = "com.gulshansingh.hackerlivewallpaper.beta"


def shell(*args):
    result = subprocess.run(
        ["adb", "shell", *args], capture_output=True, text=True, timeout=30
    )
    if result.returncode:
        detail = result.stderr.strip() or result.stdout.strip()
        raise RuntimeError(detail or f"ADB command failed for {args[0]}")
    return result.stdout.strip()


def process_sample(pid):
    # Linux proc_pid_stat fields 14, 15 and 22. The name in parentheses can contain spaces.
    stat = shell("run-as", PACKAGE, "cat", f"/proc/{pid}/stat")
    fields = stat.rsplit(")", 1)[1].split()
    return time.monotonic(), int(fields[11]) + int(fields[12]), fields[19]


def battery_counter():
    info = shell("dumpsys", "battery")
    counter = re.search(r"Charge counter:\s*(\d+)", info, re.I)
    if counter and re.search(r"\bstatus:\s*3\b", info):  # BATTERY_STATUS_DISCHARGING
        return int(counter[1]) or None
    return None


def measure(seconds):
    pid = shell("pidof", "-s", PACKAGE)
    if not pid.isdecimal():
        raise RuntimeError("Open the Beta wallpaper preview before measuring.")
    hz = int(shell("getconf", "CLK_TCK"))
    charge = battery_counter()
    start, ticks, launched = process_sample(pid)
    time.sleep(seconds)
    end, final_ticks, final_launch = process_sample(pid)
    if launched != final_launch:
        raise RuntimeError("The Beta process restarted during measurement.")
    remaining = battery_counter()
    memory = shell("dumpsys", "meminfo", pid)
    pss = re.search(r"TOTAL PSS:\s*(\d+)|^\s*TOTAL\s+(\d+)", memory, re.M)
    elapsed = end - start
    cpu_seconds = (final_ticks - ticks) / hz
    usage = 100 * cpu_seconds / elapsed
    print(f"Beta CPU {cpu_seconds:.2f} s over {elapsed:.1f} s ({usage:.1f}% of one core)")
    if pss:
        print(f"Final process PSS {int(pss[1] or pss[2]) / 1024:.1f} MiB")
    else:
        print("Process PSS unavailable")
    if charge is not None and remaining is not None and charge >= remaining:
        print(f"Whole-device charge used {(charge - remaining) / 1000:.3f} mAh")
    else:
        print("Charge usage unavailable. Use wireless ADB while discharging.")


if __name__ == "__main__":
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument("--seconds", type=int, default=60)
    options = parser.parse_args()
    if options.seconds < 1:
        parser.error("--seconds must be positive")
    try:
        measure(options.seconds)
    except (OSError, RuntimeError, ValueError, IndexError, subprocess.TimeoutExpired) as exc:
        parser.exit(1, f"Could not measure the running Beta. Check ADB and the preview. {exc}\n")
