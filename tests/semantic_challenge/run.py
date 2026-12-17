#!/usr/bin/env python3
"""Run unmodified 0.4.0 JNI/prompt/guard, no personalization, against challenge corpus."""
import argparse,base64,hashlib,json,os,pathlib,subprocess,sys
ROOT=pathlib.Path(__file__).resolve().parents[2]
HERE=ROOT/"tests/semantic_challenge"
def enc(s):return base64.b64encode(s.encode()).decode()
def dec(s):return base64.b64decode(s,validate=True).decode()
def digest(p):
    h=hashlib.sha256()
    with p.open("rb") as f:
        for block in iter(lambda:f.read(1024*1024),b""):h.update(block)
    return h.hexdigest()
def main():
    ap=argparse.ArgumentParser();ap.add_argument("classes");ap.add_argument("native");ap.add_argument("model",choices=["qwen-medium","dictalm-hebrew"]);ap.add_argument("shard",type=int);ap.add_argument("--shards",type=int,default=2);args=ap.parse_args()
    assert 0<=args.shard<args.shards
    source=json.loads((HERE/"cases.json").read_text())
    cases=source[args.shard::args.shards]
    assert cases
    out=ROOT/"challenge-output";out.mkdir(exist_ok=True)
    tsv=out/"inputs.tsv";tsv.write_text("".join("\t".join((c["id"],enc(c["input"]),enc(c["context"])))+"\n" for c in cases))
    baseline=subprocess.run(["java","-cp",args.classes,"il.morin.keyboard.RuleBaseline",str(tsv)],capture_output=True,text=True,check=True,timeout=60)
    baselines={key:dec(value) for key,value in (line.split("\t") for line in baseline.stdout.splitlines())}
    assert set(baselines)=={c["id"] for c in cases}
    candidate=next(c for c in json.loads((ROOT/"tests/semantic_bench/candidates.json").read_text()) if c["id"]==args.model)
    model=pathlib.Path(os.environ.get("RUNNER_TEMP","/tmp"))/(args.model+".gguf")
    try:
        print("Model",args.model,"shard",args.shard,"cases",len(cases),flush=True)
        subprocess.run(["curl","--fail","--location","--silent","--show-error","--retry","2","--max-time","600","--output",str(model),"https://huggingface.co/{repo}/resolve/{revision}/{file}".format(**candidate)],check=True)
        actual=digest(model)
        if actual!=candidate["sha256"]:raise ValueError("SHA256 mismatch")
        print("Verified",actual,flush=True)
        path=out/"results.jsonl"
        cmd=["java","-cp",args.classes,"il.morin.keyboard.LocalSemanticService",args.native,str(model),str(tsv)]
        with (out/"native-stderr.txt").open("w") as stderr,path.open("w") as f:
            # Save and flush each result rather than discarding partial output on a crash.
            with subprocess.Popen(cmd,stdout=subprocess.PIPE,stderr=stderr,text=True) as process:
                seen=set()
                for line in process.stdout:
                    fields=line.rstrip("\n").split("\t")
                    if len(fields)!=5:continue
                    case,ms,accepted,raw,output=fields
                    if case in seen or case not in baselines:raise ValueError("Unexpected case "+case)
                    seen.add(case)
                    e=dict(id=case,latency_ms=int(ms),guard_accepted=accepted=="true",raw=dec(raw),output=dec(output),baseline=baselines[case])
                    f.write(json.dumps(e,ensure_ascii=False)+"\n");f.flush()
                    print("Completed",case,ms,"ms",flush=True)
                if process.wait()!=0 or seen!=set(baselines):raise RuntimeError("Incomplete native evaluation")
        (out/"metadata.json").write_text(json.dumps(dict(model=candidate,actual_sha256=actual,shard=args.shard,shards=args.shards,n=len(cases)),indent=2)+"\n")
        subprocess.run([sys.executable,str(HERE/"score.py"),str(path),"--out",str(out/"score.json"),"--allow-subset"],check=True)
    finally:
        model.unlink(missing_ok=True)
if __name__=="__main__":main()
