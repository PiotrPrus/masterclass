#!/usr/bin/env python3
"""Check that every lesson resource URL in one or more course folders answers.

Usage:
  python3 tools/check_links.py courses/fabric            # one course
  python3 tools/check_links.py courses/ai courses/ble    # several

Prints one line per URL that failed. Exit code 1 if any URL is definitely broken (404, 410, DNS error).
Some sites (Medium, some vendor blogs) refuse automated requests with 401/403/429: those are listed as
"blocked" (as are 5xx server errors, often temporary) and must be confirmed another way (search result, a browser), but they do not fail the run.
"""
import concurrent.futures, glob, json, os, sys, urllib.error, urllib.request

UA = "Mozilla/5.0 (Macintosh; Intel Mac OS X 14_0) AppleWebKit/605.1.15 (KHTML, like Gecko) Version/17.0 Safari/605.1.15"
BLOCKED = {401, 403, 405, 406, 429, 999}


def urls(folder):
    for path in sorted(glob.glob(os.path.join(folder, "m[0-9][0-9].json"))):
        module = json.load(open(path, encoding="utf-8"))
        for lesson in module.get("lessons", []):
            for r in lesson.get("resources", []):
                yield r.get("url", ""), f"{os.path.basename(folder.rstrip('/'))}/{lesson.get('id')}"


def probe(url):
    for method in ("HEAD", "GET"):
        req = urllib.request.Request(url, method=method, headers={"User-Agent": UA, "Accept": "*/*"})
        try:
            with urllib.request.urlopen(req, timeout=20) as resp:
                return resp.status, None
        except urllib.error.HTTPError as e:
            if method == "HEAD" and e.code in BLOCKED | {404, 400, 500, 501}:
                continue  # some servers reject HEAD; retry with GET
            return e.code, None
        except Exception as e:  # DNS, TLS, timeout
            if method == "HEAD":
                continue
            return None, str(e)
    return None, "no answer"


def main():
    folders = sys.argv[1:] or sorted(d for d in glob.glob("courses/*") if os.path.isdir(d))
    items = {}
    for f in folders:
        for url, where in urls(f):
            items.setdefault(url, []).append(where)
    broken = blocked = 0
    with concurrent.futures.ThreadPoolExecutor(16) as pool:
        results = dict(zip(items, pool.map(probe, items)))
    for url, (status, error) in sorted(results.items()):
        where = ", ".join(sorted(set(items[url])))
        if status is not None and status < 400:
            continue
        if status in BLOCKED or (status or 0) >= 500:
            blocked += 1
            print(f"blocked {status}  {url}  ({where})")
        else:
            broken += 1
            print(f"BROKEN  {status or error}  {url}  ({where})")
    print(f"{len(items)} URL(s): {len(items) - broken - blocked} ok, {blocked} blocked (check by hand), {broken} broken")
    sys.exit(1 if broken else 0)


if __name__ == "__main__":
    main()
