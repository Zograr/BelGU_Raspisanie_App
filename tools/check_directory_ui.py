"""Exercise room search on an unlocked test AVD with the app's home screen open.

Example: python tools/check_directory_ui.py --serial emulator-5554
The test uses the local catalog. It works offline and retains no UI dumps.
"""
import argparse
import os
from pathlib import Path
import re
import shutil
import subprocess
import time
import xml.etree.ElementTree as ET


PACKAGE = "ru.zograr.belguschedule"


def find_adb():
    program = shutil.which("adb")
    if program:
        return program
    for name in ("ANDROID_HOME", "ANDROID_SDK_ROOT", "LOCALAPPDATA"):
        if name in os.environ:
            base = Path(os.environ[name])
            if name == "LOCALAPPDATA":
                base = base / "Android/Sdk"
            program = shutil.which("adb", path=str(base / "platform-tools"))
            if program:
                return program
    raise SystemExit("Set ANDROID_HOME or add adb to PATH.")


class Emulator:
    def __init__(self, serial):
        if not re.fullmatch(r"emulator-\d+", serial):
            raise SystemExit("Specify an Android emulator serial, e.g. emulator-5554.")
        self.command = [find_adb(), "-s", serial]
        if self.shell("getprop", "ro.kernel.qemu") != "1":
            raise SystemExit("Refusing to run outside an Android emulator.")

    def shell(self, *args, transport="shell"):
        result = subprocess.run(self.command + [transport, *args], capture_output=True,
                                timeout=25, check=True)
        return result.stdout.decode("utf-8", "replace").strip()

    def wait_for(self, label, *, rotation=None):
        deadline = time.monotonic() + 16
        while time.monotonic() < deadline:
            xml = self.shell("uiautomator", "dump", "/dev/tty", transport="exec-out")
            start = xml.find("<hierarchy")
            end = xml.find("</hierarchy>")
            if 0 <= start < end:
                root = ET.fromstring(xml[start:end + len("</hierarchy>")])
                if rotation is None or root.get("rotation") == rotation:
                    for node in root.iter("node"):
                        if node.get("package") != PACKAGE:
                            continue
                        for key in ("text", "content-desc"):
                            text = " ".join(node.get(key, "").split())
                            if re.fullmatch(label, text):
                                return node
            time.sleep(0.3)
        raise SystemExit(f"Missing control {label!r}, expected rotation {rotation}.")

    def check_icon(self, label):
        node = self.wait_for(label)
        if node.get("class") != "android.widget.ImageButton" or not node.get("content-desc"):
            raise SystemExit(f"Expected an icon button with an accessible label for {label!r}.")
        left, top, right, bottom = map(int, re.findall(r"-?\d+", node.get("bounds")))
        if right <= left or abs((right - left) - (bottom - top)) > 1:
            raise SystemExit(f"Icon button {label!r} is clipped or not square.")

    def tap(self, label):
        node = self.wait_for(label)
        x, y, right, bottom = map(int, re.findall(r"-?\d+", node.get("bounds")))
        if right <= x or bottom <= y:
            raise SystemExit(f"Empty bounds for {label!r}.")
        self.shell("input", "tap", str((x + right) // 2), str((y + bottom) // 2))
        time.sleep(0.4)

    def search(self, field, query):
        self.tap(field)
        self.shell("input", "text", query)
        self.wait_for(re.escape(query))
        if "mInputShown=true" in self.shell("dumpsys", "input_method"):
            self.shell("input", "keyevent", "KEYCODE_BACK")

    def setting(self, key, value):
        if value == "null":
            self.shell("settings", "delete", "system", key)
        else:
            self.shell("settings", "put", "system", key, value)


def check_rooms(avd):
    avd.wait_for("Справочники")
    settings = {key: avd.shell("settings", "get", "system", key)
                for key in ("user_rotation", "accelerometer_rotation")}
    try:
        avd.setting("accelerometer_rotation", "0")
        avd.setting("user_rotation", "0")
        avd.wait_for("Справочники", rotation="0")
        avd.check_icon("Настройки")
        avd.check_icon("Обновить расписание")
        avd.tap("Справочники")
        avd.tap("Аудитории")
        avd.tap("Выбрать корпус")
        avd.search("Номер или название", "12")
        avd.tap("Корпус №12")
        avd.tap("Выбрать аудиторию")
        avd.search("Номер аудитории", "12-2")
        for rotation in ("1", "0"):
            avd.setting("user_rotation", rotation)
            avd.wait_for("12-2", rotation=rotation)
            avd.wait_for(r"Ауд\. 12-2")
        avd.tap(r"Ауд\. 12-2")
        avd.wait_for("Аудитория 12-2")
        avd.tap("Корпус №12")
        avd.tap(r"Выбрано\. Корпус №12")
        avd.wait_for("Аудитория 12-2")
        avd.tap("Открыть расписание")
        avd.check_icon("Обновить расписание аудитории")
        avd.wait_for(r"(Ауд\.|Аудитория) 12-2.*")
        avd.shell("input", "keyevent", "KEYCODE_BACK")
        avd.wait_for("Аудитория 12-2")
        avd.tap("Корпус №12")
        avd.search("Номер или название", "99999")
        avd.wait_for("Ничего не найдено.*")
        avd.check_icon("Очистить поиск")
        avd.tap("Очистить поиск")
        avd.wait_for("Корпус №1")
        avd.check_icon("Закрыть")
        avd.tap("Закрыть")
        avd.shell("input", "keyevent", "KEYCODE_BACK")
        avd.wait_for("Справочники")
    finally:
        for key, value in settings.items():
            avd.setting(key, value)
    print("Room 12-2: search, rotation, selection, return and empty results passed.")


if __name__ == "__main__":
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument("--serial", required=True, help="Test emulator, e.g. emulator-5554")
    check_rooms(Emulator(parser.parse_args().serial))
