#!/usr/bin/env python3
"""Fetch the ads SDK (play-services-ads) and its whole dependency tree, without Gradle.

build.sh needs a directory of AARs/JARs in LIBS, and this project has no Gradle to resolve them.
This walks the POMs from Google's Maven repository (and Maven Central for the few that live there),
downloads every artifact the ads SDK needs, and leaves them in one directory.

    python3 tools/resolve_aars.py /path/to/aars        # default: ./aars

Two things the first run taught us, both fixed by hand afterwards:
  * a POM may name a version range ("[23.6.0]"); the brackets are stripped;
  * old artifacts can arrive twice at different versions, and the leftover `support-*` AARs clash
    with AndroidX at aapt2 link time ("conflicting value for configuration"). Keep one version per
    artifact name and drop support-*, or the link step stops.
"""
import os, re, sys, urllib.request, xml.etree.ElementTree as ET

BASE = "https://maven.google.com/"
OUT = sys.argv[1] if len(sys.argv) > 1 else "aars"
os.makedirs(OUT, exist_ok=True)
seen = {}
order = []

def fetch(url):
    req = urllib.request.Request(url, headers={"User-Agent": "curl/8"})
    with urllib.request.urlopen(req, timeout=60) as r:
        return r.read()

CENTRAL = "https://repo1.maven.org/maven2/"

def fetch_any(rel):
    try:
        return fetch(BASE + rel)
    except Exception:
        return fetch(CENTRAL + rel)

def pom_path(g, a, v):
    return "%s/%s/%s/%s-%s.pom" % (g.replace(".", "/"), a, v, a, v)

def parse(g, a, v, depth=0):
    if (g, a) in seen:
        return
    seen[(g, a)] = v
    p = pom_path(g, a, v)
    try:
        xml = fetch_any(p)
    except Exception as e:
        print("POM MISS", g, a, v, e); return
    root = ET.fromstring(xml)
    ns = {"m": root.tag.split("}")[0].strip("{")} if "}" in root.tag else {}
    def tag(el, name):
        return el.find("m:" + name, ns) if ns else el.find(name)
    props = {}
    for pe in root.iter():
        if pe.tag.endswith("properties"):
            for c in pe:
                props[c.tag.split("}")[-1]] = (c.text or "").strip()
    deps = []
    for d in root.iter():
        if not d.tag.endswith("dependencies"):
            continue
        for dep in d:
            if not dep.tag.endswith("dependency"):
                continue
            gg = (tag(dep, "groupId").text or "").strip() if tag(dep, "groupId") is not None else ""
            aa = (tag(dep, "artifactId").text or "").strip() if tag(dep, "artifactId") is not None else ""
            vv = (tag(dep, "version").text or "").strip() if tag(dep, "version") is not None else ""
            sc = (tag(dep, "scope").text or "").strip() if tag(dep, "scope") is not None else ""
            ty = (tag(dep, "type").text or "").strip() if tag(dep, "type") is not None else ""
            op = (tag(dep, "optional").text or "").strip() if tag(dep, "optional") is not None else ""
            vv = re.sub(r"\$\{([^}]+)\}", lambda m: props.get(m.group(1), ""), vv)
            vv = vv.strip()
            if vv.startswith("[") or vv.startswith("("):
                vv = vv.strip("[]()").split(",")[0].strip()
            if not gg or not aa or not vv:
                continue
            if sc in ("test", "provided") or op == "true":
                continue
            deps.append((gg, aa, vv, ty))
    order.append((g, a, v))
    for gg, aa, vv, ty in deps:
        parse(gg, aa, vv, depth + 1)

parse("com.google.android.gms", "play-services-ads", "23.6.0")
print("artifacts:", len(order))
ok = 0
for g, a, v in order:
    ext = "aar"
    path = "%s/%s/%s/%s-%s.%s" % (g.replace(".", "/"), a, v, a, v, ext)
    dst = os.path.join(OUT, "%s-%s.%s" % (a, v, ext))
    if os.path.exists(dst) and os.path.getsize(dst) > 0:
        ok += 1; continue
    try:
        data = fetch_any(path)
        open(dst, "wb").write(data); ok += 1
    except Exception as e:
        # some are plain jars
        try:
            path = "%s/%s/%s/%s-%s.jar" % (g.replace(".", "/"), a, v, a, v)
            data = fetch_any(path)
            open(os.path.join(OUT, "%s-%s.jar" % (a, v)), "wb").write(data); ok += 1
        except Exception as e2:
            print("MISS", g, a, v, e, e2)
print("downloaded:", ok, "of", len(order))
