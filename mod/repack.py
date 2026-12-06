#!/usr/bin/env python3
"""对 FongMi 官方 APK 解码产物做重打包：改包名/版本/名称/图标/权限，绕开模块签名校验，构建并签名。"""
import glob
import io
import os
import re
import shutil
import subprocess
import sys

FLAV = os.environ.get("FLAV", "mobile")
ROOT = f"dec/{FLAV}"
APKTOOL = "apktool.jar"
OUT = f"out/Z影视-{os.environ.get('VERNAME', '2.1.0')}-{FLAV}.apk"
BLACKLIST = [
    "android:pageSizeCompat",
    "android:windowOptOutEdgeToEdgeEnforcement",
    "android:windowLayoutInDisplayCutoutMode",
]


def log(*a):
    print(*a, flush=True)


def patch_yaml():
    p = os.path.join(ROOT, "apktool.yml")
    s = io.open(p, encoding="utf-8").read()
    s = re.sub(r"versionCode: .*", "versionCode: " + os.environ.get("VERCODE", "2010"), s, count=1)
    s = re.sub(r"versionName: .*", "versionName: '%s'" % os.environ.get("VERNAME", "2.1.0"), s, count=1)
    s = s.replace("renameManifestPackage: null", "renameManifestPackage: com.studio.osc")
    if "renameManifestPackage" not in s:
        s = s.replace("versionInfo:", "renameManifestPackage: com.studio.osc\nversionInfo:")
    io.open(p, "w", encoding="utf-8").write(s)
    log("yml ok")


def patch_strings():
    p = os.path.join(ROOT, "res/values/strings.xml")
    t = io.open(p, encoding="utf-8").read()
    t2 = re.sub(r'(<string name="app_name">)[^<]*(</string>)', r"\g<1>" + os.environ.get("APPNAME", "Z影视") + r"\g<2>", t)
    if t2 == t:
        t2 = t.replace("</resources>", '    <string name="app_name">' + os.environ.get("APPNAME", "Z影视") + "</string>\n</resources>")
    io.open(p, "w", encoding="utf-8").write(t2)
    log("app_name ok")


def patch_manifest():
    p = os.path.join(ROOT, "AndroidManifest.xml")
    m = io.open(p, encoding="utf-8").read()
    for bad in BLACKLIST:
        m = re.sub(r" " + re.escape(bad) + r'="[^"]*"', "", m)
    # 关键：自定义权限声明必须跟随包名，否则 App.onCreate 抛
    # RuntimeException: Permission <pkg>.DYNAMIC_RECEIVER_NOT_EXPORTED_PERMISSION is required
    m = m.replace('android:name="com.fongmi.android.tv.DYNAMIC_RECEIVER_NOT_EXPORTED_PERMISSION"',
                  'android:name="com.studio.osc.DYNAMIC_RECEIVER_NOT_EXPORTED_PERMISSION"')
    for attr in ("android:authorities", "android:permission", "android:readPermission",
                 "android:writePermission", "android:targetPackage"):
        m = re.sub(r"(" + re.escape(attr) + r'=")com\.fongmi\.android\.tv\.', r"\g<1>com.studio.osc.", m)
    io.open(p, "w", encoding="utf-8").write(m)
    log("manifest ok, 残留旧包名:", m.count("com.fongmi.android.tv"))


def patch_icon():
    for d in glob.glob(os.path.join(ROOT, "res/mipmap-anydpi*")):
        shutil.rmtree(d, ignore_errors=True)
    n = 0
    for src in glob.glob("mod/icon/ic_launcher_*.png"):
        dens = os.path.basename(src).rsplit("_", 1)[-1].split(".")[0]
        folder = os.path.join(ROOT, "res", "mipmap-" + dens)
        if not os.path.isdir(folder):
            continue
        for pattern in ("ic_launcher.*", "ic_launcher_round.*"):
            for old in glob.glob(os.path.join(folder, pattern)):
                os.remove(old)
        for name in ("ic_launcher.png", "ic_launcher_round.png"):
            shutil.copyfile(src, os.path.join(folder, name))
            n += 1
    log("icon ok", n)


def neutralize_updater():
    cnt = 0
    for f in glob.glob(os.path.join(ROOT, "smali*")):
        for smali in glob.glob(os.path.join(f, "**", "*.smali"), recursive=True):
            s = io.open(smali, encoding="utf-8", errors="ignore").read()
            if "FongMi/Release" in s:
                io.open(smali, "w", encoding="utf-8").write(s.replace("FongMi/Release", "ZingMod/Release"))
                cnt += 1
    log("updater ok", cnt)


def bypass_signer():
    targets = glob.glob(os.path.join(ROOT, "smali*/com/github/catvod/utils/RuntimeModule.smali"))
    if not targets:
        log("RuntimeModule 未找到，跳过签名校验绕过")
        return
    path = targets[0]
    lines = io.open(path, encoding="utf-8", errors="ignore").read().splitlines()
    out, i, patched = [], 0, 0
    while i < len(lines):
        line = lines[i]
        if line.startswith(".method") and "verifyPackage(Landroid/content/pm/PackageInfo;)V" in line:
            out.append(line)
            out.append("    .locals 0")
            out.append("")
            out.append("    return-void")
            while i < len(lines) and not lines[i].startswith(".end method"):
                i += 1
            out.append(lines[i])
            patched += 1
        else:
            out.append(line)
        i += 1
    io.open(path, "w", encoding="utf-8").write("\n".join(out) + "\n")
    log("verifyPackage 置空:", patched)


def inject_attr(attr):
    p = os.path.join(ROOT, "res/values/attrs.xml")
    if os.path.exists(p):
        s = io.open(p, encoding="utf-8").read()
    else:
        s = '<?xml version="1.0" encoding="utf-8"?>\n<resources>\n</resources>\n'
    if 'name="%s"' % attr not in s:
        s = s.replace("</resources>", '    <attr name="%s" />\n</resources>' % attr)
        io.open(p, "w", encoding="utf-8").write(s)
        log("  注入属性", attr)


def run(cmd, **kw):
    return subprocess.run(cmd, shell=isinstance(cmd, str), capture_output=True, text=True,
                          errors="replace", **kw)


def build_and_sign():
    os.makedirs("out", exist_ok=True)
    unsigned = f"out/{FLAV}-unsigned.apk"
    aligned = f"out/{FLAV}-aligned.apk"
    ok = False
    for attempt in range(1, 12):
        log("=== 构建尝试", attempt, "===")
        r = run([ "java", "-jar", APKTOOL, "b", ROOT, "-o", unsigned ])
        if r.returncode == 0:
            ok = True
            break
        text = (r.stdout or "") + (r.stderr or "")
        missing = sorted(set(re.findall(r"attribute ([A-Za-z0-9_]+) \(aka", text)))
        log("缺失属性:", missing or "无")
        if not missing:
            log(text[-3000:])
            break
        for a in missing:
            inject_attr(a)
    if not ok:
        log("构建失败")
        sys.exit(1)
    for cmd in (
        ["zipalign", "-f", "-p", "4", unsigned, aligned],
        ["apksigner", "sign", "--ks", "signing/mods.p12", "--ks-pass", "pass:android",
         "--key-pass", "pass:android", "--ks-key-alias", "android", "--out", OUT, aligned],
        ["apksigner", "verify", "--print-certs", OUT],
    ):
        r = run(cmd)
        log((r.stdout or "")[:1200], (r.stderr or "")[:600])
        if r.returncode != 0:
            log("命令失败:", " ".join(cmd))
            sys.exit(1)
    log("产物:", OUT, os.path.getsize(OUT) // 1024 // 1024, "MB")
    # 校验包名是否写入成功
    raw = run(["bash", "-c", "unzip -p '%s' AndroidManifest.xml | strings | grep -c 'com.studio.osc' || true" % OUT])
    log("清单中 com.studio.osc 出现次数:", (raw.stdout or "").strip())


if __name__ == "__main__":
    patch_yaml()
    patch_strings()
    patch_manifest()
    patch_icon()
    neutralize_updater()
    bypass_signer()
    build_and_sign()
