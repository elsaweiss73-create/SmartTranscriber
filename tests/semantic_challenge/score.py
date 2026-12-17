#!/usr/bin/env python3
"""Strict reference match + lexical/niqqud metrics; flags are not human judgments."""
import argparse, json, re, statistics, sys, unicodedata
from collections import defaultdict
from pathlib import Path
sys.path.insert(0,str(Path(__file__).resolve().parents[1]/"semantic_bench"))
from evaluate import tokens, distance

def norm(s):
    return re.sub(r"\s+", " ", unicodedata.normalize("NFC",s).strip()).replace("״",'"').replace("׳","'")
def summarize(cases, rows):
    by={r["id"]:r for r in rows}
    if len(rows)!=len(by) or set(by)!=set(c["id"] for c in cases):
        raise ValueError("Missing, duplicate, or unexpected result IDs")
    totals=defaultdict(lambda:dict(n=0,baseline_exact=0,hybrid_exact=0,raw_exact=0,baseline_words=0,hybrid_words=0,guard_accepted=0,gains=0,regressions=0,preservation_changes=0,baseline_word_errors=0,hybrid_word_errors=0,reference_words=0))
    details=[]
    for c in cases:
        r=by[c["id"]]
        refs=c["expected"]
        expected={norm(t) for t in refs}
        eb=norm(r["baseline"]) in expected
        eh=norm(r["output"]) in expected
        er=norm(r["raw"]) in expected
        # Select one closest reference to baseline and model together so denominators are identical.
        ref=min(refs,key=lambda t:distance(tokens(r["baseline"]),tokens(t))+distance(tokens(r["output"]),tokens(t)))
        w=len(tokens(ref)); b=distance(tokens(r["baseline"]),tokens(ref)); h=distance(tokens(r["output"]),tokens(ref))
        bw=any(tokens(r["baseline"])==tokens(t) for t in refs)
        hw=any(tokens(r["output"])==tokens(t) for t in refs)
        changed=c["category"]=="preserve" and tokens(r["output"])!=tokens(c["input"])
        for key in ["all",c["category"],"source:"+c["source"]]:
            t=totals[key]; t["n"]+=1;t["baseline_exact"]+=eb;t["hybrid_exact"]+=eh;t["raw_exact"]+=er;t["baseline_words"]+=bw;t["hybrid_words"]+=hw;t["guard_accepted"]+=r["guard_accepted"];t["gains"]+=eh and not eb;t["regressions"]+=eb and not eh;t["preservation_changes"]+=changed;t["baseline_word_errors"]+=b;t["hybrid_word_errors"]+=h;t["reference_words"]+=w
        details.append(dict(**r,category=c["category"],source=c["source"],input=c["input"],context=c["context"],expected=refs,baseline_exact=eb,hybrid_exact=eh,raw_exact=er,baseline_words=bw,hybrid_words=hw,preservation_change=changed))
    return {"counts":dict(totals),"median_host_ms":statistics.median(r["latency_ms"] for r in rows),"max_host_ms":max(r["latency_ms"] for r in rows),"details":details}
def main():
    ap=argparse.ArgumentParser();ap.add_argument("results",nargs="+",type=Path);ap.add_argument("--out",type=Path,required=True);ap.add_argument("--allow-subset",action="store_true");args=ap.parse_args()
    full=json.loads(Path(__file__).with_name("cases.json").read_text())
    rows=[json.loads(s) for p in args.results for s in p.read_text().splitlines() if s.strip()]
    ids={r["id"] for r in rows};cases=[c for c in full if not args.allow_subset or c["id"] in ids]
    report=summarize(cases,rows)
    args.out.write_text(json.dumps(report,ensure_ascii=False,indent=2)+"\n")
    print(json.dumps({k:v for k,v in report.items() if k!="details"},ensure_ascii=False,indent=2))
if __name__=="__main__":main()
