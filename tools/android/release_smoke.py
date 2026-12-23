#!/usr/bin/env python3
"""Installs the release APK and uses it like a person: write a page, leave, find it, restart."""
import re, subprocess, sys, time
import xml.etree.ElementTree as ET
apk, out = sys.argv[1], sys.argv[2]
pkg = 'com.themuhammad.dinlipi'
def adb(*a, **k): return subprocess.run(['adb', *a], capture_output=True, text=True, **k).stdout
def shot(name): open(f'{out}/release-{name}.png', 'wb').write(subprocess.run(['adb', 'exec-out', 'screencap', '-p'], capture_output=True).stdout)
def nodes():
    for _ in range(6):
        adb('shell', 'uiautomator', 'dump', '/sdcard/ui.xml')
        text = adb('exec-out', 'cat', '/sdcard/ui.xml')
        if '<hierarchy' in text:
            try: return list(ET.fromstring(text[text.index('<?xml'):] if '<?xml' in text else text).iter('node'))
            except ET.ParseError: pass
        time.sleep(1)
    raise SystemExit('no UI dump')
def find(tag): return next((n for n in nodes() if n.get('resource-id') == tag or n.get('content-desc') == tag), None)
def tap(tag):
    n = find(tag)
    if n is None: shot('missing'); raise SystemExit(f'FAILED: {tag} is not on the screen')
    a, b, c, d = map(int, re.findall(r'\d+', n.get('bounds')))
    adb('shell', 'input', 'tap', str((a + c) // 2), str((b + d) // 2)); time.sleep(1.2)
def texts(): return ' | '.join(n.get('text') for n in nodes() if n.get('text'))
print(adb('install', '-r', apk).strip())
size = re.search(r'(\d+)x(\d+)', adb('shell', 'wm', 'size')); density = int(re.findall(r'\d+', adb('shell', 'wm', 'density'))[-1]) / 160
def start():
    text = adb('shell', 'am', 'start', '-W', '-n', f'{pkg}/.MainActivity')
    return re.search(r'TotalTime: (\d+)', text)
first = start(); time.sleep(5); shot('home')
# The first cover of the shelf; the home clock ticks, so it is tapped by position.
adb('shell', 'input', 'tap', str(int(111 * density)), str(int(490 * density))); time.sleep(2); shot('book')
tap('new'); tap('template:blank'); tap('noteTitle'); adb('shell', 'input', 'text', 'Release%sbuild'); time.sleep(1)
tap('এখানে লিখুন...'); adb('shell', 'input', 'text', 'Written%son%sthe%semulator'); time.sleep(2); shot('editor')
adb('shell', 'input', 'keyevent', 'KEYCODE_BACK'); time.sleep(1)
if find('noteTitle') is not None: adb('shell', 'input', 'keyevent', 'KEYCODE_BACK'); time.sleep(1.5)
assert 'Release build' in texts(), 'FAILED: the page is not in the list: ' + texts()
shot('list')
adb('shell', 'am', 'force-stop', pkg); times = []
for _ in range(5):
    m = start(); times.append(int(m.group(1)) if m else -1); time.sleep(3); adb('shell', 'am', 'force-stop', pkg); time.sleep(1)
start(); time.sleep(4); adb('shell', 'input', 'tap', str(int(111 * density)), str(int(490 * density))); time.sleep(2)
assert 'Release build' in texts(), 'FAILED: the page is gone after a restart: ' + texts()
shot('after-restart')
# Backup and restore through the phone's own file picker.
def system(*texts):
    for _ in range(12):
        for n in nodes():
            if n.get('resource-id') in texts or n.get('text') in texts:
                a, b, c, d = map(int, re.findall(r'\d+', n.get('bounds')))
                adb('shell', 'input', 'tap', str((a + c) // 2), str((b + d) // 2)); time.sleep(2); return True
        time.sleep(1)
    return False
adb('shell', 'rm', '-f', '/sdcard/Download/dinlipi-*.json')
adb('shell', 'input', 'keyevent', 'KEYCODE_BACK'); time.sleep(1.5)
tap('menu'); tap('nav:settings'); tap('settingsGroup:backup'); tap('backup'); tap('submit'); time.sleep(2)
assert system('android:id/button1', 'SAVE', 'Save'), 'FAILED: no save button in the file picker'
time.sleep(2); shot('backup')
name = adb('shell', 'ls', '/sdcard/Download').split()
name = next((n for n in name if n.startswith('dinlipi-') and n.endswith('.json')), None)
assert name, 'FAILED: the backup file was not written'
content = adb('shell', 'cat', '/sdcard/Download/' + name)
assert '"app":"Dinlipi"' in content and 'Release build' in content, 'FAILED: the backup is incomplete'
tap('import'); time.sleep(2)
assert system(name), 'FAILED: the backup is not in the open dialog'
time.sleep(1); assert find('strategy') is not None, 'FAILED: no restore preview'
tap('agree'); tap('submit'); time.sleep(2); shot('restored')
print('backup and restore through the system file picker OK:', name, len(content), 'characters')
crash = [l for l in adb('logcat', '-d').splitlines() if 'FATAL EXCEPTION' in l]
print('first start', first.group(1) if first else '?', 'ms; cold starts', times, 'ms; crashes', len(crash))
if crash: print('\n'.join(l for l in adb('logcat', '-d').splitlines() if 'AndroidRuntime' in l)[:3000]); sys.exit(1)
print('RELEASE APK OK')
