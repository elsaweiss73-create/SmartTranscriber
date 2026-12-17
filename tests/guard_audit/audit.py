#!/usr/bin/env python3
"""Oracle diagnostic: run annotated acceptable outputs through the real Java guard.
No model inference; measures guard capacity, not language model accuracy.
Usage: python3 audit.py <compiled-java-class-directory> <report.json>
"""
import base64, collections, json, pathlib, subprocess, sys, tempfile
ROOT=pathlib.Path(__file__).resolve().parents[2]
sys.path.insert(0,str(ROOT/"tests/semantic_challenge"))
from score import norm
def enc(s):return base64.b64encode(s.encode()).decode()
def dec(s):return base64.b64decode(s).decode()
def main():
    classes,destination=sys.argv[1:]
    cases={c["id"]:c for c in json.loads((ROOT/"tests/semantic_challenge/cases.json").read_text())}
    with tempfile.TemporaryDirectory() as tmp:
        p=pathlib.Path(tmp)/"oracle.tsv"
        p.write_text("".join("\t".join([c["id"],enc(c["input"]),enc(c["context"]),enc(ref)])+"\n" for c in cases.values() for ref in c["expected"]))
        run=subprocess.run(["java","-cp",classes,"il.morin.keyboard.GuardOracle",str(p)],capture_output=True,text=True,check=True,timeout=60)
    details={}
    for row in run.stdout.splitlines():
        k,base,ref,out=row.split("\t")
        c=cases[k]; record=details.setdefault(k,dict(id=k,category=c["category"],source=c["source"],input=c["input"],context=c["context"],baseline=dec(base),proposals=[]))
        output=None if out=="REJECT" else dec(out)
        record["proposals"].append(dict(reference=dec(ref),guarded=output,exact=output is not None and norm(output) in {norm(v) for v in c["expected"]}))
    assert set(details)==set(cases)
    totals=collections.defaultdict(lambda:collections.Counter())
    for k,c in cases.items():
        r=details[k]
        assert len(r["proposals"])==len(c["expected"])
        r["baseline_exact"]=norm(r["baseline"]) in {norm(v) for v in c["expected"]}
        r["reference_passes_guard"]=any(p["exact"] for p in r["proposals"])
        for cat in ("all",c["category"]):
            totals[cat]["n"]+=1
            totals[cat]["baseline_exact"]+=r["baseline_exact"]
            totals[cat]["baseline_wrong_all_reference_proposals_blocked"]+=not r["baseline_exact"] and not r["reference_passes_guard"]
            totals[cat]["baseline_wrong_reference_passes"]+=not r["baseline_exact"] and r["reference_passes_guard"]
    report=dict(description="Reference-oracle Java guard diagnostic; not actual language model outputs",counts=totals,details=list(details.values()))
    pathlib.Path(destination).write_text(json.dumps(report,ensure_ascii=False,indent=2)+"\n")
    print(json.dumps(report["counts"],ensure_ascii=False,indent=2))
if __name__=="__main__":main()
