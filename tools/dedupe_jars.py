#!/usr/bin/env python3
"""Print the jar list for d8, dropping jars whose classes are already fully covered.

Maven gives us a flat set of artifacts with no version conflict resolution, so the same class
can arrive twice (guava ships ListenableFuture, and listenablefuture-1.0.jar is that class on its
own). d8 refuses to dex a class twice, so this keeps the first jar that provides a class and
skips any jar that adds nothing new.
"""
import sys, zipfile

seen = set()
keep, drop = [], []
for path in sys.argv[1:]:
    try:
        with zipfile.ZipFile(path) as z:
            names = {n for n in z.namelist() if n.endswith(".class") and not n.startswith("META-INF")}
    except Exception:
        continue
    if not names:
        continue
    new = names - seen
    if not new:
        drop.append(path)
        continue
    seen |= names
    keep.append(path)
for p in keep:
    print(p)
for p in drop:
    sys.stderr.write("dedupe: dropping %s (classes already provided)\n" % p)
