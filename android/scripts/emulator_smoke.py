"""Android emulator install/launch and fail-closed controlled-fixture smoke checks.
No physical-device or live VPN validation is implied by this script.
"""
from pathlib import Path
import re
import subprocess
import sys
import time
import xml.etree.ElementTree as ET

evidence=Path("emulator-evidence")
evidence.mkdir(exist_ok=True)
def adb(*args, check=True):
    return subprocess.run(["adb", *args], check=check, capture_output=True, text=True, timeout=35).stdout
def snapshot(name):
    adb("shell","uiautomator","dump","/sdcard/mnc-window.xml")
    xml=adb("shell","cat","/sdcard/mnc-window.xml")
    (evidence/(name+".xml")).write_text(xml)
    return ET.fromstring(xml)
def wait_for(name, fragment, attempts=8):
    for _ in range(attempts):
        try:
            root=snapshot(name)
            for n in root.iter("node"):
                if fragment in n.get("text",""):
                    return n
        except (subprocess.SubprocessError, ET.ParseError):
            pass
        time.sleep(1)
    raise AssertionError("Missing UI text: "+fragment)
def tap(n):
    x1,y1,x2,y2=map(int,re.findall(r"\d+",n.attrib["bounds"]))
    adb("shell","input","tap",str((x1+x2)//2),str((y1+y2)//2))
def launch(component):
    out=adb("shell","am","start","-W","-n",component)
    assert "Status: ok" in out, out
    time.sleep(2)
def main():
    apks=list(Path(sys.argv[1]).rglob("*.apk"))
    assert len(apks)==2,apks
    for apk in apks:
        assert "Success" in adb("install","-r",str(apk))
    adb("shell","input","keyevent","82")
    launch("org.mynocounts.audit/.MainActivity")
    wait_for("auditor","Independent mobile privacy auditing")
    launch("org.mynocounts.fixture/.FixtureActivity")
    wait_for("fixture","Consent Lab")
    tap(wait_for("fixture-before","Reject tracking"))
    wait_for("fixture-ground-truth","Not sent; start MyNoCounts scoped VPN first")
    print("PASS: both APKs install and launch; fixture refuses to transmit without authorized scoped VPN.")
if __name__=="__main__":
    try:
        main()
    finally:
        (evidence/"logcat.txt").write_text(adb("logcat","-d","-t","1500",check=False))
