#!/usr/bin/env python3
"""Download only pinned public GGUF weights, check hashes, and evaluate production JNI on synthetic text."""
import base64, hashlib, json, os, pathlib, subprocess, sys, time
ROOT=pathlib.Path(__file__).resolve().parents[2]
BENCH=ROOT/"tests/semantic_bench"
OUT=ROOT/"benchmark-output"
OUT.mkdir(exist_ok=True)
def sha(path):
    h=hashlib.sha256()
    with open(path,"rb") as f:
        for b in iter(lambda:f.read(1024*1024),b""):h.update(b)
    return h.hexdigest()
def b64(s):return base64.b64encode(s.encode("utf-8")).decode()
cases=json.loads((BENCH/"cases.json").read_text())
with open(OUT/"cases.tsv","w") as f:
    for c in cases:f.write("\t".join([c["id"],b64(c["input"]),b64(c["context"])])+"\n")
candidates=json.loads((BENCH/"candidates.json").read_text())
results=[]
for c in candidates:
    mid=c["id"];model=pathlib.Path(os.environ.get("RUNNER_TEMP","/tmp"))/(mid+".gguf")
    url="https://huggingface.co/{repo}/resolve/{revision}/{file}".format(**c)
    try:
        print("Downloading",mid,flush=True)
        subprocess.run(["curl","--fail","--location","--silent","--show-error","--retry","2","--max-time","600","--output",str(model),url],check=True)
        if sha(model)!=c["sha256"]:raise ValueError("SHA-256 mismatch")
        size=model.stat().st_size
        run=subprocess.run(["java","-cp",sys.argv[1],"il.morin.keyboard.LocalSemanticService",sys.argv[2],str(model),str(OUT/"cases.tsv")],capture_output=True,text=True,timeout=850)
        (OUT/(mid+"-stderr.txt")).write_text(run.stderr)
        if run.returncode:raise RuntimeError(f"JNI process returned {run.returncode}")
        entries=[]
        for line in run.stdout.splitlines():
            fields=line.split("\t")
            if len(fields)!=5:continue
            case,latency,accepted,raw,out=fields
            entries.append({"id":case,"latency_ms":int(latency),"guard_accepted":accepted=="true","raw":base64.b64decode(raw).decode(),"output":base64.b64decode(out).decode()})
        path=OUT/(mid+".jsonl")
        path.write_text("".join(json.dumps(r,ensure_ascii=False)+"\n" for r in entries))
        res=subprocess.run([sys.executable,str(BENCH/"evaluate.py"),str(path)],capture_output=True,text=True)
        (OUT/(mid+"-score.txt")).write_text(res.stdout+"\n"+res.stderr)
        print(mid,res.stdout,flush=True)
        if res.returncode or len(entries)!=len(cases):raise RuntimeError("Incomplete benchmark")
        results.append({**c,"bytes":size,"tested":True,"guard_accepted":sum(e["guard_accepted"] for e in entries)})
    except Exception as ex:
        results.append({**c,"tested":False,"error":str(ex)[:300]})
        print(mid,"FAILED",str(ex),flush=True)
    finally:
        model.unlink(missing_ok=True)
(OUT/"summary.json").write_text(json.dumps(results,ensure_ascii=False,indent=2))
if not any(r["tested"] for r in results):sys.exit(1)
