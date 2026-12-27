#!/usr/bin/env python3
"""Merge the AndroidManifest.xml of every AAR into the app's manifest.

The build has no Gradle, so there is no manifest merger: this is that step. It keeps the app's
package and uses-sdk, and pulls in every permission, activity, service, provider, receiver,
meta-data and uses-library a library declares, de-duplicated by name and with ${applicationId}
filled in.
"""
import sys, os, xml.etree.ElementTree as ET

A = "{http://schemas.android.com/apk/res/android}"
ET.register_namespace("android", "http://schemas.android.com/apk/res/android")

def name_of(el):
    return el.get(A + "name") or el.get("name") or ""

def key_of(el):
    return (el.tag, name_of(el))

def main():
    app_manifest, app_id, out = sys.argv[1], sys.argv[2], sys.argv[3]
    aars = sys.argv[4:]
    tree = ET.parse(app_manifest)
    root = tree.getroot()
    root.set("package", app_id)
    app_el = root.find("application")
    have_perm = {name_of(e) for e in root.findall("uses-permission")}
    have_app = {key_of(e) for e in app_el}
    added = []

    for aar in aars:
        mf = os.path.join(aar, "AndroidManifest.xml")
        if not os.path.isfile(mf):
            continue
        try:
            lib = ET.parse(mf).getroot()
        except ET.ParseError as e:
            print("  ! unreadable manifest in %s: %s" % (aar, e))
            continue
        for el in lib:
            tag = el.tag
            if tag == "uses-permission":
                n = name_of(el).replace("${applicationId}", app_id)
                if n and n not in have_perm:
                    have_perm.add(n)
                    ne = ET.SubElement(root, "uses-permission")
                    ne.set(A + "name", n)
                    added.append("permission " + n)
            elif tag == "permission":
                n = name_of(el)
                if n and not any(name_of(e) == n for e in root.findall("permission")):
                    root.append(el)
                    added.append("permission-decl " + n)
            elif tag == "application":
                for ch in el:
                    if ch.tag in ("activity", "service", "provider", "receiver", "meta-data", "uses-library", "activity-alias"):
                        for e in ch.iter():
                            for k, v in list(e.attrib.items()):
                                if "${applicationId}" in v:
                                    e.set(k, v.replace("${applicationId}", app_id))
                        k = key_of(ch)
                        if k in have_app:
                            continue
                        # the app's own meta-data always wins
                        have_app.add(k)
                        app_el.append(ch)
                        added.append(ch.tag + " " + name_of(ch))
            elif tag in ("uses-feature", "queries"):
                continue
    tree.write(out, encoding="utf-8", xml_declaration=True)
    print("merged %d entries from %d libraries into %s" % (len(added), len(aars), out))
    for a in added:
        print("  + " + a)

main()
